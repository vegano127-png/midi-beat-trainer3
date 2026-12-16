package com.example.rhythm

enum class BgaMediaType {
    IMAGE,
    VIDEO
}

data class BgaTimelineEvent(
    val timeMs: Long,
    val layer: Int, // 0 = base(04), 1 = layer(07), 2..7 = DTX layers 55..60, -1 = video(54)
    val mediaPath: String,
    val type: BgaMediaType
)

data class ChartNoteEntry(
    val timeMs: Long,
    val lane: Int,
    val sound: String
)

data class CustomChart(
    val name: String,
    val notes: List<ChartNoteEntry>,
    val durationMs: Long,
    val bpm: Double? = null,
    val formatLabel: String = "JSON",
    val difficultyLabel: String? = null,
    val bgmNotes: List<ChartNoteEntry> = emptyList(),
    val bgaEvents: List<BgaTimelineEvent> = emptyList(),
    val bgaVideoFile: String? = null,
    val staticBgaImage: String? = null
) {
    val referencedSounds: Set<String>
        get() = (notes.asSequence() + bgmNotes.asSequence())
            .mapNotNull { it.sound.trim().takeIf(String::isNotEmpty) }
            .toSet()

    val referencedBgaFiles: Set<String>
        get() = buildSet {
            bgaVideoFile?.trim()?.takeIf(String::isNotEmpty)?.let(::add)
            staticBgaImage?.trim()?.takeIf(String::isNotEmpty)?.let(::add)
            bgaEvents.forEach { ev ->
                ev.mediaPath.trim().takeIf(String::isNotEmpty)?.let(::add)
            }
        }
}

/**
 * Pure-Kotlin JSON parser for custom finger-drumming chart arrays:
 * [{"time_ms": 1000, "lane": 0, "sound": "kick.wav"}, ...]
 *
 * Works identically on Android runtime and pure JVM unit tests without org.json stubs.
 */
object ChartJsonParser {

    fun parse(jsonText: String, chartName: String = "사용자 채보"): Result<CustomChart> {
        return runCatching {
            val trimmed = jsonText.removePrefix("\uFEFF").trim()
            val reader = JsonTokenReader(trimmed)
            val root = reader.readValue()
            require(root is List<*>) { "chart.json은 노트 객체들의 JSON 배열이어야 합니다." }

            val entries = root.mapIndexed { index, item ->
                val obj = item as? Map<*, *>
                    ?: throw IllegalArgumentException("${index}번 항목이 JSON 객체가 아닙니다.")

                val timeVal = obj["time_ms"] as? Number
                    ?: throw IllegalArgumentException("${index}번 항목에 숫자형 'time_ms'가 없습니다.")
                val laneVal = obj["lane"] as? Number
                    ?: throw IllegalArgumentException("${index}번 항목에 숫자형 'lane'이 없습니다.")
                val soundVal = (obj["sound"] as? String)?.trim().orEmpty()

                val timeMs = timeVal.toDouble().toLong().coerceAtLeast(0L)
                val lane = laneVal.toInt()

                ChartNoteEntry(
                    timeMs = timeMs,
                    lane = lane,
                    sound = soundVal
                )
            }.sortedBy { it.timeMs }

            require(entries.isNotEmpty()) { "chart.json에 노트가 없습니다." }
            val durationMs = entries.maxOf { it.timeMs }

            CustomChart(
                name = chartName,
                notes = entries,
                durationMs = durationMs
            )
        }
    }

    private class JsonTokenReader(private val input: String) {
        private var pos = 0

        fun readValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end of JSON.")
            return when (val ch = input[pos]) {
                '[' -> readArray()
                '{' -> readObject()
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                '-', in '0'..'9' -> readNumber()
                else -> throw IllegalArgumentException("Unexpected character '$ch' at position $pos.")
            }
        }

        private fun readArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek(']')) {
                pos++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek(']') -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at position $pos.")
                }
            }
        }

        private fun readObject(): Map<String, Any?> {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek('}')) {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                val value = readValue()
                map[key] = value
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek('}') -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at position $pos.")
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) throw IllegalArgumentException("Unterminated escape at $pos.")
                        val esc = input[pos++]
                        when (esc) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) throw IllegalArgumentException("Invalid unicode escape at $pos.")
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc' at $pos.")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string literal.")
        }

        private fun readNumber(): Number {
            val start = pos
            if (peek('-')) pos++
            while (pos < input.length && input[pos].isDigit()) pos++
            var isDecimal = false
            if (pos < input.length && input[pos] == '.') {
                isDecimal = true
                pos++
                while (pos < input.length && input[pos].isDigit()) pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isDecimal = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos].isDigit()) pos++
            }
            val token = input.substring(start, pos)
            return if (isDecimal) token.toDouble() else token.toLong()
        }

        private fun <T> readLiteral(literal: String, value: T): T {
            if (!input.startsWith(literal, pos)) {
                throw IllegalArgumentException("Expected '$literal' at position $pos.")
            }
            pos += literal.length
            return value
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }

        private fun peek(expected: Char): Boolean = pos < input.length && input[pos] == expected

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at position $pos.")
            }
            pos++
        }
    }
}
