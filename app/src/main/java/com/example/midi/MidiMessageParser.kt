package com.example.midi

/**
 * Stateful MIDI 1.0 byte stream parser supporting:
 * - Note On (0x90..0x9F) with velocity > 0
 * - Note On with velocity == 0 treated as Note Off
 * - Note Off (0x80..0x8F)
 * - Running status across packets
 * - System Real-Time messages (0xF8..0xFF) interleaved without breaking running status
 * - System Exclusive (0xF0..0xF7) and System Common messages (0xF1..0xF6)
 */
class MidiMessageParser {
    private var runningStatus: Int = 0
    private var inSysEx: Boolean = false
    private val dataBytes = IntArray(2)
    private var dataByteIndex: Int = 0
    private var expectedDataBytes: Int = 0

    data class ParseResult(
        val noteEvents: List<MidiNoteEvent>,
        val ccEvents: List<MidiControlChangeEvent>
    )

    fun parse(
        data: ByteArray,
        offset: Int,
        count: Int,
        timestampNanos: Long = System.nanoTime(),
        deviceName: String = "USB MIDI"
    ): List<MidiNoteEvent> {
        return parseMessages(data, offset, count, timestampNanos, deviceName).noteEvents
    }

    fun parseMessages(
        data: ByteArray,
        offset: Int,
        count: Int,
        timestampNanos: Long = System.nanoTime(),
        deviceName: String = "USB MIDI"
    ): ParseResult {
        if (count <= 0 || offset < 0 || offset + count > data.size) {
            return ParseResult(emptyList(), emptyList())
        }

        val noteEvents = mutableListOf<MidiNoteEvent>()
        val ccEvents = mutableListOf<MidiControlChangeEvent>()
        val end = offset + count

        for (i in offset until end) {
            val byte = data[i].toInt() and 0xFF

            // System Real-Time messages (0xF8..0xFF) can appear anywhere without affecting state.
            if (byte >= 0xF8) {
                continue
            }

            // Status byte (bit 7 set)
            if ((byte and 0x80) != 0) {
                if (byte == 0xF0) {
                    inSysEx = true
                    runningStatus = 0
                    dataByteIndex = 0
                    expectedDataBytes = 0
                    continue
                }
                if (byte == 0xF7) {
                    inSysEx = false
                    runningStatus = 0
                    dataByteIndex = 0
                    expectedDataBytes = 0
                    continue
                }

                inSysEx = false

                if (byte in 0xF1..0xF6) {
                    // System Common clears running status
                    runningStatus = 0
                    dataByteIndex = 0
                    expectedDataBytes = expectedDataBytesForStatus(byte)
                } else {
                    // Channel Voice / Mode message (0x80..0xEF)
                    runningStatus = byte
                    dataByteIndex = 0
                    expectedDataBytes = expectedDataBytesForStatus(byte)
                }
                continue
            }

            // Data byte (0x00..0x7F)
            if (inSysEx) {
                continue
            }

            val status = runningStatus
            if (status == 0 || expectedDataBytes == 0) {
                continue
            }

            dataBytes[dataByteIndex++] = byte
            if (dataByteIndex >= expectedDataBytes) {
                dataByteIndex = 0
                val messageType = status and 0xF0
                val channel = status and 0x0F

                when (messageType) {
                    0x90 -> {
                        val note = dataBytes[0]
                        val velocity = dataBytes[1]
                        noteEvents.add(
                            MidiNoteEvent(
                                channel = channel,
                                note = note,
                                velocity = velocity,
                                isNoteOn = velocity > 0,
                                timestampNanos = timestampNanos,
                                deviceName = deviceName
                            )
                        )
                    }
                    0x80 -> {
                        val note = dataBytes[0]
                        val velocity = dataBytes[1]
                        noteEvents.add(
                            MidiNoteEvent(
                                channel = channel,
                                note = note,
                                velocity = velocity,
                                isNoteOn = false,
                                timestampNanos = timestampNanos,
                                deviceName = deviceName
                            )
                        )
                    }
                    0xB0 -> {
                        val controller = dataBytes[0]
                        val value = dataBytes[1]
                        ccEvents.add(
                            MidiControlChangeEvent(
                                channel = channel,
                                controller = controller,
                                value = value,
                                timestampNanos = timestampNanos,
                                deviceName = deviceName
                            )
                        )
                    }
                }
            }
        }

        return ParseResult(noteEvents = noteEvents, ccEvents = ccEvents)
    }

    fun reset() {
        runningStatus = 0
        inSysEx = false
        dataByteIndex = 0
        expectedDataBytes = 0
    }

    private fun expectedDataBytesForStatus(status: Int): Int {
        return when {
            status in 0xC0..0xDF -> 1 // Program Change, Channel Pressure
            status in 0x80..0xBF || status in 0xE0..0xEF -> 2 // Note Off/On, Poly Pressure, CC, Pitch Bend
            status == 0xF1 || status == 0xF3 -> 1 // MTC Quarter Frame, Song Select
            status == 0xF2 -> 2 // Song Position Pointer
            else -> 0
        }
    }

    companion object {
        fun noteName(midiNote: Int): String {
            if (midiNote !in 0..127) return "--"
            val names = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
            val octave = (midiNote / 12) - 1
            return "${names[midiNote % 12]}$octave"
        }
    }
}
