package com.example.rhythm

import androidx.compose.ui.graphics.Color

enum class PadCategory {
    BASS,
    SNARE,
    CYMBAL,
    TOM_FX
}

data class DrumPadSpec(
    val index: Int,          // 0..15 (MIDI layout: 0 = bottom-left, 15 = top-right)
    val padNumber: Int,      // 1..4 (bottom-to-top row number in every column: 1, 2, 3, 4)
    val shortName: String,
    val fullName: String,
    val column: Int,         // 0..3 left to right
    val rowFromBottom: Int,  // 0..3 bottom to top
    val defaultMidiNote: Int,
    val category: PadCategory,
    val accentHex: Long,
    val colorName: String
) {
    val padCode: String get() = "P${index + 1}"
    val accentColor: Color get() = Color(accentHex)
}

enum class MidiMapPreset(val label: String, val startNote: Int) {
    MPC_STANDARD("MPC 표준 (36–51)", 36),
    CHROMATIC_C2("크로매틱 C2 (48–63)", 48),
    CHROMATIC_C3("크로매틱 C3 (60–75)", 60)
}

object DrumPadCatalog {
    val pads: List<DrumPadSpec> = listOf(
        // Bottom row (rowFromBottom = 0): Red family -> 1, 1, 1, 1
        DrumPadSpec(0, 1, "킥", "킥 드럼", 0, 0, 36, PadCategory.BASS, 0xFFC8001EL, "진한 빨강"),
        DrumPadSpec(1, 1, "림샷", "림샷", 1, 0, 37, PadCategory.SNARE, 0xFFFF2438L, "밝은 빨강"),
        DrumPadSpec(2, 1, "스네어", "스네어 드럼", 2, 0, 38, PadCategory.SNARE, 0xFFFF5E26L, "주황빛 빨강"),
        DrumPadSpec(3, 1, "클랩", "핸드 클랩", 3, 0, 39, PadCategory.SNARE, 0xFFFF3878L, "분홍빛 빨강"),

        // Second row from bottom (rowFromBottom = 1): Blue family -> 2, 2, 2, 2
        DrumPadSpec(4, 2, "닫힌햇", "클로즈드 하이햇", 0, 1, 40, PadCategory.CYMBAL, 0xFF1652E6L, "진한 파랑"),
        DrumPadSpec(5, 2, "열린햇", "오픈 하이햇", 1, 1, 41, PadCategory.CYMBAL, 0xFF38BDF8L, "하늘색"),
        DrumPadSpec(6, 2, "로우탐", "로우 탐", 2, 1, 42, PadCategory.TOM_FX, 0xFF00B4D8L, "청록빛 파랑"),
        DrumPadSpec(7, 2, "미드탐", "미드 탐", 3, 1, 43, PadCategory.TOM_FX, 0xFF4F46E5L, "남색"),

        // Third row from bottom (rowFromBottom = 2): Green family -> 3, 3, 3, 3
        DrumPadSpec(8, 3, "하이탐", "하이 탐", 0, 2, 44, PadCategory.TOM_FX, 0xFF169B46L, "진한 초록"),
        DrumPadSpec(9, 3, "크래시", "크래시 심벌", 1, 2, 45, PadCategory.CYMBAL, 0xFF2EE66BL, "밝은 초록"),
        DrumPadSpec(10, 3, "라이드", "라이드 벨", 2, 2, 46, PadCategory.CYMBAL, 0xFF8CE022L, "연두빛 초록"),
        DrumPadSpec(11, 3, "카우벨", "카우벨", 3, 2, 47, PadCategory.TOM_FX, 0xFF0ECBA0L, "청록빛 초록"),

        // Top row (rowFromBottom = 3): Yellow family -> 4, 4, 4, 4
        DrumPadSpec(12, 4, "셰이커", "셰이커", 0, 3, 48, PadCategory.CYMBAL, 0xFFE0A800L, "진한 노랑"),
        DrumPadSpec(13, 4, "봉고저", "로우 봉고", 1, 3, 49, PadCategory.BASS, 0xFFFFEA20L, "밝은 노랑"),
        DrumPadSpec(14, 4, "봉고고", "하이 봉고", 2, 3, 50, PadCategory.BASS, 0xFFFF981AL, "주황빛 노랑"),
        DrumPadSpec(15, 4, "신스FX", "신스 이펙트", 3, 3, 51, PadCategory.TOM_FX, 0xFFFFF380L, "크림 노랑")
    )

    /**
     * Pads ordered top-to-bottom, left-to-right for rendering in a 4x4 UI grid:
     * Row 4 (Yellow, top):    4   4   4   4
     * Row 3 (Green):          3   3   3   3
     * Row 2 (Blue):           2   2   2   2
     * Row 1 (Red, bottom):    1   1   1   1
     */
    val displayGridOrder: List<DrumPadSpec> = listOf(
        pads[12], pads[13], pads[14], pads[15],
        pads[8], pads[9], pads[10], pads[11],
        pads[4], pads[5], pads[6], pads[7],
        pads[0], pads[1], pads[2], pads[3]
    )

    fun padColor(padIndex: Int): Color {
        return pads[((padIndex % 16) + 16) % 16].accentColor
    }

    fun defaultNoteMap(preset: MidiMapPreset = MidiMapPreset.MPC_STANDARD): Map<Int, Int> {
        return pads.associate { pad -> pad.index to (preset.startNote + pad.index) }
    }
}
