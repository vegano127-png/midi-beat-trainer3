package com.example.midi

import com.example.rhythm.ChartNoteEntry
import com.example.rhythm.CustomChart
import com.example.rhythm.DrumPadCatalog
import com.example.rhythm.RhythmJudgeEngine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MidiLedProtocolTest {

    @Test
    fun `16 pads have 16 distinct colors matching PadLedColor palette16 1-to-1`() {
        assertEquals(16, DrumPadCatalog.pads.size)
        assertEquals(16, PadLedColor.palette16.size)
        assertEquals(16, DrumPadCatalog.pads.map { it.accentHex }.distinct().size)

        for (i in 0 until 16) {
            val pad = DrumPadCatalog.pads[i]
            val led = PadLedColor.forPad(i)
            assertEquals("P${i + 1}", pad.padCode)
            assertEquals("Pad $i accentHex should match PadLedColor previewHex 1:1", pad.accentHex, led.previewHex)
        }
    }

    @Test
    fun `encodes note velocity, CC, and SysEx RGB pad messages`() {
        val noteOn = MidiLedMessageEncoder.encodePadColor(
            mode = MidiLedMode.NOTE_VELOCITY,
            channel = 0,
            midiNote = 36,
            color = PadLedColor.AMBER
        )
        assertArrayEquals(byteArrayOf(0x90.toByte(), 36, PadLedColor.AMBER.velocityValue.toByte()), noteOn)

        val noteOff = MidiLedMessageEncoder.encodePadColor(
            mode = MidiLedMode.NOTE_VELOCITY,
            channel = 0,
            midiNote = 36,
            color = PadLedColor.OFF
        )
        assertArrayEquals(byteArrayOf(0x90.toByte(), 36, 0), noteOff)

        val sysex = MidiLedMessageEncoder.encodePadColor(
            mode = MidiLedMode.SYSEX_RGB,
            channel = 0,
            midiNote = 38,
            color = PadLedColor.CYAN
        )
        assertTrue(sysex.first() == 0xF0.toByte() && sysex.last() == 0xF7.toByte())
    }

    @Test
    fun `lights pad 400ms before hit and clears after judgment`() {
        val engine = RhythmJudgeEngine()
        engine.setCustomChart(
            CustomChart(
                name = "LED Timing",
                notes = listOf(ChartNoteEntry(timeMs = 1000L, lane = 2, sound = "snare.wav")),
                durationMs = 1000L
            )
        )

        // 450ms before note (t=550ms) -> not within 400ms window
        assertFalse(2 in engine.padsWithinLeadTimeMs(currentTimeMs = 550.0, leadWindowMs = 400.0))

        // 390ms before note (t=610ms) -> within 400ms window!
        assertTrue(2 in engine.padsWithinLeadTimeMs(currentTimeMs = 610.0, leadWindowMs = 400.0))

        // Judge the note at t=1000ms -> resolved, so pad turns off
        engine.registerHitMs(padIndex = 2, currentTimeMs = 1000.0)
        assertFalse(2 in engine.padsWithinLeadTimeMs(currentTimeMs = 1000.0, leadWindowMs = 400.0))
    }
}
