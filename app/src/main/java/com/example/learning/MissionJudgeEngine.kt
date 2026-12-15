package com.example.learning

import kotlin.math.abs
import kotlin.math.round

/**
 * Evaluates MIDI Learning Mode missions in real time:
 * - Simultaneous chord hits within 50ms (2-pad and 3-pad chords)
 * - Sequential / alternating / 16th-note / off-beat patterns
 * - Metronome-synced beat timing verdict: 정확함 / 약간 빠름 / 약간 느림
 */
class MissionJudgeEngine {

    private data class PendingPadHit(
        val padIndex: Int,
        val hitTimeMs: Double,
        val hitBeat: Double
    )

    private var currentMission: MidiMission = MidiLearningMissions.all.first()
    private var completedSteps: Int = 0
    private var accurateHits: Int = 0
    private var chordHits: Int = 0
    private var isCompleted: Boolean = false
    private val pendingChordHits = mutableListOf<PendingPadHit>()

    fun startMission(mission: MidiMission): MissionEvaluationState {
        currentMission = mission
        completedSteps = 0
        accurateHits = 0
        chordHits = 0
        isCompleted = false
        pendingChordHits.clear()

        val firstStep = mission.steps.firstOrNull()
        return MissionEvaluationState(
            isRunning = true,
            completedSteps = 0,
            targetRepetitions = mission.targetRepetitions,
            accurateHits = 0,
            chordHits = 0,
            nextExpectedPads = firstStep?.requiredPads ?: emptySet(),
            pendingChordPads = emptySet(),
            timingVerdict = null,
            lastDeltaMs = null,
            chordVerdict = ChordVerdict.NONE,
            lastChordSpreadMs = null,
            statusDetail = firstStep?.hint ?: mission.description,
            isCompleted = false
        )
    }

    fun stopMission(): MissionEvaluationState {
        pendingChordHits.clear()
        val firstStep = currentMission.steps.firstOrNull()
        return MissionEvaluationState(
            isRunning = false,
            completedSteps = 0,
            targetRepetitions = currentMission.targetRepetitions,
            accurateHits = 0,
            chordHits = 0,
            nextExpectedPads = firstStep?.requiredPads ?: emptySet(),
            pendingChordPads = emptySet(),
            statusDetail = "시작 버튼을 누르고 메트로놈에 맞춰 연주하세요."
        )
    }

    fun checkExpiredChord(currentTimeMs: Double, currentState: MissionEvaluationState): MissionEvaluationState {
        if (!currentState.isRunning || isCompleted || pendingChordHits.isEmpty()) return currentState
        val firstTimeMs = pendingChordHits.minOf { it.hitTimeMs }
        if (currentTimeMs - firstTimeMs > CHORD_SYNC_WINDOW_MS) {
            pendingChordHits.clear()
            return currentState.copy(
                pendingChordPads = emptySet(),
                chordVerdict = ChordVerdict.TOO_SLOW,
                statusDetail = "동시 타격 간격이 50ms를 초과했습니다. 함께 다시 눌러 보세요."
            )
        }
        return currentState
    }

