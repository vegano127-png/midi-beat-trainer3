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
    AMBER("호박", 9, 127, 45, 0, 0xFFFF6B2CL),
    CYAN("시안", 37, 0, 115, 127, 0xFF00E5FFL),
    LIME("라임", 21, 55, 127, 10, 0xFFA3FF47L),
    CORAL("코랄", 5, 127, 20, 35, 0xFFFF3B5CL),
    VIOLET("바이올렛", 49, 85, 45, 127, 0xFFA78BFAL),
    WHITE("화이트", 3, 127, 127, 127, 0xFFF3F6FCL);

    companion object {
        fun forCategory(category: PadCategory): PadLedColor {
            return when (category) {
                PadCategory.BASS -> AMBER
                PadCategory.SNARE -> CORAL
                PadCategory.CYMBAL -> CYAN
                PadCategory.TOM_FX -> VIOLET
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
        val ch = channel.coerceIn(0, 15)
        val note = midiNote.coerceIn(0, 127)
        val vel = color.velocityValue.coerceIn(0, 127)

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
                    (color.r and 0x7F).toByte(),
                    (color.g and 0x7F).toByte(),
                    (color.b and 0x7F).toByte(),
                    0xF7.toByte()
                )
            }
        }
    }
}
