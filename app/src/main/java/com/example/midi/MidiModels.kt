package com.example.midi

data class MidiNoteEvent(
    val channel: Int,
    val note: Int,
    val velocity: Int,
    val isNoteOn: Boolean,
    val timestampNanos: Long,
    val deviceName: String = "USB MIDI"
)

data class MidiControlChangeEvent(
    val channel: Int,
    val controller: Int,
    val value: Int,
    val timestampNanos: Long,
    val deviceName: String = "USB MIDI"
)

data class MidiDeviceSummary(
    val id: Int,
    val name: String,
    val manufacturer: String,
    val outputPortCount: Int, // hardware -> app input
    val inputPortCount: Int,  // app -> hardware output (RGB LEDs)
    val isConnected: Boolean,
    val isOutputReady: Boolean = false
)

data class MidiStatus(
    val isSupported: Boolean = true,
    val devices: List<MidiDeviceSummary> = emptyList(),
    val lastNoteEvent: MidiNoteEvent? = null,
    val lastCcEvent: MidiControlChangeEvent? = null,
    val lastLedSentSummary: String? = null,
    val errorMessage: String? = null
) {
    val activeDeviceName: String?
        get() = devices.firstOrNull { it.isConnected }?.name ?: devices.firstOrNull()?.name

    val hasMidiOutput: Boolean
        get() = devices.any { it.isOutputReady }
}