    fun registerPadHit(
        padIndex: Int,
        hitTimeMs: Double,
        hitBeat: Double,
        bpm: Int,
        prevState: MissionEvaluationState
    ): MissionEvaluationState {
        if (!prevState.isRunning || isCompleted) return prevState

        val step = currentStep()
        val required = step.requiredPads

        if (padIndex !in required) {
            pendingChordHits.clear()
            val expectedNames = required.sorted().joinToString(", ") { "${it + 1}번" }
            return prevState.copy(
                pendingChordPads = emptySet(),
                chordVerdict = if (required.size > 1) ChordVerdict.INCOMPLETE else ChordVerdict.NONE,
                statusDetail = "패드 ${padIndex + 1}번 대신 ${expectedNames} 패드를 눌러 주세요."
            )
        }

        // Single-pad step
        if (required.size == 1) {
            pendingChordHits.clear()
            val (verdict, deltaMs) = evaluateBeatTiming(hitBeat, step, bpm)
            if (verdict == TimingVerdict.ACCURATE) accurateHits++
            completedSteps++
            val done = completedSteps >= currentMission.targetRepetitions
            if (done) isCompleted = true

            val nextStep = if (done) null else currentStep()
            return MissionEvaluationState(
                isRunning = !done,
                completedSteps = completedSteps,
                targetRepetitions = currentMission.targetRepetitions,
                accurateHits = accurateHits,
                chordHits = chordHits,
                nextExpectedPads = nextStep?.requiredPads ?: emptySet(),
                pendingChordPads = emptySet(),
                timingVerdict = verdict,
                lastDeltaMs = deltaMs,
                chordVerdict = ChordVerdict.NONE,
                lastChordSpreadMs = null,
                statusDetail = if (done) {
                    "미션 완료! 정확도 ${accurateHits}/${currentMission.targetRepetitions}"
                } else {
                    "${verdict.label} (${formatSignedMs(deltaMs)}) · 다음: ${nextStep?.hint.orEmpty()}"
                },
                isCompleted = done
            )
        }

        // Multi-pad simultaneous chord step (2 or 3 pads within 50ms)
        pendingChordHits.removeAll { hitTimeMs - it.hitTimeMs > CHORD_SYNC_WINDOW_MS }
        pendingChordHits.removeAll { it.padIndex == padIndex }
        pendingChordHits.add(PendingPadHit(padIndex, hitTimeMs, hitBeat))

        val hitPads = pendingChordHits.map { it.padIndex }.toSet()
        if (hitPads.containsAll(required)) {
            val minTime = pendingChordHits.minOf { it.hitTimeMs }
            val maxTime = pendingChordHits.maxOf { it.hitTimeMs }
            val spreadMs = (maxTime - minTime).toInt().coerceAtLeast(0)
            val avgBeat = pendingChordHits.map { it.hitBeat }.average()
            pendingChordHits.clear()

            if (spreadMs <= CHORD_SYNC_WINDOW_MS.toInt()) {
                val (verdict, deltaMs) = evaluateBeatTiming(avgBeat, step, bpm)
                if (verdict == TimingVerdict.ACCURATE) accurateHits++
                chordHits++
                completedSteps++
                val done = completedSteps >= currentMission.targetRepetitions
                if (done) isCompleted = true
                val nextStep = if (done) null else currentStep()

                return MissionEvaluationState(
                    isRunning = !done,
                    completedSteps = completedSteps,
                    targetRepetitions = currentMission.targetRepetitions,
                    accurateHits = accurateHits,
                    chordHits = chordHits,
                    nextExpectedPads = nextStep?.requiredPads ?: emptySet(),
                    pendingChordPads = emptySet(),
                    timingVerdict = verdict,
                    lastDeltaMs = deltaMs,
                    chordVerdict = ChordVerdict.SUCCESS,
                    lastChordSpreadMs = spreadMs,
                    statusDetail = if (done) {
                        "미션 완료! 동시 타격 ${chordHits}회 성공 (간격 ${spreadMs}ms)"
                    } else {
                        "동시 타격 성공 (${spreadMs}ms) · ${verdict.label} (${formatSignedMs(deltaMs)})"
                    },
                    isCompleted = done
                )
            } else {
                return prevState.copy(
                    pendingChordPads = emptySet(),
                    chordVerdict = ChordVerdict.TOO_SLOW,
                    lastChordSpreadMs = spreadMs,
                    statusDetail = "동시 타격 실패 (${spreadMs}ms > 50ms). 더 동시에 눌러 보세요."
                )
            }
        } else {
            val remaining = (required - hitPads).sorted().joinToString(", ") { "${it + 1}번" }
            return prevState.copy(
                pendingChordPads = hitPads,
                chordVerdict = ChordVerdict.INCOMPLETE,
                statusDetail = "50ms 이내에 ${remaining} 패드도 함께 누르세요!"
            )
        }
    }

    private fun currentStep(): MissionStep {
        val steps = currentMission.steps
        return steps[completedSteps % steps.size]
    }

    private fun evaluateBeatTiming(
        hitBeat: Double,
        step: MissionStep,
        bpm: Int
    ): Pair<TimingVerdict, Int> {
        val msPerBeat = 60_000.0 / bpm.coerceAtLeast(30)
        val subdivision = step.beatStepBeats.coerceAtLeast(0.125)
        val offset = step.beatOffsetBeats
        // Nearest grid point k * subdivision + offset
        val shifted = (hitBeat - offset) / subdivision
        val nearestGridBeat = round(shifted) * subdivision + offset
        val signedDeltaMs = ((hitBeat - nearestGridBeat) * msPerBeat).toInt()
        val absDelta = abs(signedDeltaMs)

        val verdict = when {
            absDelta <= ACCURATE_BEAT_WINDOW_MS -> TimingVerdict.ACCURATE
            signedDeltaMs < 0 -> TimingVerdict.SLIGHTLY_FAST
            else -> TimingVerdict.SLIGHTLY_SLOW
        }
        return verdict to signedDeltaMs
    }

    private fun formatSignedMs(ms: Int): String {
        return if (ms >= 0) "+${ms}ms" else "${ms}ms"
    }

    companion object {
        const val CHORD_SYNC_WINDOW_MS = 50.0
        const val ACCURATE_BEAT_WINDOW_MS = 55
    }
}
