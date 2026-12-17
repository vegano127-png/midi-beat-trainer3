package com.example.learning

import com.example.midi.MidiControlChangeEvent
import com.example.midi.MidiNoteEvent

enum class MidiLearnSubTab(val label: String) {
    EXPLORER("MIDI · 노브 탐험"),
    MISSIONS("단계별 미션")
}

enum class CcTargetParam(
    val label: String,
    val description: String,
    val defaultCc: Int,
    val defaultValue: Int
) {
    MASTER_VOLUME("마스터 볼륨", "전체 드럼 출력 음량을 조절합니다", 7, 102),
    DRUM_PITCH("드럼 피치(음높이)", "드럼 소리의 음높이(-12 ~ +12 반음)를 조절합니다", 74, 64),
    FILTER_BRIGHTNESS("필터(밝기)", "고역 필터 밝기(어둡게 ~ 선명하게)를 조절합니다", 71, 127)
}

data class CcBinding(
    val param: CcTargetParam,
    val ccNumber: Int = param.defaultCc,
    val value: Int = param.defaultValue
)

enum class MissionDifficulty(val label: String) {
    BEGINNER("초급"),
    INTERMEDIATE("중급"),
    ADVANCED("고급")
}

enum class TimingVerdict(val label: String) {
    ACCURATE("정확함"),
    SLIGHTLY_FAST("약간 빠름"),
    SLIGHTLY_SLOW("약간 느림")
}

enum class ChordVerdict(val label: String) {
    NONE(""),
    SUCCESS("동시 타격 성공"),
    TOO_SLOW("동시 타격 실패 (50ms 초과)"),
    INCOMPLETE("필요한 패드를 함께 누르세요")
}

data class MissionStep(
    val requiredPads: Set<Int>,     // 0..15 pad indices
    val beatStepBeats: Double = 1.0,// 1.0=4비트, 0.5=8비트, 0.25=16분음표
    val beatOffsetBeats: Double = 0.0, // 0.5 for off-beat syncopation
    val hint: String = ""
)

data class MidiMission(
    val id: String,
    val difficulty: MissionDifficulty,
    val numberInTier: Int,
    val title: String,
    val description: String,
    val recommendedBpm: Int,
    val targetRepetitions: Int,
    val steps: List<MissionStep>
)

data class MissionEvaluationState(
    val isRunning: Boolean = false,
    val completedSteps: Int = 0,
    val targetRepetitions: Int = 8,
    val accurateHits: Int = 0,
    val chordHits: Int = 0,
    val nextExpectedPads: Set<Int> = emptySet(),
    val pendingChordPads: Set<Int> = emptySet(),
    val timingVerdict: TimingVerdict? = null,
    val lastDeltaMs: Int? = null,
    val chordVerdict: ChordVerdict = ChordVerdict.NONE,
    val lastChordSpreadMs: Int? = null,
    val statusDetail: String = "시작 버튼을 누르고 메트로놈에 맞춰 연주하세요.",
    val isCompleted: Boolean = false
)

