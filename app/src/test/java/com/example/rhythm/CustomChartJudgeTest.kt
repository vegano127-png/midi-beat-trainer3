package com.example.rhythm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CustomChartJudgeTest {

    @Test
    fun `judges custom millisecond chart notes and returns note soundName`() {
        val chart = CustomChart(
            name = "Test Chart",
            notes = listOf(
                ChartNoteEntry(1000L, lane = 0, sound = "kick_heavy.wav"),
                ChartNoteEntry(1500L, lane = 2, sound = "snare_tight.wav"),
                ChartNoteEntry(2000L, lane = 4, sound = "hat_closed.wav")
            ),
            durationMs = 2000L
        )

        val engine = RhythmJudgeEngine()
        engine.setCustomChart(chart)

        // At 0ms, note at 1000ms should be visible (progress = 1 - 1000/1750)
        val visible = engine.visibleFallingNotesMs(currentTimeMs = 0.0)
        assertEquals(2, visible.size) // 1000ms and 1500ms within 1750ms lookahead
        assertEquals("kick_heavy.wav", visible[0].soundName)
        assertEquals(0, visible[0].padIndex)

        // Manual hit at 1020ms (+20ms -> PERFECT)
        val hit1 = engine.registerHitMs(padIndex = 0, currentTimeMs = 1020.0)
        assertNotNull(hit1)
        assertEquals(JudgmentType.PERFECT, hit1?.type)
        assertEquals("kick_heavy.wav", hit1?.soundName)

        // Manual hit at 1590ms (+90ms -> GOOD)
        val hit2 = engine.registerHitMs(padIndex = 2, currentTimeMs = 1590.0)
        assertNotNull(hit2)
        assertEquals(JudgmentType.GOOD, hit2?.type)
        assertEquals("snare_tight.wav", hit2?.soundName)

        // Auto-play triggers note at 2000ms once currentTimeMs >= 2000.0
        val autoStep = engine.updateMs(currentTimeMs = 2005.0, autoPlay = true)
        assertEquals(1, autoStep.autoTriggered.size)
        assertEquals("hat_closed.wav", autoStep.autoTriggered.first().soundName)
        assertEquals(4, autoStep.autoTriggered.first().padIndex)
    }
}
