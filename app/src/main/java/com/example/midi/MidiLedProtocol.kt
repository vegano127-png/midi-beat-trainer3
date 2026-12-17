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

    // 16 distinct per-pad colors synchronized 1:1 with on-screen pads
    // Top row (index 12..15):        Yellow family (4, 4, 4, 4)
    // 2nd row from top (index 8..11): Green family (3, 3, 3, 3)
    // 3rd row from top (index 4..7):  Blue family (2, 2, 2, 2)
    // Bottom row (index 0..3):        Red family (1, 1, 1, 1)
    PAD_RED("진한 빨강", 6, 100, 0, 15, 0xFFC8001EL),
    PAD_COBALT("진한 파랑", 45, 11, 41, 115, 0xFF1652E6L),
    PAD_DEEP_GREEN("진한 초록", 21, 11, 77, 35, 0xFF169B46L),
    PAD_DEEP_YELLOW("진한 노랑", 13, 112, 84, 0, 0xFFE0A800L),

    PAD_BRIGHT_RED("밝은 빨강", 5, 127, 18, 28, 0xFFFF2438L),
    PAD_SKY_BLUE("하늘색", 37, 28, 94, 124, 0xFF38BDF8L),
    PAD_BRIGHT_GREEN("밝은 초록", 20, 23, 115, 53, 0xFF2EE66BL),
    PAD_BRIGHT_YELLOW("밝은 노랑", 12, 127, 117, 16, 0xFFFFEA20L),

    PAD_ORANGE_RED("주황빛 빨강", 60, 127, 47, 19, 0xFFFF5E26L),
    PAD_TEAL_BLUE("청록빛 파랑", 33, 0, 90, 108, 0xFF00B4D8L),
    PAD_LIME_GREEN("연두빛 초록", 17, 70, 112, 17, 0xFF8CE022L),
    PAD_ORANGE_YELLOW("주황빛 노랑", 9, 127, 76, 13, 0xFFFF981AL),

    PAD_PINK_RED("분홍빛 빨강", 57, 127, 28, 60, 0xFFFF3878L),
    PAD_INDIGO_BLUE("남색", 49, 39, 35, 114, 0xFF4F46E5L),
    PAD_MINT_GREEN("청록빛 초록", 29, 7, 101, 80, 0xFF0ECBA0L),
    PAD_CREAM_YELLOW("크림 노랑", 14, 127, 121, 64, 0xFFFFF380L),

    // Legacy aliases preserved for compatibility
    PAD_GOLD("금색", 12, 127, 96, 3, 0xFFFFC107L),
    AMBER("호박", 9, 127, 45, 0, 0xFFFF6B2CL),
    CYAN("시안", 37, 0, 115, 127, 0xFF00E5FFL),
    LIME("라임", 21, 55, 127, 10, 0xFFA3FF47L),
    CORAL("코랄", 5, 127, 20, 35, 0xFFFF3B5CL),
    VIOLET("바이올렛", 49, 85, 45, 127, 0xFFA78BFAL),
    WHITE("플래시", 3, 127, 127, 127, 0xFFFFFFFFL);

    companion object {
        val palette16: List<PadLedColor> = listOf(
            // Bottom row (index 0..3): Red family (1, 1, 1, 1)
            PAD_RED,
            PAD_BRIGHT_RED,
            PAD_ORANGE_RED,
            PAD_PINK_RED,
            // 2nd row from bottom (index 4..7): Blue family (2, 2, 2, 2)
            PAD_COBALT,
            PAD_SKY_BLUE,
            PAD_TEAL_BLUE,
            PAD_INDIGO_BLUE,
            // 3rd row from bottom (index 8..11): Green family (3, 3, 3, 3)
            PAD_DEEP_GREEN,
            PAD_BRIGHT_GREEN,
            PAD_LIME_GREEN,
            PAD_MINT_GREEN,
            // Top row (index 12..15): Yellow family (4, 4, 4, 4)
            PAD_DEEP_YELLOW,
            PAD_BRIGHT_YELLOW,
            PAD_ORANGE_YELLOW,
            PAD_CREAM_YELLOW
        )

        fun forPad(padIndex: Int): PadLedColor {
            return palette16[((padIndex % 16) + 16) % 16]
        }

        fun forCategory(category: PadCategory): PadLedColor {
            return when (category) {
                PadCategory.BASS -> PAD_RED
                PadCategory.SNARE -> PAD_COBALT
                PadCategory.CYMBAL -> PAD_DEEP_GREEN
                PadCategory.TOM_FX -> PAD_DEEP_YELLOW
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
