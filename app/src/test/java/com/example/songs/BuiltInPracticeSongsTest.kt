package com.example.songs

import com.example.audio.InstrumentSynthGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInPracticeSongsTest {

    @Test
    fun `built-in catalog has 3 original classical, 2 public domain classical, and 2 hip-hop songs within BPM bounds`() {
        val songs = BuiltInPracticeSongs.all
        assertEquals(7, songs.size)

        val origClassical = songs.filter { it.category == SongCategory.ORIGINAL_CLASSICAL }
        val pdClassical = songs.filter { it.category == SongCategory.PUBLIC_DOMAIN_CLASSICAL }
        val hipHop = songs.filter { it.category == SongCategory.HIP_HOP_BEAT }

        assertEquals(3, origClassical.size)
        assertEquals(2, pdClassical.size)
        assertEquals(2, hipHop.size)

        (origClassical + pdClassical).forEach { song ->
            assertTrue("${song.title} BPM out of 80..100", song.bpm in 80..100)
        }
        hipHop.forEach { song ->
            assertTrue("${song.title} BPM out of 90..100", song.bpm in 90..100)
        }

        songs.forEach { song ->
            assertTrue("${song.title} chart should not be empty", song.chart.notes.isNotEmpty())
            assertTrue("${song.title} backing should not be empty", song.backingNotes.isNotEmpty())
            assertTrue("${song.title} difficulty label non-empty", song.difficulty.label.isNotBlank())
        }
    }

    @Test
    fun `synthesizer generates non-empty mono PCM samples for every built-in song sound key`() {
        BuiltInPracticeSongs.all.forEach { song ->
            song.allSoundKeys.forEach { key ->
                val pcm = InstrumentSynthGenerator.generateBuiltInSoundPcm(key, sampleRate = 48000)
                assertTrue("Missing synth sound for key $key in ${song.id}", pcm != null && pcm.isNotEmpty())
            }
        }
    }
}
