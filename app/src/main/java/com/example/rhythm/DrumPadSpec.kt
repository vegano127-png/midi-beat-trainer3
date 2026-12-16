package com.example.rhythm

import androidx.compose.ui.graphics.Color

enum class PadCategory {
    BASS,
    SNARE,
    CYMBAL,
    TOM_FX
}

data class DrumPadSpec(
    val index: Int,          // 0..15 (0 = bottom-left P1, 15 = top-right P16)
    val padNumber: Int,      // 1..16 (displayed as P1..P16)
    val shortName: String,
    val fullName: String,
    val column: Int,         // 0..3 left to right
    val rowFromBottom: Int,  // 0..3 bottom to top
    val defaultMidiNote: Int,
    val category: PadCategory,
    val accentHex: Long,
    val colorName: String
) {
    val padCode: String get() = "P$padNumber"
    val accentColor: Color get() = Color(accentHex)
}

enum class MidiMapPreset(val label: String, val startNote: Int) {
    MPC_STANDARD("MPC 표준 (36–51)", 36),
    CHROMATIC_C2("크로매틱 C2 (48–63)", 48),
    CHROMATIC_C3("크로매틱 C3 (60–75)", 60)
}

object DrumPadCatalog {
    val pads: List<DrumPadSpec> = listOf(
        // Bottom row (rowFromBottom = 0): P1..P4
        DrumPadSpec(0, 1, "킥", "킥 드럼", 0, 0, 36, PadCategory.BASS, 0xFFFF2E43L, "빨강"),
        DrumPadSpec(1, 2, "림샷", "림샷", 1, 0, 37, PadCategory.SNARE, 0xFFFF7A1AL, "주황"),
        DrumPadSpec(2, 3, "스네어", "스네어 드럼", 2, 0, 38, PadCategory.SNARE, 0xFFFFE119L, "노랑"),
        DrumPadSpec(3, 4, "클랩", "핸드 클랩", 3, 0, 39, PadCategory.SNARE, 0xFF9EFF2EL, "연두"),

        // Second row (rowFromBottom = 1): P5..P8
        DrumPadSpec(4, 5, "닫힌햇", "클로즈드 하이햇", 0, 1, 40, PadCategory.CYMBAL, 0xFF00D65BL, "초록"),
        DrumPadSpec(5, 6, "열린햇", "오픈 하이햇", 1, 1, 41, PadCategory.CYMBAL, 0xFF00E5D4L, "청록"),
        DrumPadSpec(6, 7, "로우탐", "로우 탐", 2, 1, 42, PadCategory.TOM_FX, 0xFF2EC4FFL, "하늘"),
        DrumPadSpec(7, 8, "미드탐", "미드 탐", 3, 1, 43, PadCategory.TOM_FX, 0xFF2962FFL, "파랑"),

        // Third row (rowFromBottom = 2): P9..P12
        DrumPadSpec(8, 9, "하이탐", "하이 탐", 0, 2, 44, PadCategory.TOM_FX, 0xFF5B6BFFL, "남색"),
        DrumPadSpec(9, 10, "크래시", "크래시 심벌", 1, 2, 45, PadCategory.CYMBAL, 0xFFA855F7L, "보라"),
        DrumPadSpec(10, 11, "라이드", "라이드 벨", 2, 2, 46, PadCategory.CYMBAL, 0xFFD946EFL, "자주"),
        DrumPadSpec(11, 12, "카우벨", "카우벨", 3, 2, 47, PadCategory.TOM_FX, 0xFFFF4DA6L, "분홍"),

        // Top row (rowFromBottom = 3): P13..P16
        DrumPadSpec(12, 13, "셰이커", "셰이커", 0, 3, 48, PadCategory.CYMBAL, 0xFFB4692CL, "갈색"),
        DrumPadSpec(13, 14, "봉고저", "로우 봉고", 1, 3, 49, PadCategory.BASS, 0xFF94A3B8L, "회색"),
        DrumPadSpec(14, 15, "봉고고", "하이 봉고", 2, 3, 50, PadCategory.BASS, 0xFFF8FAFFL, "흰색"),
        DrumPadSpec(15, 16, "신스FX", "신스 이펙트", 3, 3, 51, PadCategory.TOM_FX, 0xFFFFC107L, "금색")
    )

    /**
     * Pads ordered top-to-bottom, left-to-right for rendering in a 4x4 UI grid
     * while keeping bottom-left as P1 (index 0).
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
