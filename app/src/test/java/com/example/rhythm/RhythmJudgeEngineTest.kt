package com.example.rhythm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RhythmJudgeEngineTest {

    private val simplePattern = DrumPattern(
        id = "test",
        name = "Test",
        subtitle = "Test",
        totalBeats = 4,
        notes = listOf(
            PatternNote(0.0, 0),
            PatternNote(1.0, 2)
        )
    )

    @Test
    fun `judges perfect good and expired miss accurately`() {
        val engine = RhythmJudgeEngine()
        engine.setPattern(simplePattern)

        // At 120 BPM, 1 beat = 500ms.
        // Spawn cycle 0 notes.
        engine.update(currentBeat = -1.0, bpm = 120)

        // Hit pad 0 at +0.19 beats = +95ms -> PERFECT (<= 110ms doubled PERFECT window)
        val perfectHit = engine.registerHit(padIndex = 0, currentBeat = 0.19, bpm = 120)
        assertNotNull(perfectHit)
        assertEquals(JudgmentType.PERFECT, perfectHit?.type)
        assertEquals(100, engine.stats.score)
        assertEquals(1, engine.stats.combo)

        // Hit pad 2 at +0.28 beats from beat 1.0 (= +140ms) -> GOOD (110ms < 140ms <= 170ms)
        val goodHit = engine.registerHit(padIndex = 2, currentBeat = 1.28, bpm = 120)
        assertNotNull(goodHit)
        assertEquals(JudgmentType.GOOD, goodHit?.type)
        assertEquals(150, engine.stats.score)
        assertEquals(2, engine.stats.combo)

        // Unrelated pad hit far from any note returns null (free play)
        val freeHit = engine.registerHit(padIndex = 7, currentBeat = 1.5, bpm = 120)
        assertNull(freeHit)

        // Advance past cycle 1 beat 0 (4.0) by > 170ms (at 120 BPM, 0.40 beats = 200ms) -> MISS
        val expired = engine.update(currentBeat = 4.40, bpm = 120)
        assertEquals(1, expired.size)
        assertEquals(JudgmentType.MISS, expired.first().type)
        assertEquals(0, engine.stats.combo)
        assertEquals(1, engine.stats.missCount)
    }

    @Test
    fun `supports configurable lookahead speed and custom judgment windows`() {
        val engine = RhythmJudgeEngine()
        engine.setPattern(simplePattern)
        engine.setLookaheadMs(875.0) // 2.0x speed
        engine.setJudgmentWindows(JudgmentWindows(perfectMs = 25, goodMs = 60, missMs = 110))

        engine.update(currentBeat = -1.0, bpm = 120) // 500ms per beat -> 875ms = 1.75 beats

        // Beat 0.0 is 1.0 beat (500ms) ahead -> visible with progress = 1 - 500/875 = ~0.428
        val visible = engine.visibleFallingNotes(currentBeat = -1.0, bpm = 120)
        assertEquals(1, visible.size)
        assertEquals(1.0f - (500f / 875f), visible[0].progress, 0.01f)

        // Hit pad 0 at +0.08 beats = +40ms -> with STRICT window (25ms perfect / 60ms good), should be GOOD
        val hit0 = engine.registerHit(padIndex = 0, currentBeat = 0.08, bpm = 120)
        assertEquals(JudgmentType.GOOD, hit0?.type)

        // Hit pad 2 at +0.18 beats = +90ms -> within 110ms miss window, should be MISS
        val hit2 = engine.registerHit(padIndex = 2, currentBeat = 1.18, bpm = 120)
        assertEquals(JudgmentType.MISS, hit2?.type)
    }

    @Test
    fun `judgment offset calibrates timing delta in both pattern and custom chart modes`() {
        val engine = RhythmJudgeEngine()
        engine.setPattern(simplePattern)
        engine.setJudgmentOffsetMs(50) // +50ms offset

        engine.update(currentBeat = -1.0, bpm = 120)
        // Target beat 0.0 -> hit at -0.10 beats (-50ms), +50ms offset makes effective delta 0ms
        val compensated = engine.registerHit(padIndex = 0, currentBeat = -0.10, bpm = 120)
        assertNotNull(compensated)
        assertEquals(JudgmentType.PERFECT, compensated?.type)
        assertEquals(0, compensated?.deltaMs)

        // Custom chart ms mode with -60ms offset
        val chart = CustomChart(
            name = "Offset Test",
            notes = listOf(ChartNoteEntry(1000L, lane = 0, sound = "kick.wav")),
            durationMs = 1000L
        )
        engine.setCustomChart(chart)
        engine.setJudgmentOffsetMs(-60)
        val msHit = engine.registerHitMs(padIndex = 0, currentTimeMs = 1060.0)
        assertNotNull(msHit)
        assertEquals(JudgmentType.PERFECT, msHit?.type)
        assertEquals(0, msHit?.deltaMs)
    }
}
