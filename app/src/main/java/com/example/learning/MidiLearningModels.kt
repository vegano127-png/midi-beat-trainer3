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

data class MidiLearningUiState(
    val activeSubTab: MidiLearnSubTab = MidiLearnSubTab.EXPLORER,
    val lastNoteEvent: MidiNoteEvent? = null,
    val lastPadIndex: Int? = null,
    val lastCcEvent: MidiControlChangeEvent? = null,
    val detectedCcValues: Map<Int, Int> = emptyMap(),
    val ccBindings: Map<CcTargetParam, CcBinding> = CcTargetParam.entries.associateWith { CcBinding(it) },
    val learningCcParam: CcTargetParam? = null,
    val selectedDifficulty: MissionDifficulty = MissionDifficulty.BEGINNER,
    val selectedMission: MidiMission = MidiLearningMissions.all.first(),
    val completedMissionIds: Set<String> = emptySet(),
    val missionBpm: Int = 85,
    val isMetronomeEnabled: Boolean = true,
    val currentBeatInBar: Int = 0,
    val evaluation: MissionEvaluationState = MissionEvaluationState()
)
