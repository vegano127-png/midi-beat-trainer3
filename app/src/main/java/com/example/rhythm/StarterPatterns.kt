package com.example.rhythm

object StarterPatterns {
    val boomBap = DrumPattern(
        id = "boom_bap",
        name = "붐뱁 101",
        subtitle = "킥, 스네어 & 8비트 하이햇",
        totalBeats = 8,
        notes = listOf(
            // Bar 1
            PatternNote(0.0, 0), // Kick
            PatternNote(0.0, 4), // CHH
            PatternNote(0.5, 4), // CHH
            PatternNote(1.0, 2), // Snare
            PatternNote(1.0, 4), // CHH
            PatternNote(1.5, 4), // CHH
            PatternNote(2.0, 4), // CHH
            PatternNote(2.5, 0), // Kick
            PatternNote(2.5, 4), // CHH
            PatternNote(3.0, 2), // Snare
            PatternNote(3.0, 4), // CHH
            PatternNote(3.5, 5), // Open Hat
            // Bar 2
            PatternNote(4.0, 0), // Kick
            PatternNote(4.0, 4), // CHH
            PatternNote(4.5, 4), // CHH
            PatternNote(5.0, 2), // Snare
            PatternNote(5.0, 4), // CHH
            PatternNote(5.5, 0), // Kick
            PatternNote(5.5, 4), // CHH
            PatternNote(6.0, 0), // Kick
            PatternNote(6.0, 4), // CHH
            PatternNote(6.5, 4), // CHH
            PatternNote(7.0, 2), // Snare
            PatternNote(7.0, 3), // Clap layer
            PatternNote(7.5, 5)  // Open Hat
        )
    )

    val fourOnFloor = DrumPattern(
        id = "four_floor",
        name = "포 온 더 플로어",
        subtitle = "정박 킥 & 엇박 하이햇",
        totalBeats = 4,
        notes = listOf(
            PatternNote(0.0, 0), // Kick
            PatternNote(0.5, 5), // OHH
            PatternNote(1.0, 0), // Kick
            PatternNote(1.0, 3), // Clap
            PatternNote(1.5, 5), // OHH
            PatternNote(2.0, 0), // Kick
            PatternNote(2.5, 5), // OHH
            PatternNote(3.0, 0), // Kick
            PatternNote(3.0, 3), // Clap
            PatternNote(3.5, 4)  // CHH
        )
    )

    val backbeatDrill = DrumPattern(
        id = "backbeat_drill",
        name = "기본 포켓",
        subtitle = "1-2-3-4 기본 리듬",
        totalBeats = 4,
        notes = listOf(
            PatternNote(0.0, 0), // Kick
            PatternNote(1.0, 2), // Snare
            PatternNote(2.0, 0), // Kick
            PatternNote(3.0, 2)  // Snare
        )
    )

    val padExplorer = DrumPattern(
        id = "pad_explorer",
        name = "그리드 탐험",
        subtitle = "탐, 크래시 & 퍼커션",
        totalBeats = 8,
        notes = listOf(
            PatternNote(0.0, 0),  // Kick
            PatternNote(0.0, 9),  // Crash
            PatternNote(1.0, 2),  // Snare
            PatternNote(1.5, 1),  // Rim
            PatternNote(2.0, 0),  // Kick
            PatternNote(2.5, 11), // Cowbell
            PatternNote(3.0, 2),  // Snare
            PatternNote(3.5, 6),  // Low Tom
            PatternNote(4.0, 0),  // Kick
            PatternNote(4.5, 7),  // Mid Tom
            PatternNote(5.0, 2),  // Snare
            PatternNote(5.5, 8),  // High Tom
            PatternNote(6.0, 0),  // Kick
            PatternNote(6.5, 13), // Bongo Lo
            PatternNote(7.0, 14), // Bongo Hi
            PatternNote(7.5, 10)  // Ride
        )
    )

    val all: List<DrumPattern> = listOf(
        backbeatDrill,
        boomBap,
        fourOnFloor,
        padExplorer
    )
}
