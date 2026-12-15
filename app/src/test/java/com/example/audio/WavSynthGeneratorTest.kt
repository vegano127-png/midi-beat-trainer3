package com.example.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WavSynthGeneratorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `generates valid RIFF WAV files for all 16 pads and metronome clicks`() {
        for (padIndex in 0..15) {
            val file = File(tempFolder.root, "pad_$padIndex.wav")
            WavSynthGenerator.generatePadSample(padIndex, file)
            assertTrue("Pad $padIndex WAV should exist", file.exists())
            assertTrue("Pad $padIndex WAV should have audio payload", file.length() > 1000)

            val header = file.readBytes().take(12).toByteArray()
            assertEquals("RIFF", String(header, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(header, 8, 4, Charsets.US_ASCII))
        }

        val accentFile = File(tempFolder.root, "accent.wav")
        val tickFile = File(tempFolder.root, "tick.wav")
        WavSynthGenerator.generateMetronomeSample(accent = true, outFile = accentFile)
        WavSynthGenerator.generateMetronomeSample(accent = false, outFile = tickFile)
        assertTrue(accentFile.length() > 1000)
        assertTrue(tickFile.length() > 1000)
    }
}
