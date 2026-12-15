package com.example.midi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MidiMessageParserTest {

    @Test
    fun `parses note on and note off including velocity zero`() {
        val parser = MidiMessageParser()
        val bytes = byteArrayOf(
            0x99.toByte(), 36, 115, // Ch 10 Note On Kick
            0x99.toByte(), 36, 0,   // Ch 10 Note Off via vel 0
            0x80.toByte(), 38, 64   // Ch 1 Note Off Snare
        )

        val events = parser.parse(bytes, 0, bytes.size, timestampNanos = 1000L, deviceName = "JP-1")
        assertEquals(3, events.size)

        assertEquals(9, events[0].channel)
        assertEquals(36, events[0].note)
        assertEquals(115, events[0].velocity)
        assertTrue(events[0].isNoteOn)
        assertEquals("JP-1", events[0].deviceName)

        assertEquals(36, events[1].note)
        assertFalse(events[1].isNoteOn)

        assertEquals(0, events[2].channel)
        assertEquals(38, events[2].note)
        assertFalse(events[2].isNoteOn)
    }

    @Test
    fun `supports running status with interleaved realtime clock`() {
        val parser = MidiMessageParser()
        val bytes = byteArrayOf(
            0x90.toByte(), 36, 100, // Note On 36
            0xF8.toByte(),          // MIDI Clock Real-Time (must not break running status)
            38, 120,                // Running status Note On 38
            0xF0.toByte(), 0x7E, 0x7F, 0x06, 0x01, 0xF7.toByte(), // SysEx ignored
            0x90.toByte(), 40, 90   // Note On 40
        )

        val events = parser.parse(bytes, 0, bytes.size)
        assertEquals(3, events.size)
        assertEquals(36, events[0].note)
        assertEquals(100, events[0].velocity)
        assertEquals(38, events[1].note)
        assertEquals(120, events[1].velocity)
        assertEquals(40, events[2].note)
        assertEquals(90, events[2].velocity)
    }

    @Test
    fun `parses control change knob messages along with notes`() {
        val parser = MidiMessageParser()
        val bytes = byteArrayOf(
            0xB0.toByte(), 74, 96,   // Ch 1 CC 74 value 96
            71, 42,                  // Running status CC 71 value 42
            0x99.toByte(), 36, 110   // Ch 10 Note On 36
        )

        val result = parser.parseMessages(bytes, 0, bytes.size, timestampNanos = 5000L, deviceName = "JP-1")
        assertEquals(2, result.ccEvents.size)
        assertEquals(0, result.ccEvents[0].channel)
        assertEquals(74, result.ccEvents[0].controller)
        assertEquals(96, result.ccEvents[0].value)

        assertEquals(71, result.ccEvents[1].controller)
        assertEquals(42, result.ccEvents[1].value)

        assertEquals(1, result.noteEvents.size)
        assertEquals(36, result.noteEvents[0].note)
    }
}
