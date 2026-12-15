package com.example.rhythm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartJsonParserTest {

    @Test
    fun `parses valid chart json array and sorts by time_ms`() {
        val json = """
            [
              {"time_ms": 1500, "lane": 2, "sound": "snare.wav"},
              {"time_ms": 1000, "lane": 0, "sound": "kick.wav"},
              {"time_ms": 2000, "lane": 4, "sound": "hats/chh.wav"}
            ]
        """.trimIndent()

        val result = ChartJsonParser.parse(json, chartName = "My Beat")
        assertTrue(result.isSuccess)
        val chart = result.getOrThrow()

        assertEquals("My Beat", chart.name)
        assertEquals(3, chart.notes.size)
        assertEquals(1000L, chart.notes[0].timeMs)
        assertEquals(0, chart.notes[0].lane)
        assertEquals("kick.wav", chart.notes[0].sound)
        assertEquals(2000L, chart.durationMs)
        assertEquals(setOf("kick.wav", "snare.wav", "hats/chh.wav"), chart.referencedSounds)
    }

    @Test
    fun `rejects empty array or missing required fields`() {
        assertTrue(ChartJsonParser.parse("[]").isFailure)
        assertTrue(ChartJsonParser.parse("""[{"lane": 0, "sound": "kick.wav"}]""").isFailure)
        assertTrue(ChartJsonParser.parse("""{"time_ms": 1000}""").isFailure)
    }
}
