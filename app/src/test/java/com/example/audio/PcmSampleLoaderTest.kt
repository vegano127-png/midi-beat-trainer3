package com.example.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PcmSampleLoaderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `decodes generated mono 44100Hz WAV and resamples to 48000Hz stereo`() {
        val wavFile = File(tempFolder.root, "kick.wav")
        WavSynthGenerator.generatePadSample(padIndex = 0, outFile = wavFile)

        val decoded = PcmSampleLoader.decodeFile(wavFile, targetSampleRate = 48000)
        assertNotNull(decoded)
        val sample = decoded!!
        // 260ms at 48000Hz -> ~12480 stereo frames
        assertTrue(sample.frameCount in 12000..13000)
        assertEquals(sample.frameCount * 2, sample.stereoInterleaved.size)

        // Stereo channels should match for mono input
        assertEquals(sample.stereoInterleaved[10], sample.stereoInterleaved[11], 0.0001f)
    }
}