enum class KnobFunction(
    val label: String,
    val description: String,
    val defaultValue: Int
) {
    NONE("사용 안 함", "할당된 기능 없음", 64),
    MASTER_VOLUME("마스터 볼륨", "전체 소리 크기 (0~100%)", 102),
    BPM_TEMPO("BPM / 템포 조절", "연습 템포 (50~200 BPM)", 42),
    NOTE_SPEED("음표 낙하 속도", "낙하 배속 (0.5x~2.5x)", 32),
    JUDGMENT_OFFSET("판정 타이밍(오프셋)", "판정 보정 (-150~+150ms)", 64),
    DRUM_PITCH("드럼 피치(음높이)", "음높이 (-12~+12 반음)", 64),
    FILTER_BRIGHTNESS("필터(밝기)", "고역 필터 밝기 (0~100%)", 127),
    METRONOME_VOLUME("메트로놈 볼륨", "클릭 소리 크기 (0~100%)", 100),
    BGM_VOLUME("배경 음악(BGM) 볼륨", "반주 및 BGM 크기 (0~100%)", 100);

    fun formatValue(rawCc: Int): String {
        val c = rawCc.coerceIn(0, 127)
        return when (this) {
            NONE -> "할당 없음 ($c)"
            MASTER_VOLUME -> "${kotlin.math.round((c / 127f) * 100f).toInt()}%"
            BPM_TEMPO -> "${50 + kotlin.math.round((c / 127.0) * 150.0).toInt()} BPM"
            NOTE_SPEED -> {
                val snapped = kotlin.math.round((0.5f + (c / 127f) * 2.0f) * 20f) / 20f
                String.format(java.util.Locale.US, "%.2fx", snapped)
            }
            JUDGMENT_OFFSET -> {
                val ms = when {
                    c == 64 -> 0
                    c < 64 -> kotlin.math.round(((c - 64) / 64.0) * 150.0).toInt()
                    else -> kotlin.math.round(((c - 64) / 63.0) * 150.0).toInt()
                }
                if (ms > 0) "+${ms}ms" else "${ms}ms"
            }
            DRUM_PITCH -> {
                val st = when {
                    c == 64 -> 0.0
                    c < 64 -> ((c - 64) / 64.0) * 12.0
                    else -> ((c - 64) / 63.0) * 12.0
                }
                val rounded = kotlin.math.round(st * 10.0) / 10.0
                val sign = if (rounded > 0.0) "+" else ""
                "$sign${String.format(java.util.Locale.US, "%.1f", rounded)} 반음"
            }
            FILTER_BRIGHTNESS -> "${kotlin.math.round((c / 127f) * 100f).toInt()}%"
            METRONOME_VOLUME -> "${kotlin.math.round((c / 127f) * 100f).toInt()}%"
            BGM_VOLUME -> "${kotlin.math.round((c / 127f) * 100f).toInt()}%"
        }
    }
}

data class KnobMappingSlot(
    val knobIndex: Int, // 0..7 -> 노브 1..8
    val ccNumber: Int,
    val function: KnobFunction,
    val lastValue: Int = function.defaultValue
) {
    val label: String get() = "노브 ${knobIndex + 1}"
}

data class LiveKnobFeedback(
    val knobLabel: String,
    val functionLabel: String,
    val ccNumber: Int,
    val rawValue: Int,
    val formattedValue: String
)

fun defaultKnobMappings(): List<KnobMappingSlot> = listOf(
    KnobMappingSlot(0, ccNumber = 7, function = KnobFunction.MASTER_VOLUME),
    KnobMappingSlot(1, ccNumber = 10, function = KnobFunction.BPM_TEMPO),
    KnobMappingSlot(2, ccNumber = 72, function = KnobFunction.NOTE_SPEED),
    KnobMappingSlot(3, ccNumber = 73, function = KnobFunction.JUDGMENT_OFFSET),
    KnobMappingSlot(4, ccNumber = 74, function = KnobFunction.DRUM_PITCH),
    KnobMappingSlot(5, ccNumber = 71, function = KnobFunction.FILTER_BRIGHTNESS),
    KnobMappingSlot(6, ccNumber = 75, function = KnobFunction.METRONOME_VOLUME),
    KnobMappingSlot(7, ccNumber = 76, function = KnobFunction.BGM_VOLUME)
)

data class MidiLearningUiState(
    val activeSubTab: MidiLearnSubTab = MidiLearnSubTab.EXPLORER,
    val lastNoteEvent: MidiNoteEvent? = null,
    val lastPadIndex: Int? = null,
    val lastCcEvent: MidiControlChangeEvent? = null,
    val detectedCcValues: Map<Int, Int> = emptyMap(),
    val ccBindings: Map<CcTargetParam, CcBinding> = CcTargetParam.entries.associateWith { CcBinding(it) },
    val learningCcParam: CcTargetParam? = null,
    val knobMappings: List<KnobMappingSlot> = defaultKnobMappings(),
    val learningKnobIndex: Int? = null,
    val liveKnobFeedback: LiveKnobFeedback? = null,
    val selectedDifficulty: MissionDifficulty = MissionDifficulty.BEGINNER,
    val selectedMission: MidiMission = MidiLearningMissions.all.first(),
    val completedMissionIds: Set<String> = emptySet(),
    val missionBpm: Int = 85,
    val isMetronomeEnabled: Boolean = true,
    val currentBeatInBar: Int = 0,
    val evaluation: MissionEvaluationState = MissionEvaluationState()
)
