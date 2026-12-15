package com.example.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionJudgeEngineTest {

    @Test
    fun `catalog contains exactly 10 beginner, 10 intermediate, and 10 advanced missions in Korean`() {
        assertEquals(30, MidiLearningMissions.all.size)
        assertEquals(10, MidiLearningMissions.byDifficulty(MissionDifficulty.BEGINNER).size)
        assertEquals(10, MidiLearningMissions.byDifficulty(MissionDifficulty.INTERMEDIATE).size)
        assertEquals(10, MidiLearningMissions.byDifficulty(MissionDifficulty.ADVANCED).size)
        assertTrue(MidiLearningMissions.all.all { it.title.isNotBlank() && it.description.isNotBlank() && it.steps.isNotEmpty() })
    }

    @Test
    fun `evaluates beat timing verdict as accurate, slightly fast, or slightly slow`() {
        val engine = MissionJudgeEngine()
        val beginner1 = MidiLearningMissions.byDifficulty(MissionDifficulty.BEGINNER).first()
        var state = engine.startMission(beginner1)

        // Exact beat 1.0 -> 정확함
        state = engine.registerPadHit(padIndex = 0, hitTimeMs = 600.0, hitBeat = 1.0, bpm = 100, prevState = state)
        assertEquals(TimingVerdict.ACCURATE, state.timingVerdict)
        assertEquals(1, state.completedSteps)

        // Slightly fast beat (-120ms before beat 2.0) -> 약간 빠름
        state = engine.registerPadHit(padIndex = 0, hitTimeMs = 1080.0, hitBeat = 1.80, bpm = 100, prevState = state)
        assertEquals(TimingVerdict.SLIGHTLY_FAST, state.timingVerdict)

        // Slightly slow beat (+120ms after beat 3.0) -> 약간 느림
        state = engine.registerPadHit(padIndex = 0, hitTimeMs = 1920.0, hitBeat = 3.20, bpm = 100, prevState = state)
        assertEquals(TimingVerdict.SLIGHTLY_SLOW, state.timingVerdict)
    }

    @Test
    fun `simultaneous chord succeeds within 50ms and rejects over 50ms`() {
        val engine = MissionJudgeEngine()
        val chord2Mission = MidiLearningMissions.byDifficulty(MissionDifficulty.INTERMEDIATE)
            .first { it.steps.any { s -> s.requiredPads.size == 2 } }
        var state = engine.startMission(chord2Mission)
        val required = state.nextExpectedPads.toList()
        assertEquals(2, required.size)

        // Press first pad, then second pad 30ms later -> Success!
        state = engine.registerPadHit(required[0], hitTimeMs = 1000.0, hitBeat = 1.0, bpm = 90, prevState = state)
        assertEquals(ChordVerdict.INCOMPLETE, state.chordVerdict)
        state = engine.registerPadHit(required[1], hitTimeMs = 1030.0, hitBeat = 1.045, bpm = 90, prevState = state)
        assertEquals(ChordVerdict.SUCCESS, state.chordVerdict)
        assertEquals(1, state.completedSteps)

        // Next chord: press first pad then wait 80ms (> 50ms window) -> Too slow!
        val nextReq = state.nextExpectedPads.toList()
        state = engine.registerPadHit(nextReq[0], hitTimeMs = 2000.0, hitBeat = 2.0, bpm = 90, prevState = state)
        state = engine.checkExpiredChord(currentTimeMs = 2080.0, currentState = state)
        assertEquals(ChordVerdict.TOO_SLOW, state.chordVerdict)
        assertEquals(1, state.completedSteps)
    }

    @Test
    fun `3-pad advanced chord requires all 3 pads within 50ms to complete step`() {
        val engine = MissionJudgeEngine()
        val chord3Mission = MidiLearningMissions.byDifficulty(MissionDifficulty.ADVANCED)
            .first { it.steps.any { s -> s.requiredPads.size == 3 } }
        var state = engine.startMission(chord3Mission)
        val pads = state.nextExpectedPads.sorted()
        assertEquals(3, pads.size)

        state = engine.registerPadHit(pads[0], hitTimeMs = 500.0, hitBeat = 1.0, bpm = 80, prevState = state)
        state = engine.registerPadHit(pads[1], hitTimeMs = 515.0, hitBeat = 1.02, bpm = 80, prevState = state)
        assertFalse(state.isCompleted)
        state = engine.registerPadHit(pads[2], hitTimeMs = 535.0, hitBeat = 1.04, bpm = 80, prevState = state)
        assertEquals(ChordVerdict.SUCCESS, state.chordVerdict)
        assertEquals(1, state.chordHits)
    }
}
