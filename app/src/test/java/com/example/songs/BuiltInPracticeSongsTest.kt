package com.example.songs

import com.example.audio.InstrumentSynthGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BuiltInPracticeSongsTest {

    @Test
    fun `built-in catalog has 10 finger drumming, 3 original classical, 20 public domain classical, and 2 hip-hop songs`() {
        val songs = BuiltInPracticeSongs.all
        assertEquals(35, songs.size)

        val fingerDrumming = songs.filter { it.category == SongCategory.FINGER_DRUMMING }
        val origClassical = songs.filter { it.category == SongCategory.ORIGINAL_CLASSICAL }
        val pdClassical = songs.filter { it.category == SongCategory.PUBLIC_DOMAIN_CLASSICAL }
        val hipHop = songs.filter { it.category == SongCategory.HIP_HOP_BEAT }

        assertEquals(10, fingerDrumming.size)
        assertEquals(3, origClassical.size)
        assertEquals(20, pdClassical.size)
        assertEquals(2, hipHop.size)

        fingerDrumming.forEach { song ->
            assertTrue("${song.title} BPM=${song.bpm} out of 85..115", song.bpm in 85..115)
            assertTrue(
                "${song.title} durationMs=${song.chart.durationMs} should be between 30000 and 60000",
                song.chart.durationMs in 30_000L..60_000L
            )
            val groupedByTime = song.chart.notes.groupBy { it.timeMs }
            val hasTwoPadChord = groupedByTime.values.any { it.size >= 2 }
            val hasThreePadChord = groupedByTime.values.any { it.size >= 3 }
            assertTrue("${song.title} must contain 2-pad simultaneous hits", hasTwoPadChord)
            assertTrue("${song.title} must contain 3-pad simultaneous hits", hasThreePadChord)
            assertTrue(
                "${song.title} backing should include bass synth",
                song.backingNotes.any { it.sound.startsWith("bass_") }
            )
        }

        origClassical.forEach { song ->
            assertTrue("${song.title} BPM out of 80..100", song.bpm in 80..100)
        }
        pdClassical.forEach { song ->
            assertTrue("${song.title} BPM out of 70..135", song.bpm in 70..135)
            assertTrue(
                "${song.title} durationMs=${song.chart.durationMs} should be between 30000 and 65000",
                song.chart.durationMs in 30_000L..65_000L
            )
        }
        hipHop.forEach { song ->
            assertTrue("${song.title} BPM out of 90..100", song.bpm in 90..100)
        }

        songs.forEach { song ->
            assertTrue("${song.title} chart should not be empty", song.chart.notes.isNotEmpty())
            assertTrue("${song.title} backing should not be empty", song.backingNotes.isNotEmpty())
            assertTrue(
                "${song.title} difficulty label invalid",
                song.difficulty.label in setOf("초급", "중급", "고급")
            )
        }
    }

    @Test
    fun `synthesizer generates clean non-clipping mono PCM samples with zeroed tails`() {
        BuiltInPracticeSongs.all.forEach { song ->
            song.allSoundKeys.forEach { key ->
                val pcm = InstrumentSynthGenerator.generateBuiltInSoundPcm(key, sampleRate = 48000)
                assertTrue("Missing synth sound for key $key in ${song.id}", pcm != null && pcm.isNotEmpty())
                val samples = pcm!!
                val peak = samples.maxOf { abs(it) }
                assertTrue("Sample peak $peak too hot/clipping for $key", peak <= 0.96f)
                val lastSample = abs(samples.last())
                assertTrue("Sample tail $lastSample not decayed cleanly for $key", lastSample <= 0.01f)
            }
        }
    }
}
