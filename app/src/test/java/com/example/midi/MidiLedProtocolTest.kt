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
            assertEquals(pad.rowFromBottom + 1, pad.padNumber)
            assertEquals("Pad $i accentHex should match PadLedColor previewHex 1:1", pad.accentHex, led.previewHex)
        }
    }

    @Test
    fun `display grid order numbers every column bottom-to-top as 1-2-3-4`() {
        assertEquals(
            listOf(
                4, 4, 4, 4,
                3, 3, 3, 3,
                2, 2, 2, 2,
                1, 1, 1, 1
            ),
            DrumPadCatalog.displayGridOrder.map { it.padNumber }
        )
        for (col in 0..3) {
            val colNumbersBottomToTop = DrumPadCatalog.pads
                .filter { it.column == col }
                .sortedBy { it.rowFromBottom }
                .map { it.padNumber }
            assertEquals(listOf(1, 2, 3, 4), colNumbersBottomToTop)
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

    @Test
    fun `horizontal row colors follow yellow, green, blue, red top-to-bottom`() {
        // Top Row (rowFromBottom == 3): Yellow family (4, 4, 4, 4)
        DrumPadCatalog.pads.filter { it.rowFromBottom == 3 }.forEach { pad ->
            val r = (pad.accentHex shr 16) and 0xFF
            val g = (pad.accentHex shr 8) and 0xFF
            val b = pad.accentHex and 0xFF
            assertTrue("Pad ${pad.index} should be in yellow family", r >= 220 && g >= 150 && r > b + 120 && g > b + 100)
        }

        // 2nd Row from top (rowFromBottom == 2): Green family (3, 3, 3, 3)
        DrumPadCatalog.pads.filter { it.rowFromBottom == 2 }.forEach { pad ->
            val r = (pad.accentHex shr 16) and 0xFF
            val g = (pad.accentHex shr 8) and 0xFF
            val b = pad.accentHex and 0xFF
            assertTrue("Pad ${pad.index} should be in green family", g >= 150 && g > r + 60 && g > b + 40)
        }

        // 3rd Row from top (rowFromBottom == 1): Blue family (2, 2, 2, 2)
        DrumPadCatalog.pads.filter { it.rowFromBottom == 1 }.forEach { pad ->
            val r = (pad.accentHex shr 16) and 0xFF
            val b = pad.accentHex and 0xFF
            assertTrue("Pad ${pad.index} should be in blue family", b >= 215 && b > r + 140)
        }

        // Bottom Row (rowFromBottom == 0): Red family (1, 1, 1, 1)
        DrumPadCatalog.pads.filter { it.rowFromBottom == 0 }.forEach { pad ->
            val r = (pad.accentHex shr 16) and 0xFF
            val g = (pad.accentHex shr 8) and 0xFF
            val b = pad.accentHex and 0xFF
            assertTrue("Pad ${pad.index} should be in red family", r >= 200 && r > g + 100 && r > b + 120)
        }
    }
}
