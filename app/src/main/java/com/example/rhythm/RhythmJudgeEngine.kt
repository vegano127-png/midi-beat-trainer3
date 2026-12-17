package com.example.rhythm

import kotlin.math.abs

data class AutoTriggeredNote(
    val padIndex: Int,
    val soundName: String?,
    val feedback: JudgmentFeedback,
    val wasAudioPreScheduled: Boolean = false
)

data class ScheduledAutoAudioCue(
    val padIndex: Int,
    val soundName: String?,
    val targetTimeMs: Double
)

data class ChartStepResult(
    val expiredMisses: List<JudgmentFeedback> = emptyList(),
    val autoTriggered: List<AutoTriggeredNote> = emptyList()
)

/**
 * Pure Kotlin timing & judgment engine for falling rhythm notes.
 * Supports both:
 * 1) Looping beat-based DrumPatterns
 * 2) Absolute millisecond CustomChart JSON charts with per-note sound filenames
 */
class RhythmJudgeEngine(
    initialLookaheadMs: Double = 1750.0,
    initialPerfectWindowMs: Double = 110.0,
    initialGoodWindowMs: Double = 170.0,
    initialEarlyMissWindowMs: Double = 240.0
) {
    private data class TrackedNote(
        val id: Long,
        val padIndex: Int,
        val targetPosition: Double, // beat in pattern mode, or time_ms in custom chart mode
        val soundName: String? = null,
        var resolved: Boolean = false,
        var audioScheduled: Boolean = false
    )

    var lookaheadMs: Double = initialLookaheadMs.coerceIn(400.0, 5000.0)
        private set
    var perfectWindowMs: Double = initialPerfectWindowMs
        private set
    var goodWindowMs: Double = initialGoodWindowMs
        private set
    var earlyMissWindowMs: Double = initialEarlyMissWindowMs
        private set
    var judgmentOffsetMs: Int = 0
        private set

    private var pattern: DrumPattern = StarterPatterns.all.first()
    private var customChart: CustomChart? = null
    private var isCustomMode: Boolean = false

    private var nextNoteId: Long = 1L
    private var nextJudgmentId: Long = 1L
    private var spawnedUpToCycle: Int = -1
    private val trackedNotes = mutableListOf<TrackedNote>()
    private val defaultPadSounds = mutableMapOf<Int, String>()

    var stats: ScoreStats = ScoreStats()
        private set
    var perfectStreak: Int = 0
        private set

    fun setLookaheadMs(ms: Double) {
        lookaheadMs = ms.coerceIn(400.0, 5000.0)
    }

    fun setJudgmentWindows(windows: JudgmentWindows) {
        perfectWindowMs = windows.perfectMs.toDouble()
        goodWindowMs = windows.goodMs.toDouble()
        earlyMissWindowMs = windows.missMs.toDouble()
    }

    fun setJudgmentOffsetMs(offsetMs: Int) {
        judgmentOffsetMs = offsetMs.coerceIn(-150, 150)
    }

    fun setPattern(newPattern: DrumPattern) {
        pattern = newPattern
        customChart = null
        isCustomMode = false
        defaultPadSounds.clear()
        reset()
    }

    fun setCustomChart(chart: CustomChart) {
        customChart = chart
        isCustomMode = true
        defaultPadSounds.clear()
        for (entry in chart.notes) {
            val padIndex = normalizeLaneToPadIndex(entry.lane)
            if (entry.sound.isNotBlank() && !defaultPadSounds.containsKey(padIndex)) {
                defaultPadSounds[padIndex] = entry.sound
            }
        }
        reset()
    }

    fun reset() {
        trackedNotes.clear()
        spawnedUpToCycle = -1
        stats = ScoreStats()
        perfectStreak = 0

        if (isCustomMode) {
            val chart = customChart ?: return
            for (entry in chart.notes) {
                trackedNotes.add(
                    TrackedNote(
                        id = nextNoteId++,
                        padIndex = normalizeLaneToPadIndex(entry.lane),
                        targetPosition = entry.timeMs.toDouble(),
                        soundName = entry.sound.takeIf { it.isNotBlank() }
                    )
                )
            }
        }
    }

    // --- Beat-based Pattern Mode ---

    fun update(currentBeat: Double, bpm: Int): List<JudgmentFeedback> {
        if (isCustomMode) return emptyList()

        val msPerBeat = 60_000.0 / bpm.coerceAtLeast(30)
        val lookaheadBeats = lookaheadMs / msPerBeat
        val horizonBeat = currentBeat + lookaheadBeats + 0.5

        val cycleLength = pattern.totalBeats.coerceAtLeast(1)
        val maxCycleNeeded = (horizonBeat / cycleLength).toInt().coerceAtLeast(0)

        while (spawnedUpToCycle < maxCycleNeeded) {
            val nextCycle = spawnedUpToCycle + 1
            val cycleBaseBeat = nextCycle * cycleLength.toDouble()
            for (note in pattern.notes) {
                trackedNotes.add(
                    TrackedNote(
                        id = nextNoteId++,
                        padIndex = note.padIndex,
                        targetPosition = cycleBaseBeat + note.beatOffset
                    )
                )
            }
            spawnedUpToCycle = nextCycle
        }

        val expiredMisses = mutableListOf<JudgmentFeedback>()
        val iterator = trackedNotes.iterator()
        while (iterator.hasNext()) {
            val note = iterator.next()
            if (note.resolved) {
                iterator.remove()
                continue
            }
            val effectiveBeat = currentBeat + (judgmentOffsetMs / msPerBeat)
            val timeUntilHitMs = (note.targetPosition - effectiveBeat) * msPerBeat
            if (timeUntilHitMs < -goodWindowMs) {
                note.resolved = true
                stats = recordJudgment(stats, JudgmentType.MISS)
                expiredMisses.add(
                    JudgmentFeedback(
                        id = nextJudgmentId++,
                        type = JudgmentType.MISS,
                        deltaMs = null,
                        padIndex = note.padIndex,
                        combo = stats.combo,
                        perfectStreak = perfectStreak
                    )
                )
                iterator.remove()
            }
        }

        return expiredMisses
    }

    fun registerHit(padIndex: Int, currentBeat: Double, bpm: Int): JudgmentFeedback? {
        if (isCustomMode) return null
        val msPerBeat = 60_000.0 / bpm.coerceAtLeast(30)
        val effectiveBeat = currentBeat + (judgmentOffsetMs / msPerBeat)

        var bestCandidate: TrackedNote? = null
        var bestAbsDelta = Double.MAX_VALUE
        var bestSignedDelta = 0.0

        for (note in trackedNotes) {
            if (note.resolved || note.padIndex != padIndex) continue
            val signedDeltaMs = (effectiveBeat - note.targetPosition) * msPerBeat
            val absDelta = abs(signedDeltaMs)
            if (absDelta <= earlyMissWindowMs && absDelta < bestAbsDelta) {
                bestAbsDelta = absDelta
                bestSignedDelta = signedDeltaMs
                bestCandidate = note
            }
        }

        val target = bestCandidate ?: return null
        val judgmentType = when {
            bestAbsDelta <= perfectWindowMs -> JudgmentType.PERFECT
            bestAbsDelta <= goodWindowMs -> JudgmentType.GOOD
            else -> JudgmentType.MISS
        }

        target.resolved = true
        stats = recordJudgment(stats, judgmentType)

        return JudgmentFeedback(
            id = nextJudgmentId++,
            type = judgmentType,
            deltaMs = bestSignedDelta.toInt(),
            padIndex = padIndex,
            combo = stats.combo,
            perfectStreak = perfectStreak
        )
    }

    fun visibleFallingNotes(currentBeat: Double, bpm: Int): List<ActiveFallingNote> {
        if (isCustomMode) return emptyList()
        val msPerBeat = 60_000.0 / bpm.coerceAtLeast(30)
        return trackedNotes
            .asSequence()
            .filter { !it.resolved }
            .mapNotNull { note ->
                val timeUntilHitMs = (note.targetPosition - currentBeat) * msPerBeat
                if (timeUntilHitMs > lookaheadMs || timeUntilHitMs < -goodWindowMs) {
                    null
                } else {
                    val progress = (1.0 - (timeUntilHitMs / lookaheadMs)).toFloat()
                    ActiveFallingNote(
                        id = note.id,
                        padIndex = note.padIndex,
                        targetBeat = note.targetPosition,
                        progress = progress,
                        timeUntilHitMs = timeUntilHitMs,
                        soundName = note.soundName
                    )
                }
            }
            .sortedBy { it.targetBeat }
            .toList()
    }

    // --- Custom Millisecond Chart Mode ---

    fun collectAutoPlayAudioCues(
        currentTimeMs: Double,
        scheduleHorizonMs: Double = 140.0
    ): List<ScheduledAutoAudioCue> {
        if (!isCustomMode) return emptyList()
        val cues = mutableListOf<ScheduledAutoAudioCue>()
        val horizon = currentTimeMs + scheduleHorizonMs
        for (note in trackedNotes) {
            if (note.resolved || note.audioScheduled) continue
            if (note.targetPosition <= horizon && note.targetPosition >= currentTimeMs - 20.0) {
                note.audioScheduled = true
                cues.add(
                    ScheduledAutoAudioCue(
                        padIndex = note.padIndex,
                        soundName = note.soundName,
                        targetTimeMs = note.targetPosition
                    )
                )
            }
        }
        return cues
    }

    fun updateMs(currentTimeMs: Double, autoPlay: Boolean): ChartStepResult {
        if (!isCustomMode) return ChartStepResult()

        val expiredMisses = mutableListOf<JudgmentFeedback>()
        val autoTriggered = mutableListOf<AutoTriggeredNote>()

        for (note in trackedNotes) {
            if (note.resolved) continue
            val timeUntilHitMs = note.targetPosition - currentTimeMs

            if (autoPlay && timeUntilHitMs <= 0.0) {
                note.resolved = true
                stats = recordJudgment(stats, JudgmentType.PERFECT)
                val fb = JudgmentFeedback(
                    id = nextJudgmentId++,
                    type = JudgmentType.PERFECT,
                    deltaMs = 0,
                    padIndex = note.padIndex,
                    soundName = note.soundName,
                    combo = stats.combo,
                    perfectStreak = perfectStreak
                )
                autoTriggered.add(
                    AutoTriggeredNote(
                        padIndex = note.padIndex,
                        soundName = note.soundName,
                        feedback = fb,
                        wasAudioPreScheduled = note.audioScheduled
                    )
                )
            } else if (!autoPlay && (note.targetPosition - (currentTimeMs + judgmentOffsetMs)) < -goodWindowMs) {
                note.resolved = true
                stats = recordJudgment(stats, JudgmentType.MISS)
                expiredMisses.add(
                    JudgmentFeedback(
                        id = nextJudgmentId++,
                        type = JudgmentType.MISS,
                        deltaMs = null,
                        padIndex = note.padIndex,
                        soundName = note.soundName,
                        combo = stats.combo,
                        perfectStreak = perfectStreak
                    )
                )
            }
        }

        return ChartStepResult(
            expiredMisses = expiredMisses,
            autoTriggered = autoTriggered
        )
    }

    fun registerHitMs(padIndex: Int, currentTimeMs: Double): JudgmentFeedback? {
        if (!isCustomMode) return null
        val effectiveTimeMs = currentTimeMs + judgmentOffsetMs

        var bestCandidate: TrackedNote? = null
        var bestAbsDelta = Double.MAX_VALUE
        var bestSignedDelta = 0.0

        for (note in trackedNotes) {
            if (note.resolved || note.padIndex != padIndex) continue
            val signedDeltaMs = effectiveTimeMs - note.targetPosition
            val absDelta = abs(signedDeltaMs)
            if (absDelta <= earlyMissWindowMs && absDelta < bestAbsDelta) {
                bestAbsDelta = absDelta
                bestSignedDelta = signedDeltaMs
                bestCandidate = note
            }
        }

        val target = bestCandidate ?: return null
        val judgmentType = when {
            bestAbsDelta <= perfectWindowMs -> JudgmentType.PERFECT
            bestAbsDelta <= goodWindowMs -> JudgmentType.GOOD
            else -> JudgmentType.MISS
        }

        target.resolved = true
        stats = recordJudgment(stats, judgmentType)

        return JudgmentFeedback(
            id = nextJudgmentId++,
            type = judgmentType,
            deltaMs = bestSignedDelta.toInt(),
            padIndex = padIndex,
            soundName = target.soundName,
            combo = stats.combo,
            perfectStreak = perfectStreak
        )
    }

    fun visibleFallingNotesMs(currentTimeMs: Double): List<ActiveFallingNote> {
        if (!isCustomMode) return emptyList()
        return trackedNotes
            .asSequence()
            .filter { !it.resolved }
            .mapNotNull { note ->
                val timeUntilHitMs = note.targetPosition - currentTimeMs
                if (timeUntilHitMs > lookaheadMs || timeUntilHitMs < -goodWindowMs) {
                    null
                } else {
                    val progress = (1.0 - (timeUntilHitMs / lookaheadMs)).toFloat()
                    ActiveFallingNote(
                        id = note.id,
                        padIndex = note.padIndex,
                        targetBeat = note.targetPosition,
                        progress = progress,
                        timeUntilHitMs = timeUntilHitMs,
                        soundName = note.soundName
                    )
                }
            }
            .sortedBy { it.targetBeat }
            .toList()
    }

    fun resolveSoundForPad(padIndex: Int, currentTimeMs: Double): String? {
        if (!isCustomMode) return null
        val upcoming = trackedNotes.firstOrNull {
            !it.resolved && it.padIndex == padIndex && it.targetPosition >= currentTimeMs - goodWindowMs && it.soundName != null
        }
        return upcoming?.soundName ?: defaultPadSounds[padIndex]
    }

    fun padsWithinLeadTime(
        currentBeat: Double,
        bpm: Int,
        leadWindowMs: Double = 400.0
    ): Set<Int> {
        if (isCustomMode) return emptySet()
        val msPerBeat = 60_000.0 / bpm.coerceAtLeast(30)
        return trackedNotes
            .asSequence()
            .filter { !it.resolved }
            .filter { note ->
                val timeUntilHitMs = (note.targetPosition - currentBeat) * msPerBeat
                timeUntilHitMs in -goodWindowMs..leadWindowMs
            }
            .map { it.padIndex }
            .toSet()
    }

    fun padsWithinLeadTimeMs(
        currentTimeMs: Double,
        leadWindowMs: Double = 400.0
    ): Set<Int> {
        if (!isCustomMode) return emptySet()
        return trackedNotes
            .asSequence()
            .filter { !it.resolved }
            .filter { note ->
                val timeUntilHitMs = note.targetPosition - currentTimeMs
                timeUntilHitMs in -goodWindowMs..leadWindowMs
            }
            .map { it.padIndex }
            .toSet()
    }

    fun isCustomChartFinished(currentTimeMs: Double): Boolean {
        if (!isCustomMode) return false
        val duration = customChart?.durationMs ?: 0L
        return currentTimeMs > duration + 1500.0 && trackedNotes.none { !it.resolved }
    }

    private fun normalizeLaneToPadIndex(lane: Int): Int {
        return ((lane % 16) + 16) % 16
    }

    private fun recordJudgment(current: ScoreStats, type: JudgmentType): ScoreStats {
        return when (type) {
            JudgmentType.PERFECT -> {
                perfectStreak++
                val newCombo = current.combo + 1
                current.copy(
                    score = current.score + type.points,
                    combo = newCombo,
                    maxCombo = maxOf(current.maxCombo, newCombo),
                    perfectCount = current.perfectCount + 1
                )
            }
            JudgmentType.GOOD -> {
                perfectStreak = 0
                val newCombo = current.combo + 1
                current.copy(
                    score = current.score + type.points,
                    combo = newCombo,
                    maxCombo = maxOf(current.maxCombo, newCombo),
                    goodCount = current.goodCount + 1
                )
            }
            JudgmentType.MISS -> {
                perfectStreak = 0
                current.copy(
                    combo = 0,
                    missCount = current.missCount + 1
                )
            }
        }
    }
}
