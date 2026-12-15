package com.example.learning

object MidiLearningMissions {

    val beginner: List<MidiMission> = listOf(
        MidiMission(
            id = "beg_01",
            difficulty = MissionDifficulty.BEGINNER,
            numberInTier = 1,
            title = "패드 1을 4비트로 8번 치세요",
            description = "가장 기본이 되는 패드 1(킥)을 정박(4분음표)에 맞춰 8번 연주합니다.",
            recommendedBpm = 80,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(0), beatStepBeats = 1.0, hint = "패드 1 · 정박 4비트"))
        ),
        MidiMission(
            id = "beg_02",
            difficulty = MissionDifficulty.BEGINNER,
            numberInTier = 2,
            title = "패드 3(스네어)을 4비트로 8번 치세요",
            description = "패드 3(스네어)을 메트로놈 클릭에 맞춰 8번 일정하게 치세요.",
            recommendedBpm = 85,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(2), beatStepBeats = 1.0, hint = "패드 3 · 정박 4비트"))
        ),
        MidiMission(
            id = "beg_03",
            difficulty = MissionDifficulty.BEGINNER,
            numberInTier = 3,
            title = "패드 5(닫힌 하이햇)를 8비트로 8번 치세요",
            description = "패드 5를 한 박자에 두 번씩(8분음표 간격) 8번 연속으로 치세요.",
            recommendedBpm = 78,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(4), beatStepBeats = 0.5, hint = "패드 5 · 8비트"))
        ),
        MidiMission(
            id = "beg_04",
            difficulty = MissionDifficulty.BEGINNER,
            numberInTier = 4,
            title = "패드 2(림샷)를 4비트로 8번 치세요",
            description = "약한 손가락 힘 조절을 연습하며 패드 2를 4비트로 8번 치세요.",
            recommendedBpm = 85,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(1), beatStepBeats = 1.0, hint = "패드 2 · 정박 4비트"))
        ),
        MidiMission(
            id = "beg_05",
            difficulty = MissionDifficulty.BEGINNER,
            numberInTier = 5,
            title = "패드 4(클랩)를 4비트로 8번 치세요",
            description = "패드 4를 정박에 맞춰 깔끔하게 8번 타격하세요.",
            recommendedBpm = 90,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(3), beatStepBeats = 1.0, hint = "패드 4 · 정박 4비트"))
        ),
        MidiMission(
            id = "beg_06",
            difficulty = MissionDifficulty.BEGINNER,
            numberInTier = 6,
            title = "패드 1(킥)을 8비트로 12번 치세요",
            description = "킥 드럼의 빠른 8비트 더블 스트로크 감각을 12번 익혀 봅니다.",
            recommendedBpm = 80,
            targetRepetitions = 12,
            steps = listOf(MissionStep(setOf(0), beatStepBeats = 0.5, hint = "패드 1 · 8비트"))
        ),
        MidiMission(
            id = "beg_07",
            difficulty = MissionDifficulty.BEGINNER,
            numberInTier = 7,
            title = "패드 6(열린 하이햇)을 4비트로 8번 치세요",
            description = "두 번째 줄 패드 6의 위치를 익히며 4비트로 8번 연주하세요.",
            recommendedBpm = 88,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(5), beatStepBeats = 1.0, hint = "패드 6 · 정박 4비트"))
        ),
        MidiMission(
            id = "beg_08",
            difficulty = MissionDifficulty.BEGINNER,
            numberInTier = 8,
            title = "패드 7(로우 탐)을 8비트로 12번 치세요",
            description = "일정한 간격을 유지하며 패드 7을 8비트로 12번 치세요.",
            recommendedBpm = 82,
            targetRepetitions = 12,
            steps = listOf(MissionStep(setOf(6), beatStepBeats = 0.5, hint = "패드 7 · 8비트"))
        ),
        MidiMission(
            id = "beg_09",
            difficulty = MissionDifficulty.BEGINNER,
            numberInTier = 9,
            title = "패드 10(크래시)을 4비트로 8번 치세요",
            description = "상단 심벌 라인의 패드 10을 정박 4비트로 8번 타격하세요.",
            recommendedBpm = 92,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(9), beatStepBeats = 1.0, hint = "패드 10 · 정박 4비트"))
        ),
        MidiMission(
            id = "beg_10",
            difficulty = MissionDifficulty.BEGINNER,
            numberInTier = 10,
            title = "패드 3(스네어)을 8비트로 16번 치세요",
            description = "초급 마무리 미션! 패드 3을 흔들림 없이 8비트로 16번 완주하세요.",
            recommendedBpm = 86,
            targetRepetitions = 16,
            steps = listOf(MissionStep(setOf(2), beatStepBeats = 0.5, hint = "패드 3 · 8비트 16회"))
        )
    )

    val intermediate: List<MidiMission> = listOf(
        MidiMission(
            id = "int_01",
            difficulty = MissionDifficulty.INTERMEDIATE,
            numberInTier = 1,
            title = "패드 1과 2를 번갈아 치세요",
            description = "두 손가락으로 패드 1 → 패드 2 순서로 4비트에 맞춰 8번 번갈아 치세요.",
            recommendedBpm = 85,
            targetRepetitions = 8,
            steps = listOf(
                MissionStep(setOf(0), beatStepBeats = 1.0, hint = "패드 1"),
                MissionStep(setOf(1), beatStepBeats = 1.0, hint = "패드 2")
            )
        ),
        MidiMission(
            id = "int_02",
            difficulty = MissionDifficulty.INTERMEDIATE,
            numberInTier = 2,
            title = "패드 1과 3을 동시에 치세요",
            description = "패드 1(킥)과 패드 3(스네어)을 50ms 이내에 동시에 8번 타격하세요.",
            recommendedBpm = 80,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(0, 2), beatStepBeats = 1.0, hint = "패드 1 + 3 동시"))
        ),
        MidiMission(
            id = "int_03",
            difficulty = MissionDifficulty.INTERMEDIATE,
            numberInTier = 3,
            title = "패드 1(킥)과 3(스네어)을 번갈아 치세요",
            description = "기본 쿵-딱 리듬으로 패드 1과 3을 4비트 간격으로 8번 번갈아 치세요.",
            recommendedBpm = 90,
            targetRepetitions = 8,
            steps = listOf(
                MissionStep(setOf(0), beatStepBeats = 1.0, hint = "패드 1(킥)"),
                MissionStep(setOf(2), beatStepBeats = 1.0, hint = "패드 3(스네어)")
            )
        ),
        MidiMission(
            id = "int_04",
            difficulty = MissionDifficulty.INTERMEDIATE,
            numberInTier = 4,
            title = "패드 1과 5(하이햇)를 동시에 치세요",
            description = "실전 힙합/팝 기본 자세! 패드 1과 5를 50ms 이내에 동시에 8번 치세요.",
            recommendedBpm = 85,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(0, 4), beatStepBeats = 1.0, hint = "패드 1 + 5 동시"))
        ),
        MidiMission(
            id = "int_05",
            difficulty = MissionDifficulty.INTERMEDIATE,
            numberInTier = 5,
            title = "패드 3과 5를 8비트로 번갈아 치세요",
            description = "스네어(3)와 하이햇(5)을 8분음표 속도로 12번 번갈아 연주하세요.",
            recommendedBpm = 84,
            targetRepetitions = 12,
            steps = listOf(
                MissionStep(setOf(2), beatStepBeats = 0.5, hint = "패드 3"),
                MissionStep(setOf(4), beatStepBeats = 0.5, hint = "패드 5")
            )
        ),
        MidiMission(
            id = "int_06",
            difficulty = MissionDifficulty.INTERMEDIATE,
            numberInTier = 6,
            title = "패드 3과 4(스네어+클랩)를 동시에 치세요",
            description = "두툼한 스네어 레이어링을 위해 패드 3과 4를 50ms 이내에 동시에 8번 치세요.",
            recommendedBpm = 85,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(2, 3), beatStepBeats = 1.0, hint = "패드 3 + 4 동시"))
        ),
        MidiMission(
            id = "int_07",
            difficulty = MissionDifficulty.INTERMEDIATE,
            numberInTier = 7,
            title = "패드 7과 8(탐)을 8비트로 번갈아 치세요",
            description = "로우 탐(7)과 미드 탐(8)을 8비트 필인처럼 12번 번갈아 치세요.",
            recommendedBpm = 86,
            targetRepetitions = 12,
            steps = listOf(
                MissionStep(setOf(6), beatStepBeats = 0.5, hint = "패드 7"),
                MissionStep(setOf(7), beatStepBeats = 0.5, hint = "패드 8")
            )
        ),
        MidiMission(
            id = "int_08",
            difficulty = MissionDifficulty.INTERMEDIATE,
            numberInTier = 8,
            title = "패드 1과 10(킥+크래시)을 동시에 치세요",
            description = "마디 첫 박 강조! 하단 패드 1과 상단 패드 10을 동시에 6번 타격하세요.",
            recommendedBpm = 82,
            targetRepetitions = 6,
            steps = listOf(MissionStep(setOf(0, 9), beatStepBeats = 1.0, hint = "패드 1 + 10 동시"))
        ),
        MidiMission(
            id = "int_09",
            difficulty = MissionDifficulty.INTERMEDIATE,
            numberInTier = 9,
            title = "패드 1 → 3 → 5 → 3 순서로 번갈아 치세요",
            description = "세 손가락 이동을 연습하며 8비트에 맞춰 12스텝을 연주하세요.",
            recommendedBpm = 84,
            targetRepetitions = 12,
            steps = listOf(
                MissionStep(setOf(0), beatStepBeats = 0.5, hint = "패드 1"),
                MissionStep(setOf(2), beatStepBeats = 0.5, hint = "패드 3"),
                MissionStep(setOf(4), beatStepBeats = 0.5, hint = "패드 5"),
                MissionStep(setOf(2), beatStepBeats = 0.5, hint = "패드 3")
            )
        ),
        MidiMission(
            id = "int_10",
            difficulty = MissionDifficulty.INTERMEDIATE,
            numberInTier = 10,
            title = "패드 1+5 동시 후 패드 3+5 동시 번갈아 치기",
            description = "중급 완성! (1+5) 동시 타격과 (3+5) 동시 타격을 4비트로 8번 번갈아 치세요.",
            recommendedBpm = 86,
            targetRepetitions = 8,
            steps = listOf(
                MissionStep(setOf(0, 4), beatStepBeats = 1.0, hint = "패드 1 + 5 동시"),
                MissionStep(setOf(2, 4), beatStepBeats = 1.0, hint = "패드 3 + 5 동시")
            )
        )
    )

    val advanced: List<MidiMission> = listOf(
        MidiMission(
            id = "adv_01",
            difficulty = MissionDifficulty.ADVANCED,
            numberInTier = 1,
            title = "패드 1, 2, 3을 동시에 치세요",
            description = "세 손가락으로 패드 1, 2, 3을 50ms 이내에 동시에 6번 타격하세요.",
            recommendedBpm = 80,
            targetRepetitions = 6,
            steps = listOf(MissionStep(setOf(0, 1, 2), beatStepBeats = 1.0, hint = "패드 1 + 2 + 3 동시"))
        ),
        MidiMission(
            id = "adv_02",
            difficulty = MissionDifficulty.ADVANCED,
            numberInTier = 2,
            title = "패드 1-2-1-3 패턴을 16분음표로 치세요",
            description = "16분음표 간격(한 박자에 4타)으로 1 → 2 → 1 → 3 패턴을 16스텝 연주하세요.",
            recommendedBpm = 72,
            targetRepetitions = 16,
            steps = listOf(
                MissionStep(setOf(0), beatStepBeats = 0.25, hint = "16분 · 패드 1"),
                MissionStep(setOf(1), beatStepBeats = 0.25, hint = "16분 · 패드 2"),
                MissionStep(setOf(0), beatStepBeats = 0.25, hint = "16분 · 패드 1"),
                MissionStep(setOf(2), beatStepBeats = 0.25, hint = "16분 · 패드 3")
            )
        ),
        MidiMission(
            id = "adv_03",
            difficulty = MissionDifficulty.ADVANCED,
            numberInTier = 3,
            title = "엇박(오프비트)으로 패드 5를 8번 치세요",
            description = "메트로놈 클릭 사이('앤' 박자)를 노려 엇박으로 패드 5를 8번 치세요.",
            recommendedBpm = 84,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(4), beatStepBeats = 1.0, beatOffsetBeats = 0.5, hint = "엇박 · 패드 5"))
        ),
        MidiMission(
            id = "adv_04",
            difficulty = MissionDifficulty.ADVANCED,
            numberInTier = 4,
            title = "패드 1, 3, 5(킥+스네어+하이햇) 동시 타격",
            description = "풀 드럼 임팩트! 패드 1, 3, 5 세 개를 50ms 이내에 동시에 8번 치세요.",
            recommendedBpm = 82,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(0, 2, 4), beatStepBeats = 1.0, hint = "패드 1 + 3 + 5 동시"))
        ),
        MidiMission(
            id = "adv_05",
            difficulty = MissionDifficulty.ADVANCED,
            numberInTier = 5,
            title = "패드 1-5-3-5 리듬을 16분음표로 치세요",
            description = "펑키한 16분음표 그루브! 1 → 5 → 3 → 5 순서를 16스텝 정확히 치세요.",
            recommendedBpm = 74,
            targetRepetitions = 16,
            steps = listOf(
                MissionStep(setOf(0), beatStepBeats = 0.25, hint = "16분 · 패드 1"),
                MissionStep(setOf(4), beatStepBeats = 0.25, hint = "16분 · 패드 5"),
                MissionStep(setOf(2), beatStepBeats = 0.25, hint = "16분 · 패드 3"),
                MissionStep(setOf(4), beatStepBeats = 0.25, hint = "16분 · 패드 5")
            )
        ),
        MidiMission(
            id = "adv_06",
            difficulty = MissionDifficulty.ADVANCED,
            numberInTier = 6,
            title = "엇박으로 패드 3과 6을 번갈아 치세요",
            description = "메트로놈 사이 엇박마다 패드 3(스네어)과 패드 6(열린 하이햇)을 번갈아 8번 치세요.",
            recommendedBpm = 85,
            targetRepetitions = 8,
            steps = listOf(
                MissionStep(setOf(2), beatStepBeats = 1.0, beatOffsetBeats = 0.5, hint = "엇박 · 패드 3"),
                MissionStep(setOf(5), beatStepBeats = 1.0, beatOffsetBeats = 0.5, hint = "엇박 · 패드 6")
            )
        ),
        MidiMission(
            id = "adv_07",
            difficulty = MissionDifficulty.ADVANCED,
            numberInTier = 7,
            title = "패드 1, 3, 10(킥+스네어+크래시) 동시 타격",
            description = "넓은 패드 간격에서 패드 1, 3, 10을 50ms 이내에 동시에 6번 치세요.",
            recommendedBpm = 80,
            targetRepetitions = 6,
            steps = listOf(MissionStep(setOf(0, 2, 9), beatStepBeats = 1.0, hint = "패드 1 + 3 + 10 동시"))
        ),
        MidiMission(
            id = "adv_08",
            difficulty = MissionDifficulty.ADVANCED,
            numberInTier = 8,
            title = "패드 7-8-9-3 탐 필인을 16분음표로 치세요",
            description = "상승하는 탐 필인(7 → 8 → 9 → 3)을 16분음표로 16스텝 연주하세요.",
            recommendedBpm = 75,
            targetRepetitions = 16,
            steps = listOf(
                MissionStep(setOf(6), beatStepBeats = 0.25, hint = "16분 · 패드 7"),
                MissionStep(setOf(7), beatStepBeats = 0.25, hint = "16분 · 패드 8"),
                MissionStep(setOf(8), beatStepBeats = 0.25, hint = "16분 · 패드 9"),
                MissionStep(setOf(2), beatStepBeats = 0.25, hint = "16분 · 패드 3")
            )
        ),
        MidiMission(
            id = "adv_09",
            difficulty = MissionDifficulty.ADVANCED,
            numberInTier = 9,
            title = "엇박으로 패드 1+4 동시 타격을 8번 치세요",
            description = "엇박 타이밍과 2패드 동시 타격(50ms 이내)을 결합한 고급 연습입니다.",
            recommendedBpm = 82,
            targetRepetitions = 8,
            steps = listOf(MissionStep(setOf(0, 3), beatStepBeats = 1.0, beatOffsetBeats = 0.5, hint = "엇박 · 패드 1+4 동시"))
        ),
        MidiMission(
            id = "adv_10",
            difficulty = MissionDifficulty.ADVANCED,
            numberInTier = 10,
            title = "패드 1+3+5 동시 후 2-4-2-3 16분음표 콤보",
            description = "마스터 미션! 3패드 동시 타격과 빠른 16분음표 패드 이동을 10스텝 완주하세요.",
            recommendedBpm = 76,
            targetRepetitions = 10,
            steps = listOf(
                MissionStep(setOf(0, 2, 4), beatStepBeats = 1.0, hint = "패드 1+3+5 동시"),
                MissionStep(setOf(1), beatStepBeats = 0.25, hint = "16분 · 패드 2"),
                MissionStep(setOf(3), beatStepBeats = 0.25, hint = "16분 · 패드 4"),
                MissionStep(setOf(1), beatStepBeats = 0.25, hint = "16분 · 패드 2"),
                MissionStep(setOf(2), beatStepBeats = 0.25, hint = "16분 · 패드 3")
            )
        )
    )

    val all: List<MidiMission> = beginner + intermediate + advanced

    fun byDifficulty(difficulty: MissionDifficulty): List<MidiMission> {
        return when (difficulty) {
            MissionDifficulty.BEGINNER -> beginner
            MissionDifficulty.INTERMEDIATE -> intermediate
            MissionDifficulty.ADVANCED -> advanced
        }
    }
}
