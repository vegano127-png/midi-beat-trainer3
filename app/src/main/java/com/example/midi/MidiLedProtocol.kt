package com.example.midi

import com.example.rhythm.PadCategory

enum class PadLedColor(
    val label: String,
    val velocityValue: Int,
    val r: Int,
    val g: Int,
    val b: Int,
    val previewHex: Long
) {
    OFF("끄기", 0, 0, 0, 0, 0xFF191F2CL),

    // 16 distinct per-pad colors (P1..P16) synchronized 1:1 with on-screen pads
    PAD_RED("빨강 (P1)", 5, 127, 23, 33, 0xFFFF2E43L),
    PAD_ORANGE("주황 (P2)", 9, 127, 61, 13, 0xFFFF7A1AL),
    PAD_YELLOW("노랑 (P3)", 13, 127, 112, 12, 0xFFFFE119L),
    PAD_LIME("연두 (P4)", 17, 79, 127, 23, 0xFF9EFF2EL),
    PAD_GREEN("초록 (P5)", 21, 0, 107, 45, 0xFF00D65BL),
    PAD_TEAL("청록 (P6)", 33, 0, 114, 106, 0xFF00E5D4L),
    PAD_SKY("하늘 (P7)", 37, 23, 98, 127, 0xFF2EC4FFL),
    PAD_BLUE("파랑 (P8)", 45, 20, 49, 127, 0xFF2962FFL),
    PAD_INDIGO("남색 (P9)", 47, 45, 53, 127, 0xFF5B6BFFL),
    PAD_PURPLE("보라 (P10)", 49, 84, 42, 123, 0xFFA855F7L),
    PAD_MAGENTA("자주 (P11)", 53, 108, 35, 119, 0xFFD946EFL),
    PAD_PINK("분홍 (P12)", 57, 127, 38, 83, 0xFFFF4DA6L),
    PAD_BROWN("갈색 (P13)", 11, 90, 52, 22, 0xFFB4692CL),
    PAD_GRAY("회색 (P14)", 2, 74, 81, 92, 0xFF94A3B8L),
    PAD_WHITE("흰색 (P15)", 3, 124, 125, 127, 0xFFF8FAFFL),
    PAD_GOLD("금색 (P16)", 12, 127, 96, 3, 0xFFFFC107L),

    // Legacy aliases preserved for compatibility
    AMBER("호박", 9, 127, 45, 0, 0xFFFF6B2CL),
    CYAN("시안", 37, 0, 115, 127, 0xFF00E5FFL),
    LIME("라임", 21, 55, 127, 10, 0xFFA3FF47L),
    CORAL("코랄", 5, 127, 20, 35, 0xFFFF3B5CL),
    VIOLET("바이올렛", 49, 85, 45, 127, 0xFFA78BFAL),
    WHITE("플래시", 3, 127, 127, 127, 0xFFFFFFFFL);

    companion object {
        val palette16: List<PadLedColor> = listOf(
            PAD_RED,
            PAD_ORANGE,
            PAD_YELLOW,
            PAD_LIME,
            PAD_GREEN,
            PAD_TEAL,
            PAD_SKY,
            PAD_BLUE,
            PAD_INDIGO,
            PAD_PURPLE,
            PAD_MAGENTA,
            PAD_PINK,
            PAD_BROWN,
            PAD_GRAY,
            PAD_WHITE,
            PAD_GOLD
        )

        fun forPad(padIndex: Int): PadLedColor {
            return palette16[((padIndex % 16) + 16) % 16]
        }

        fun forCategory(category: PadCategory): PadLedColor {
            return when (category) {
                PadCategory.BASS -> PAD_RED
                PadCategory.SNARE -> PAD_YELLOW
                PadCategory.CYMBAL -> PAD_TEAL
                PadCategory.TOM_FX -> PAD_PURPLE
            }
        }
    }
}

enum class MidiLedMode(val label: String, val shortHint: String) {
    NOTE_VELOCITY("Note On 색상", "9n 노트 벨로시티 (표준 RGB 패드)"),
    CC_VALUE("컨트롤 체인지", "Bn 노트 색상값"),
    SYSEX_RGB("SysEx RGB", "F0 00 20 29 ... R G B F7")
}

object MidiLedMessageEncoder {

    fun encodePadColor(
        mode: MidiLedMode,
        channel: Int,
        midiNote: Int,
        color: PadLedColor
    ): ByteArray {
        return encodeRgb(
            mode = mode,
            channel = channel,
            midiNote = midiNote,
            velocity = color.velocityValue,
            r = color.r,
            g = color.g,
            b = color.b
        )
    }

    fun encodeRgb(
        mode: MidiLedMode,
        channel: Int,
        midiNote: Int,
        velocity: Int,
        r: Int,
        g: Int,
        b: Int
    ): ByteArray {
        val ch = channel.coerceIn(0, 15)
        val note = midiNote.coerceIn(0, 127)
        val vel = velocity.coerceIn(0, 127)

        return when (mode) {
            MidiLedMode.NOTE_VELOCITY -> {
                byteArrayOf(
                    (0x90 or ch).toByte(),
                    note.toByte(),
                    vel.toByte()
                )
            }
            MidiLedMode.CC_VALUE -> {
                byteArrayOf(
                    (0xB0 or ch).toByte(),
                    note.toByte(),
                    vel.toByte()
                )
            }
            MidiLedMode.SYSEX_RGB -> {
                byteArrayOf(
                    0xF0.toByte(),
                    0x00, 0x20, 0x29, 0x02, 0x0D, 0x03, 0x03,
                    note.toByte(),
                    (r and 0x7F).toByte(),
                    (g and 0x7F).toByte(),
                    (b and 0x7F).toByte(),
                    0xF7.toByte()
                )
            }
        }
    }
}
