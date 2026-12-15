package com.example.rhythm

import androidx.compose.ui.graphics.Color

enum class PadCategory {
    BASS,
    SNARE,
    CYMBAL,
    TOM_FX
}

data class DrumPadSpec(
    val index: Int,          // 0..15 (0 = bottom-left Pad 1, 15 = top-right Pad 16)
    val padNumber: Int,      // 1..16
    val shortName: String,   // e.g. "KICK"
    val fullName: String,
    val column: Int,         // 0..3 left to right
    val rowFromBottom: Int,  // 0..3 bottom to top
    val defaultMidiNote: Int,
    val category: PadCategory,
    val accentHex: Long
) {
    val accentColor: Color get() = Color(accentHex)
}

enum class MidiMapPreset(val label: String, val startNote: Int) {
    MPC_STANDARD("MPC 표준 (36–51)", 36),
    CHROMATIC_C2("크로매틱 C2 (48–63)", 48),
    CHROMATIC_C3("크로매틱 C3 (60–75)", 60)
}

object DrumPadCatalog {
    val pads: List<DrumPadSpec> = listOf(
        // Bottom row (rowFromBottom = 0): Pads 1..4
        DrumPadSpec(0, 1, "킥", "킥 드럼", 0, 0, 36, PadCategory.BASS, 0xFFFF6B2CL),
        DrumPadSpec(1, 2, "림샷", "림샷", 1, 0, 37, PadCategory.SNARE, 0xFFFF8F40L),
        DrumPadSpec(2, 3, "스네어", "스네어 드럼", 2, 0, 38, PadCategory.SNARE, 0xFFFF4D6DL),
        DrumPadSpec(3, 4, "클랩", "핸드 클랩", 3, 0, 39, PadCategory.SNARE, 0xFFFF6B8BL),

        // Second row (rowFromBottom = 1): Pads 5..8
        DrumPadSpec(4, 5, "닫힌햇", "클로즈드 하이햇", 0, 1, 40, PadCategory.CYMBAL, 0xFF00E5FFL),
        DrumPadSpec(5, 6, "열린햇", "오픈 하이햇", 1, 1, 41, PadCategory.CYMBAL, 0xFF38BDF8L),
        DrumPadSpec(6, 7, "로우탐", "로우 탐", 2, 1, 42, PadCategory.TOM_FX, 0xFFA78BFAL),
        DrumPadSpec(7, 8, "미드탐", "미드 탐", 3, 1, 43, PadCategory.TOM_FX, 0xFFC084FCL),

        // Third row (rowFromBottom = 2): Pads 9..12
        DrumPadSpec(8, 9, "하이탐", "하이 탐", 0, 2, 44, PadCategory.TOM_FX, 0xFFB794F4L),
        DrumPadSpec(9, 10, "크래시", "크래시 심벌", 1, 2, 45, PadCategory.CYMBAL, 0xFF2DD4BFL),
        DrumPadSpec(10, 11, "라이드", "라이드 벨", 2, 2, 46, PadCategory.CYMBAL, 0xFF34D399L),
        DrumPadSpec(11, 12, "카우벨", "카우벨", 3, 2, 47, PadCategory.TOM_FX, 0xFFFBBF24L),

        // Top row (rowFromBottom = 3): Pads 13..16
        DrumPadSpec(12, 13, "셰이커", "셰이커", 0, 3, 48, PadCategory.CYMBAL, 0xFF22D3EEL),
        DrumPadSpec(13, 14, "봉고저", "로우 봉고", 1, 3, 49, PadCategory.BASS, 0xFFFB923CL),
        DrumPadSpec(14, 15, "봉고고", "하이 봉고", 2, 3, 50, PadCategory.BASS, 0xFFFACC15L),
        DrumPadSpec(15, 16, "신스FX", "신스 이펙트", 3, 3, 51, PadCategory.TOM_FX, 0xFFA3FF47L)
    )

    /**
     * Pads ordered top-to-bottom, left-to-right for rendering in a 4x4 UI grid
     * while keeping bottom-left as Pad 1 (index 0).
     */
    val displayGridOrder: List<DrumPadSpec> = listOf(
        pads[12], pads[13], pads[14], pads[15],
        pads[8], pads[9], pads[10], pads[11],
        pads[4], pads[5], pads[6], pads[7],
        pads[0], pads[1], pads[2], pads[3]
    )

    fun defaultNoteMap(preset: MidiMapPreset = MidiMapPreset.MPC_STANDARD): Map<Int, Int> {
        return pads.associate { pad -> pad.index to (preset.startNote + pad.index) }
    }
}
