package com.example.rhythm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ScannedChartEntry(
    val chartUriString: String,
    val folderPath: String, // Lowercase relative folder path inside the scanned tree root
    val folderName: String,
    val fileName: String,
    val title: String,
    val bpm: Double,
    val formatLabel: String,     // "BMS", "BME", "DTX"
    val difficultyLabel: String, // "초급", "중급", "고급"
    val noteCount: Int,
    val bgmCount: Int = 0,
    val bgaCount: Int = 0
)

data class ScannedLibraryData(
    val folderUriString: String? = null,
    val folderName: String? = null,
    val charts: List<ScannedChartEntry> = emptyList()
)

interface ChartLibraryStorage {
    fun load(): ScannedLibraryData
    fun save(data: ScannedLibraryData)
    fun clear()
}

class SharedPreferencesChartLibraryStorage(
    context: Context
) : ChartLibraryStorage {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): ScannedLibraryData {
        val raw = prefs.getString(KEY_LIBRARY_JSON, null) ?: return ScannedLibraryData()
        return deserialize(raw)
    }

    override fun save(data: ScannedLibraryData) {
        prefs.edit().putString(KEY_LIBRARY_JSON, serialize(data)).apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY_LIBRARY_JSON).apply()
    }

    companion object {
        private const val PREFS_NAME = "finger_drum_chart_library"
        private const val KEY_LIBRARY_JSON = "library_json"

        fun serialize(data: ScannedLibraryData): String {
            val root = JSONObject()
            if (data.folderUriString != null) {
                root.put("folderUriString", data.folderUriString)
            }
            if (data.folderName != null) {
                root.put("folderName", data.folderName)
            }
            val array = JSONArray()
            data.charts.forEach { entry ->
                val obj = JSONObject()
                obj.put("chartUriString", entry.chartUriString)
                obj.put("folderPath", entry.folderPath)
                obj.put("folderName", entry.folderName)
                obj.put("fileName", entry.fileName)
                obj.put("title", entry.title)
                obj.put("bpm", entry.bpm)
                obj.put("formatLabel", entry.formatLabel)
                obj.put("difficultyLabel", entry.difficultyLabel)
                obj.put("noteCount", entry.noteCount)
                obj.put("bgmCount", entry.bgmCount)
                obj.put("bgaCount", entry.bgaCount)
                array.put(obj)
            }
            root.put("charts", array)
            return root.toString()
        }

        fun deserialize(json: String): ScannedLibraryData {
            return runCatching {
                val root = JSONObject(json)
                val folderUri = if (root.has("folderUriString") && !root.isNull("folderUriString")) {
                    root.getString("folderUriString")
                } else null
                val folderName = if (root.has("folderName") && !root.isNull("folderName")) {
                    root.getString("folderName")
                } else null
                val charts = mutableListOf<ScannedChartEntry>()
                val array = root.optJSONArray("charts")
                if (array != null) {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val chartUriString = obj.optString("chartUriString", "")
                        if (chartUriString.isBlank()) continue
                        charts.add(
                            ScannedChartEntry(
                                chartUriString = chartUriString,
                                folderPath = obj.optString("folderPath", ""),
                                folderName = obj.optString("folderName", ""),
                                fileName = obj.optString("fileName", ""),
                                title = obj.optString("title", "알 수 없는 곡"),
                                bpm = obj.optDouble("bpm", 120.0),
                                formatLabel = obj.optString("formatLabel", "BMS"),
                                difficultyLabel = obj.optString("difficultyLabel", "중급"),
                                noteCount = obj.optInt("noteCount", 0),
                                bgmCount = obj.optInt("bgmCount", 0),
                                bgaCount = obj.optInt("bgaCount", 0)
                            )
                        )
                    }
                }
                ScannedLibraryData(
                    folderUriString = folderUri,
                    folderName = folderName,
                    charts = charts
                )
            }.getOrElse { ScannedLibraryData() }
        }
    }
}
