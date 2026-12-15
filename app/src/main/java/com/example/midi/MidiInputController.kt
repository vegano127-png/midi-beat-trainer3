package com.example.midi

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiInputPort
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.IOException

interface MidiInputSource {
    val status: StateFlow<MidiStatus>
    val noteEvents: SharedFlow<MidiNoteEvent>
    val ccEvents: SharedFlow<MidiControlChangeEvent>
    fun start()
    fun refreshDevices()
    fun sendMidi(bytes: ByteArray, description: String = ""): Boolean
    fun stop()
}

/**
 * Connects to USB / virtual MIDI devices using android.media.midi.MidiManager.
 * - Opens device output ports (hardware -> app input) to receive pad hits.
 * - Opens device input ports (app -> hardware output) to send RGB pad LED MIDI messages.
 */
class AndroidMidiInputController(
    context: Context
) : MidiInputSource {

    private val appContext = context.applicationContext
    private val midiManager: MidiManager? =
        appContext.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _status = MutableStateFlow(
        MidiStatus(
            isSupported = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI) &&
                midiManager != null
        )
    )
    override val status: StateFlow<MidiStatus> = _status.asStateFlow()

    private val _noteEvents = MutableSharedFlow<MidiNoteEvent>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val noteEvents: SharedFlow<MidiNoteEvent> = _noteEvents.asSharedFlow()

    private val _ccEvents = MutableSharedFlow<MidiControlChangeEvent>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val ccEvents: SharedFlow<MidiControlChangeEvent> = _ccEvents.asSharedFlow()

    private val lock = Any()
    private val openDevices = mutableMapOf<Int, OpenedMidiConnection>()
    private val knownDevices = mutableMapOf<Int, MidiDeviceInfo>()
    private var isStarted = false

    private val deviceCallback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) {
            handleDeviceAdded(device)
        }

        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            handleDeviceRemoved(device)
        }
    }

    override fun start() {
        val manager = midiManager
        if (manager == null) {
            _status.update {
                it.copy(
                    isSupported = false,
                    errorMessage = "이 기기에서는 Android MIDI 서비스를 사용할 수 없습니다."
                )
            }
            return
        }

        synchronized(lock) {
            if (isStarted) {
                refreshDevicesLocked(manager)
                return
            }
            isStarted = true

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.registerDeviceCallback(
                    MidiManager.TRANSPORT_MIDI_BYTE_STREAM,
                    { runnable -> mainHandler.post(runnable) },
                    deviceCallback
                )
            } else {
                @Suppress("DEPRECATION")
                manager.registerDeviceCallback(deviceCallback, mainHandler)
            }

            refreshDevicesLocked(manager)
        }
    }

    override fun refreshDevices() {
        val manager = midiManager ?: return
        synchronized(lock) {
            refreshDevicesLocked(manager)
        }
    }

    override fun sendMidi(bytes: ByteArray, description: String): Boolean {
        if (bytes.isEmpty()) return false
        var anySent = false
        synchronized(lock) {
            openDevices.values.forEach { conn ->
                if (conn.sendToHardware(bytes)) {
                    anySent = true
                }
            }
        }
        if (description.isNotBlank()) {
            _status.update { current ->
                current.copy(lastLedSentSummary = description)
            }
        }
        return anySent
    }

    override fun stop() {
        val manager = midiManager ?: return
        synchronized(lock) {
            if (!isStarted) return
            isStarted = false
            runCatching { manager.unregisterDeviceCallback(deviceCallback) }
            openDevices.values.forEach { it.closeQuietly() }
            openDevices.clear()
            knownDevices.clear()
            publishStatusLocked()
        }
    }

    private fun refreshDevicesLocked(manager: MidiManager) {
        val devices: Collection<MidiDeviceInfo> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
            } else {
                @Suppress("DEPRECATION")
                manager.devices.toList()
            }

        devices.forEach { info ->
            if (info.outputPortCount > 0 || info.inputPortCount > 0) {
                knownDevices[info.id] = info
                if (!openDevices.containsKey(info.id)) {
                    openDeviceLocked(manager, info)
                }
            }
        }
        publishStatusLocked()
    }

    private fun handleDeviceAdded(info: MidiDeviceInfo) {
        val manager = midiManager ?: return
        if (info.outputPortCount <= 0 && info.inputPortCount <= 0) return

        synchronized(lock) {
            knownDevices[info.id] = info
            if (!openDevices.containsKey(info.id)) {
                openDeviceLocked(manager, info)
            }
            publishStatusLocked()
        }
    }

    private fun handleDeviceRemoved(info: MidiDeviceInfo) {
        synchronized(lock) {
            knownDevices.remove(info.id)
            openDevices.remove(info.id)?.closeQuietly()
            publishStatusLocked()
        }
    }

    private fun openDeviceLocked(manager: MidiManager, info: MidiDeviceInfo) {
        val deviceName = extractDeviceName(info)
        manager.openDevice(
            info,
            { openedDevice ->
                if (openedDevice == null) {
                    _status.update { it.copy(errorMessage = "MIDI 기기를 열 수 없습니다: $deviceName") }
                    return@openDevice
                }
                synchronized(lock) {
                    if (!isStarted || !knownDevices.containsKey(info.id)) {
                        runCatching { openedDevice.close() }
                        return@synchronized
                    }

                    val parser = MidiMessageParser()
                    val outputPorts = mutableListOf<MidiOutputPort>()
                    val receivers = mutableListOf<MidiReceiver>()
                    val inputPorts = mutableListOf<MidiInputPort>()

                    // Open hardware -> app ports (receive pad presses)
                    for (portIndex in 0 until info.outputPortCount) {
                        val port = openedDevice.openOutputPort(portIndex) ?: continue
                        val receiver = object : MidiReceiver() {
                            override fun onSend(
                                msg: ByteArray,
                                offset: Int,
                                count: Int,
                                timestamp: Long
                            ) {
                                val parsed = parser.parseMessages(
                                    data = msg,
                                    offset = offset,
                                    count = count,
                                    timestampNanos = timestamp,
                                    deviceName = deviceName
                                )
                                parsed.noteEvents.forEach { event ->
                                    _status.update { current -> current.copy(lastNoteEvent = event, errorMessage = null) }
                                    _noteEvents.tryEmit(event)
                                }
                                parsed.ccEvents.forEach { ccEvent ->
                                    _status.update { current -> current.copy(lastCcEvent = ccEvent, errorMessage = null) }
                                    _ccEvents.tryEmit(ccEvent)
                                }
                            }
                        }
                        port.connect(receiver)
                        outputPorts.add(port)
                        receivers.add(receiver)
                    }

                    // Open app -> hardware ports (send RGB LED colors)
                    for (portIndex in 0 until info.inputPortCount) {
                        val inPort = openedDevice.openInputPort(portIndex) ?: continue
                        inputPorts.add(inPort)
                    }

                    if (outputPorts.isEmpty() && inputPorts.isEmpty()) {
                        runCatching { openedDevice.close() }
                        _status.update { it.copy(errorMessage = "$deviceName 에 사용 가능한 MIDI 포트가 없습니다.") }
                    } else {
                        openDevices[info.id]?.closeQuietly()
                        openDevices[info.id] = OpenedMidiConnection(
                            device = openedDevice,
                            outputPorts = outputPorts,
                            receivers = receivers,
                            inputPorts = inputPorts
                        )
                        _status.update { it.copy(errorMessage = null) }
                    }
                    publishStatusLocked()
                }
            },
            mainHandler
        )
    }

    private fun publishStatusLocked() {
        val summaries = knownDevices.values
            .sortedBy { it.id }
            .map { info ->
                val conn = openDevices[info.id]
                MidiDeviceSummary(
                    id = info.id,
                    name = extractDeviceName(info),
                    manufacturer = info.properties.getString(MidiDeviceInfo.PROPERTY_MANUFACTURER).orEmpty(),
                    outputPortCount = info.outputPortCount,
                    inputPortCount = info.inputPortCount,
                    isConnected = conn != null,
                    isOutputReady = conn?.hasInputPorts == true
                )
            }
        _status.update { current ->
            current.copy(
                isSupported = true,
                devices = summaries
            )
        }
    }

    private fun extractDeviceName(info: MidiDeviceInfo): String {
        val props = info.properties
        val product = props.getString(MidiDeviceInfo.PROPERTY_PRODUCT)?.trim().orEmpty()
        val name = props.getString(MidiDeviceInfo.PROPERTY_NAME)?.trim().orEmpty()
        return when {
            product.isNotEmpty() -> product
            name.isNotEmpty() -> name
            else -> "MIDI 기기 #${info.id}"
        }
    }

    private class OpenedMidiConnection(
        private val device: MidiDevice,
        private val outputPorts: List<MidiOutputPort>,
        private val receivers: List<MidiReceiver>,
        private val inputPorts: List<MidiInputPort>
    ) {
        val hasInputPorts: Boolean get() = inputPorts.isNotEmpty()

        fun sendToHardware(bytes: ByteArray): Boolean {
            if (inputPorts.isEmpty()) return false
            var sent = false
            inputPorts.forEach { port ->
                try {
                    port.send(bytes, 0, bytes.size)
                    sent = true
                } catch (_: IOException) {
                }
            }
            return sent
        }

        fun closeQuietly() {
            outputPorts.forEachIndexed { index, port ->
                val receiver = receivers.getOrNull(index)
                if (receiver != null) {
                    runCatching { port.disconnect(receiver) }
                }
                runCatching { port.close() }
            }
            inputPorts.forEach { port ->
                runCatching { port.close() }
            }
            try {
                device.close()
            } catch (_: IOException) {
            }
        }
    }
}
