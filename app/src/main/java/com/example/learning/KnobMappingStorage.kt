package com.example.learning

import android.content.Context

interface KnobMappingStorage {
    fun load(): List<KnobMappingSlot>?
    fun save(slots: List<KnobMappingSlot>)
    fun clear()
}

class SharedPreferencesKnobMappingStorage(
    context: Context
) : KnobMappingStorage {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): List<KnobMappingSlot>? {
        val raw = prefs.getString(KEY_KNOBS_JSON, null) ?: return null
        return deserialize(raw)
    }

    override fun save(slots: List<KnobMappingSlot>) {
        prefs.edit().putString(KEY_KNOBS_JSON, serialize(slots)).apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY_KNOBS_JSON).apply()
    }

    companion object {
        private const val PREFS_NAME = "finger_drum_knob_mappings"
        private const val KEY_KNOBS_JSON = "knobs_json"

        private val OBJECT_REGEX = Regex("\\{([^}]*)\\}")
        private val KNOB_INDEX_REGEX = Regex("\"knobIndex\"\\s*:\\s*(-?\\d+)")
        private val CC_NUMBER_REGEX = Regex("\"ccNumber\"\\s*:\\s*(-?\\d+)")
        private val FUNCTION_REGEX = Regex("\"function\"\\s*:\\s*\"([A-Z0-9_]+)\"")
        private val LAST_VALUE_REGEX = Regex("\"lastValue\"\\s*:\\s*(-?\\d+)")

        fun serialize(slots: List<KnobMappingSlot>): String {
            return slots.joinToString(prefix = "[", postfix = "]", separator = ",") { slot ->
                "{\"knobIndex\":${slot.knobIndex},\"ccNumber\":${slot.ccNumber},\"function\":\"${slot.function.name}\",\"lastValue\":${slot.lastValue}}"
            }
        }

        fun deserialize(json: String): List<KnobMappingSlot>? {
            return runCatching {
                val byIndex = mutableMapOf<Int, KnobMappingSlot>()
                for (match in OBJECT_REGEX.findAll(json)) {
                    val body = match.groupValues[1]
                    val idx = KNOB_INDEX_REGEX.find(body)?.groupValues?.get(1)?.toIntOrNull() ?: -1
                    if (idx !in 0..7) continue
                    val cc = (CC_NUMBER_REGEX.find(body)?.groupValues?.get(1)?.toIntOrNull() ?: 7).coerceIn(0, 127)
                    val fnName = FUNCTION_REGEX.find(body)?.groupValues?.get(1) ?: KnobFunction.NONE.name
                    val fn = KnobFunction.entries.firstOrNull { it.name == fnName } ?: KnobFunction.NONE
                    val lastVal = (LAST_VALUE_REGEX.find(body)?.groupValues?.get(1)?.toIntOrNull() ?: 64).coerceIn(0, 127)
                    byIndex[idx] = KnobMappingSlot(
                        knobIndex = idx,
                        ccNumber = cc,
                        function = fn,
                        lastValue = lastVal
                    )
                }
                if (byIndex.isEmpty()) return@runCatching null
                defaultKnobMappings().map { def -> byIndex[def.knobIndex] ?: def }
            }.getOrNull()
        }
    }
}
