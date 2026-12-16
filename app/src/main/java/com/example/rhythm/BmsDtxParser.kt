package com.example.rhythm

import kotlin.math.roundToLong

enum class ChartFileFormat(val label: String) {
    BMS("BMS"),
    BME("BME"),
    DTX("DTX"),
    JSON("JSON")
}

data class ParsedChartResult(
    val format: ChartFileFormat,
    val title: String,
    val bpm: Double,
    val notes: List<ChartNoteEntry>,
    val durationMs: Long,
    val difficultyLabel: String = "중급",
    val bgmNotes: List<ChartNoteEntry> = emptyList(),
    val bgaEvents: List<BgaTimelineEvent> = emptyList(),
    val bgaVideoFile: String? = null,
    val staticBgaImage: String? = null
) {
    val firstTenNotes: List<ChartNoteEntry>
        get() = notes.take(10)

    fun toCustomChart(): CustomChart {
        return CustomChart(
            name = title,
            notes = notes,
            durationMs = durationMs,
            bpm = bpm,
            formatLabel = format.label,
            difficultyLabel = difficultyLabel,
            bgmNotes = bgmNotes,
            bgaEvents = bgaEvents,
            bgaVideoFile = bgaVideoFile,
            staticBgaImage = staticBgaImage
        )
    }
}

/**
 * Dispatcher + parsers for .bms, .bme, and .dtx rhythm chart formats.
 * Converts measure/grid events, #MMM02 measure scales, #MMM03/#MMM08 BPM changes,
 * channel 01 BGM notes, and channels 04/07/54/55..60 BGA image/video layers
 * into millisecond-accurate timeline items mapped to the 16-pad finger drum lanes.
 */
object BmsDtxParser {

    fun detectFormat(fileName: String): ChartFileFormat? {
        val ext = fileName.trim().substringAfterLast('.', "").lowercase()
        return when (ext) {
            "bms" -> ChartFileFormat.BMS
            "bme" -> ChartFileFormat.BME
            "dtx" -> ChartFileFormat.DTX
            "json" -> ChartFileFormat.JSON
            else -> null
        }
    }

    fun parseByExtension(content: String, fileName: String): Result<ParsedChartResult> {
        val format = detectFormat(fileName)
            ?: return Result.failure(
                IllegalArgumentException(
                    "지원하지 않는 파일('$fileName')입니다. .bms, .bme, .dtx 또는 .json 파일을 선택하세요."
                )
            )

        val fallbackTitle = fileName.substringBeforeLast('.').ifBlank { "가져온 채보" }
        return when (format) {
            ChartFileFormat.BMS -> BmsParser.parse(content, ChartFileFormat.BMS, fallbackTitle)
            ChartFileFormat.BME -> BmsParser.parse(content, ChartFileFormat.BME, fallbackTitle)
            ChartFileFormat.DTX -> DtxParser.parse(content, fallbackTitle)
            ChartFileFormat.JSON -> ChartJsonParser.parse(content, fallbackTitle).map { chart ->
                ParsedChartResult(
                    format = ChartFileFormat.JSON,
                    title = chart.name,
                    bpm = chart.bpm ?: 120.0,
                    notes = chart.notes,
                    durationMs = chart.durationMs,
                    difficultyLabel = resolveDifficultyLabel(
                        title = chart.name,
                        noteCount = chart.notes.size,
                        durationMs = chart.durationMs
                    ),
                    bgmNotes = chart.bgmNotes,
                    bgaEvents = chart.bgaEvents,
                    bgaVideoFile = chart.bgaVideoFile,
                    staticBgaImage = chart.staticBgaImage
                )
            }
        }
    }

    internal fun resolveDifficultyLabel(
        bmsDifficulty: Int? = null,
        playLevel: Int? = null,
        dtxLevel: Int? = null,
        title: String = "",
        noteCount: Int = 0,
        durationMs: Long = 0L
    ): String {
        if (bmsDifficulty != null) {
            return when (bmsDifficulty) {
                1, 2 -> "초급"
                3 -> "중급"
                else -> "고급"
            }
        }
        if (dtxLevel != null && dtxLevel > 0) {
            return if (dtxLevel >= 100) {
                when {
                    dtxLevel <= 350 -> "초급"
                    dtxLevel <= 650 -> "중급"
                    else -> "고급"
                }
            } else {
                when {
                    dtxLevel <= 35 -> "초급"
                    dtxLevel <= 65 -> "중급"
                    else -> "고급"
                }
            }
        }
        if (playLevel != null && playLevel > 0) {
            return when {
                playLevel <= 4 -> "초급"
                playLevel <= 8 -> "중급"
                else -> "고급"
            }
        }

        val upperTitle = title.uppercase()
        when {
            upperTitle.contains("[BEGINNER]") ||
                upperTitle.contains("[EASY]") ||
                upperTitle.contains("[BASIC]") ||
                upperTitle.contains("(EASY)") ||
                upperTitle.contains("(BEGINNER)") -> return "초급"
            upperTitle.contains("[ANOTHER]") ||
                upperTitle.contains("[INSANE]") ||
                upperTitle.contains("[EXPERT]") ||
                upperTitle.contains("[EXTREME]") ||
                upperTitle.contains("[MASTER]") ||
                upperTitle.contains("(HARD)") -> return "고급"
            upperTitle.contains("[NORMAL]") ||
                upperTitle.contains("[HYPER]") ||
                upperTitle.contains("[STANDARD]") ||
                upperTitle.contains("(NORMAL)") -> return "중급"
        }

        val seconds = (durationMs / 1000.0).coerceAtLeast(1.0)
        val nps = noteCount / seconds
        return when {
            nps < 2.2 -> "초급"
            nps < 4.5 -> "중급"
            else -> "고급"
        }
    }

    internal fun isVideoExtension(path: String): Boolean {
        val lower = path.trim().lowercase()
        return lower.endsWith(".mp4") ||
            lower.endsWith(".webm") ||
            lower.endsWith(".avi") ||
            lower.endsWith(".mkv") ||
            lower.endsWith(".mov") ||
            lower.endsWith(".mpg") ||
            lower.endsWith(".mpeg") ||
            lower.endsWith(".m4v") ||
            lower.endsWith(".3gp")
    }

    internal fun cleanMediaPath(raw: String): String {
        return raw.trim()
            .removeSurrounding("\"")
            .removeSurrounding("'")
            .trim()
            .replace('\\', '/')
    }
}

object BmsParser {

    fun parse(
        content: String,
        format: ChartFileFormat = ChartFileFormat.BMS,
        fallbackTitle: String = "BMS 채보"
    ): Result<ParsedChartResult> = runCatching {
        val lines = content.removePrefix("\uFEFF").lineSequence()
        var title = ""
        var baseBpm = 120.0
        var bmsDifficulty: Int? = null
        var playLevel: Int? = null
        var videoFile: String? = null
        var staticBgaImage: String? = null
        val wavMap = hashMapOf<String, String>()
        val bmpMap = hashMapOf<String, String>()
        val aviMap = hashMapOf<String, String>()
        val videoMap = hashMapOf<String, String>()
        val bpmMap = hashMapOf<String, Double>()
        val measureScale = hashMapOf<Int, Double>()
        val rawEvents = mutableListOf<GridEvent>()

        // Simple #RANDOM/#IF/#ENDIF control flow: take branch 1 so conditional charts retain notes
        val randomStack = ArrayDeque<Boolean>()

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || !line.startsWith("#")) continue

            val upper = line.uppercase()
            when {
                upper.startsWith("#RANDOM ") || upper.startsWith("#SETRANDOM ") -> {
                    randomStack.addLast(true)
                    continue
                }
                upper.startsWith("#IF ") -> {
                    val branch = line.substring(4).trim().toIntOrNull()
                    if (randomStack.isNotEmpty()) {
                        randomStack[randomStack.lastIndex] = (branch == 1)
                    } else {
                        randomStack.addLast(branch == 1)
                    }
                    continue
                }
                upper == "#ELSE" -> {
                    if (randomStack.isNotEmpty()) {
                        randomStack[randomStack.lastIndex] = !randomStack.last()
                    }
                    continue
                }
                upper == "#ENDIF" || upper == "#ENDRANDOM" -> {
                    if (randomStack.isNotEmpty()) randomStack.removeLast()
                    continue
                }
            }

            if (randomStack.any { !it }) continue

            // Channel data line: #MMMCC:DDDDDD...
            val dataMatch = CHANNEL_LINE_REGEX.matchEntire(line)
            if (dataMatch != null) {
                val measure = dataMatch.groupValues[1].toInt()
                val channel = dataMatch.groupValues[2].uppercase()
                val body = dataMatch.groupValues[3].trim()

                if (channel == "02") {
                    val scale = body.toDoubleOrNull()
                    if (scale != null && scale > 0.0) {
                        measureScale[measure] = scale
                    }
                } else {
                    rawEvents.add(GridEvent(measure = measure, channel = channel, data = body))
                }
                continue
            }

            // Header lines
            when {
                upper.startsWith("#TITLE") -> {
                    extractHeaderValue(line, "#TITLE")?.let {
                        if (it.isNotEmpty()) title = it
                    }
                }
                upper.startsWith("#BPM:") || upper.startsWith("#BPM ") -> {
                    extractHeaderValue(line, "#BPM")?.toDoubleOrNull()?.let {
                        if (it > 0.0) baseBpm = it
                    }
                }
                upper.startsWith("#BPM") && line.length > 6 -> {
                    val key = line.substring(4, 6).uppercase()
                    val value = line.substring(6).trimStart(':', ' ', '\t').trim()
                    value.toDoubleOrNull()?.let { if (it > 0.0) bpmMap[key] = it }
                }
                upper.startsWith("#WAV") && line.length > 6 -> {
                    val key = line.substring(4, 6).uppercase()
                    val value = BmsDtxParser.cleanMediaPath(line.substring(6).trimStart(':', ' ', '\t'))
                    if (value.isNotEmpty()) wavMap[key] = value
                }
                upper.startsWith("#BMP") && line.length > 6 -> {
                    val key = line.substring(4, 6).uppercase()
                    val value = BmsDtxParser.cleanMediaPath(line.substring(6).trimStart(':', ' ', '\t'))
                    if (value.isNotEmpty()) bmpMap[key] = value
                }
                upper.startsWith("#AVI") && line.length > 6 -> {
                    val key = line.substring(4, 6).uppercase()
                    val value = BmsDtxParser.cleanMediaPath(line.substring(6).trimStart(':', ' ', '\t'))
                    if (value.isNotEmpty()) aviMap[key] = value
                }
                upper.startsWith("#VIDEOFILE") -> {
                    extractHeaderValue(line, "#VIDEOFILE")?.let {
                        val cleaned = BmsDtxParser.cleanMediaPath(it)
                        if (cleaned.isNotEmpty()) videoFile = cleaned
                    }
                }
                upper.startsWith("#MOVIE") -> {
                    extractHeaderValue(line, "#MOVIE")?.let {
                        val cleaned = BmsDtxParser.cleanMediaPath(it)
                        if (cleaned.isNotEmpty()) videoFile = cleaned
                    }
                }
                upper.startsWith("#VIDEO") && line.length > 8 -> {
                    val key = line.substring(6, 8).uppercase()
                    val value = BmsDtxParser.cleanMediaPath(line.substring(8).trimStart(':', ' ', '\t'))
                    if (value.isNotEmpty()) videoMap[key] = value
                }
                upper.startsWith("#STAGEFILE") -> {
                    extractHeaderValue(line, "#STAGEFILE")?.let {
                        val cleaned = BmsDtxParser.cleanMediaPath(it)
                        if (cleaned.isNotEmpty()) staticBgaImage = cleaned
                    }
                }
                upper.startsWith("#BACKBMP") -> {
                    extractHeaderValue(line, "#BACKBMP")?.let {
                        val cleaned = BmsDtxParser.cleanMediaPath(it)
                        if (cleaned.isNotEmpty() && staticBgaImage == null) staticBgaImage = cleaned
                    }
                }
                upper.startsWith("#DIFFICULTY") -> {
                    extractHeaderValue(line, "#DIFFICULTY")?.toIntOrNull()?.let {
                        bmsDifficulty = it
                    }
                }
                upper.startsWith("#PLAYLEVEL") -> {
                    extractHeaderValue(line, "#PLAYLEVEL")?.toIntOrNull()?.let {
                        playLevel = it
                    }
                }
            }
        }

        val resolvedTitle = title.ifBlank { fallbackTitle }
        val timeline = ChartTimelineBuilder.buildNotes(
            initialBpm = baseBpm,
            measureScale = measureScale,
            rawEvents = rawEvents,
            bpmMap = bpmMap,
            wavMap = wavMap,
            bmpMap = bmpMap,
            aviMap = aviMap,
            videoMap = videoMap,
            fallbackVideoFile = videoFile,
            channelMapper = ::mapBmsChannelToPad
        )

        require(timeline.notes.isNotEmpty() || timeline.bgmNotes.isNotEmpty()) {
            "${format.label} 파일에서 연주 가능한 노트를 찾을 수 없습니다."
        }

        val resolvedStaticBga = staticBgaImage
            ?: timeline.bgaEvents.firstOrNull { it.type == BgaMediaType.IMAGE }?.mediaPath
            ?: bmpMap.entries.firstOrNull { it.key != "00" && !BmsDtxParser.isVideoExtension(it.value) }?.value

        val resolvedVideoFile = videoFile
            ?: aviMap.values.firstOrNull()
            ?: videoMap.values.firstOrNull()
            ?: bmpMap.values.firstOrNull { BmsDtxParser.isVideoExtension(it) }

        val difficultyLabel = BmsDtxParser.resolveDifficultyLabel(
            bmsDifficulty = bmsDifficulty,
            playLevel = playLevel,
            title = resolvedTitle,
            noteCount = timeline.notes.size,
            durationMs = timeline.durationMs
        )

        ParsedChartResult(
            format = format,
            title = resolvedTitle,
            bpm = baseBpm,
            notes = timeline.notes,
            durationMs = timeline.durationMs,
            difficultyLabel = difficultyLabel,
            bgmNotes = timeline.bgmNotes,
            bgaEvents = timeline.bgaEvents,
            bgaVideoFile = resolvedVideoFile,
            staticBgaImage = resolvedStaticBga
        )
    }

    private fun mapBmsChannelToPad(channel: String): Int? {
        val normalized = when {
            channel.length == 2 && channel[0] == '5' -> "1${channel[1]}" // P1 LN
            channel.length == 2 && channel[0] == '6' -> "2${channel[1]}" // P2 LN
            else -> channel
        }
        return when (normalized) {
            "16" -> 0 // Scratch / Turntable -> KICK / Primary
            "11" -> 1 // Key 1
            "12" -> 2 // Key 2
            "13" -> 3 // Key 3
            "14" -> 4 // Key 4
            "15" -> 5 // Key 5
            "18" -> 6 // Key 6 (BME)
            "19" -> 7 // Key 7 (BME)
            "26" -> 8 // P2 Scratch
            "21" -> 9
            "22" -> 10
            "23" -> 11
            "24" -> 12
            "25" -> 13
            "28" -> 14
            "29" -> 15
            else -> null
        }
    }

    private fun extractHeaderValue(line: String, prefix: String): String? {
        val rest = line.substring(prefix.length)
        if (rest.isEmpty() || (!rest[0].isWhitespace() && rest[0] != ':')) return null
        return rest.trimStart(':', ' ', '\t').trim()
    }

    private val CHANNEL_LINE_REGEX = Regex("^#(\\d{3})([0-9A-Za-z]{2}):(.*)$")
}

object DtxParser {

    fun parse(
        content: String,
        fallbackTitle: String = "DTX 채보"
    ): Result<ParsedChartResult> = runCatching {
        val lines = content.removePrefix("\uFEFF").lineSequence()
        var title = ""
        var baseBpm = 120.0
        var dtxLevel: Int? = null
        var videoFile: String? = null
        var staticBgaImage: String? = null
        val wavMap = hashMapOf<String, String>()
        val bmpMap = hashMapOf<String, String>()
        val aviMap = hashMapOf<String, String>()
        val videoMap = hashMapOf<String, String>()
        val bpmMap = hashMapOf<String, Double>()
        val measureScale = hashMapOf<Int, Double>()
        val rawEvents = mutableListOf<GridEvent>()

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith(";") || !trimmed.startsWith("#")) continue

            // Strip inline DTX comments ('; ...') safely outside #TITLE
            val upper = trimmed.uppercase()
            if (upper.startsWith("#TITLE")) {
                val parsedTitle = extractDtxHeaderValue(trimmed, "#TITLE", stripComments = false)
                if (!parsedTitle.isNullOrEmpty()) title = parsedTitle
                continue
            }

            val cleanLine = stripDtxComment(trimmed)
            val dataMatch = CHANNEL_LINE_REGEX.matchEntire(cleanLine)
            if (dataMatch != null) {
                val measure = dataMatch.groupValues[1].toInt()
                val channel = dataMatch.groupValues[2].uppercase()
                val body = dataMatch.groupValues[3].trim()

                if (channel == "02") {
                    val scale = body.toDoubleOrNull()
                    if (scale != null && scale > 0.0) {
                        measureScale[measure] = scale
                    }
                } else {
                    rawEvents.add(GridEvent(measure = measure, channel = channel, data = body))
                }
                continue
            }

            val cleanUpper = cleanLine.uppercase()
            when {
                cleanUpper.startsWith("#BPM:") || cleanUpper.startsWith("#BPM ") -> {
                    extractDtxHeaderValue(cleanLine, "#BPM", stripComments = true)
                        ?.toDoubleOrNull()
                        ?.let { if (it > 0.0) baseBpm = it }
                }
                cleanUpper.startsWith("#BPM") && cleanLine.length > 6 -> {
                    val key = cleanLine.substring(4, 6).uppercase()
                    val value = cleanLine.substring(6).trimStart(':', ' ', '\t').trim()
                    value.toDoubleOrNull()?.let { if (it > 0.0) bpmMap[key] = it }
                }
                cleanUpper.startsWith("#WAV") && cleanLine.length > 6 -> {
                    val key = cleanLine.substring(4, 6).uppercase()
                    val value = BmsDtxParser.cleanMediaPath(cleanLine.substring(6).trimStart(':', ' ', '\t'))
                    if (value.isNotEmpty()) wavMap[key] = value
                }
                cleanUpper.startsWith("#BMP") && cleanLine.length > 6 -> {
                    val key = cleanLine.substring(4, 6).uppercase()
                    val value = BmsDtxParser.cleanMediaPath(cleanLine.substring(6).trimStart(':', ' ', '\t'))
                    if (value.isNotEmpty()) bmpMap[key] = value
                }
                cleanUpper.startsWith("#AVI") && cleanLine.length > 6 -> {
                    val key = cleanLine.substring(4, 6).uppercase()
                    val value = BmsDtxParser.cleanMediaPath(cleanLine.substring(6).trimStart(':', ' ', '\t'))
                    if (value.isNotEmpty()) aviMap[key] = value
                }
                cleanUpper.startsWith("#VIDEOFILE") -> {
                    extractDtxHeaderValue(cleanLine, "#VIDEOFILE", stripComments = true)?.let {
                        val cleaned = BmsDtxParser.cleanMediaPath(it)
                        if (cleaned.isNotEmpty()) videoFile = cleaned
                    }
                }
                cleanUpper.startsWith("#MOVIE") -> {
                    extractDtxHeaderValue(cleanLine, "#MOVIE", stripComments = true)?.let {
                        val cleaned = BmsDtxParser.cleanMediaPath(it)
                        if (cleaned.isNotEmpty()) videoFile = cleaned
                    }
                }
                cleanUpper.startsWith("#VIDEO") && cleanLine.length > 8 -> {
                    val key = cleanLine.substring(6, 8).uppercase()
                    val value = BmsDtxParser.cleanMediaPath(cleanLine.substring(8).trimStart(':', ' ', '\t'))
                    if (value.isNotEmpty()) videoMap[key] = value
                }
                cleanUpper.startsWith("#STAGEFILE") -> {
                    extractDtxHeaderValue(cleanLine, "#STAGEFILE", stripComments = true)?.let {
                        val cleaned = BmsDtxParser.cleanMediaPath(it)
                        if (cleaned.isNotEmpty()) staticBgaImage = cleaned
                    }
                }
                cleanUpper.startsWith("#BACKBMP") || cleanUpper.startsWith("#PREIMAGE") -> {
                    val prefix = if (cleanUpper.startsWith("#BACKBMP")) "#BACKBMP" else "#PREIMAGE"
                    extractDtxHeaderValue(cleanLine, prefix, stripComments = true)?.let {
                        val cleaned = BmsDtxParser.cleanMediaPath(it)
                        if (cleaned.isNotEmpty() && staticBgaImage == null) staticBgaImage = cleaned
                    }
                }
                cleanUpper.startsWith("#DLEVEL") -> {
                    extractDtxHeaderValue(cleanLine, "#DLEVEL", stripComments = true)?.toIntOrNull()?.let {
                        dtxLevel = it
                    }
                }
            }
        }

        val resolvedTitle = title.ifBlank { fallbackTitle }
        val timeline = ChartTimelineBuilder.buildNotes(
            initialBpm = baseBpm,
            measureScale = measureScale,
            rawEvents = rawEvents,
            bpmMap = bpmMap,
            wavMap = wavMap,
            bmpMap = bmpMap,
            aviMap = aviMap,
            videoMap = videoMap,
            fallbackVideoFile = videoFile,
            channelMapper = ::mapDtxChannelToPad
        )

        require(timeline.notes.isNotEmpty() || timeline.bgmNotes.isNotEmpty()) {
            "DTX 파일에서 연주 가능한 드럼 노트를 찾을 수 없습니다."
        }

        val resolvedStaticBga = staticBgaImage
            ?: timeline.bgaEvents.firstOrNull { it.type == BgaMediaType.IMAGE }?.mediaPath
            ?: bmpMap.entries.firstOrNull { it.key != "00" && !BmsDtxParser.isVideoExtension(it.value) }?.value

        val resolvedVideoFile = videoFile
            ?: aviMap.values.firstOrNull()
            ?: videoMap.values.firstOrNull()
            ?: bmpMap.values.firstOrNull { BmsDtxParser.isVideoExtension(it) }

        val difficultyLabel = BmsDtxParser.resolveDifficultyLabel(
            dtxLevel = dtxLevel,
            title = resolvedTitle,
            noteCount = timeline.notes.size,
            durationMs = timeline.durationMs
        )

        ParsedChartResult(
            format = ChartFileFormat.DTX,
            title = resolvedTitle,
            bpm = baseBpm,
            notes = timeline.notes,
            durationMs = timeline.durationMs,
            difficultyLabel = difficultyLabel,
            bgmNotes = timeline.bgmNotes,
            bgaEvents = timeline.bgaEvents,
            bgaVideoFile = resolvedVideoFile,
            staticBgaImage = resolvedStaticBga
        )
    }

    private fun mapDtxChannelToPad(channel: String): Int? {
        return when (channel) {
            "13" -> 0  // Bass Drum -> KICK
            "1C" -> 1  // Left Bass / Rim -> RIM
            "12" -> 2  // Snare -> SNARE
            "1B" -> 3  // Hi-Hat Foot -> CLAP/Pedal
            "11" -> 4  // Hi-Hat Close -> CHH
            "18" -> 5  // Hi-Hat Open -> OHH
            "15" -> 6  // Low Tom -> TOM 1
            "14" -> 7  // High Tom -> TOM 2
            "17" -> 8  // Floor Tom -> TOM 3
            "16" -> 9  // Cymbal / Crash -> CRASH
            "19" -> 10 // Ride Cymbal -> RIDE
            "1A" -> 11 // Left Cymbal -> COWBELL / Aux
            "1D" -> 12
            "1E" -> 13
            "1F" -> 14
            "10" -> 15
            else -> null
        }
    }

    private fun stripDtxComment(line: String): String {
        val idx = line.indexOf(';')
        return if (idx >= 0) line.substring(0, idx).trim() else line
    }

    private fun extractDtxHeaderValue(line: String, prefix: String, stripComments: Boolean): String? {
        val rest = line.substring(prefix.length)
        if (rest.isEmpty() || (!rest[0].isWhitespace() && rest[0] != ':')) return null
        val trimmed = rest.trimStart(':', ' ', '\t').trim()
        return if (stripComments) stripDtxComment(trimmed) else trimmed
    }

    private val CHANNEL_LINE_REGEX = Regex("^#(\\d{3})([0-9A-Za-z]{2}):(.*)$")
}

private data class GridEvent(
    val measure: Int,
    val channel: String,
    val data: String
)

private object ChartTimelineBuilder {

    private data class BeatTempoChange(
        val beat: Double,
        val bpm: Double
    )

    private data class BeatNote(
        val beat: Double,
        val lane: Int,
        val sound: String
    )

    private data class BeatBgaEvent(
        val beat: Double,
        val layer: Int,
        val mediaPath: String,
        val type: BgaMediaType
    )

    data class BuiltTimeline(
        val notes: List<ChartNoteEntry>,
        val bgmNotes: List<ChartNoteEntry>,
        val bgaEvents: List<BgaTimelineEvent>,
        val durationMs: Long
    )

    fun buildNotes(
        initialBpm: Double,
        measureScale: Map<Int, Double>,
        rawEvents: List<GridEvent>,
        bpmMap: Map<String, Double>,
        wavMap: Map<String, String>,
        bmpMap: Map<String, String>,
        aviMap: Map<String, String>,
        videoMap: Map<String, String>,
        fallbackVideoFile: String?,
        channelMapper: (String) -> Int?
    ): BuiltTimeline {
        val maxMeasure = maxOf(
            rawEvents.maxOfOrNull { it.measure } ?: 0,
            measureScale.keys.maxOrNull() ?: 0
        )

        // Precompute cumulative start beat for each measure
        val measureStartBeats = DoubleArray(maxMeasure + 2)
        for (m in 0..maxMeasure) {
            val beatsInMeasure = 4.0 * (measureScale[m] ?: 1.0)
            measureStartBeats[m + 1] = measureStartBeats[m] + beatsInMeasure
        }

        val tempoChanges = mutableListOf(BeatTempoChange(beat = 0.0, bpm = initialBpm.coerceAtLeast(20.0)))
        val beatNotes = mutableListOf<BeatNote>()
        val beatBgmNotes = mutableListOf<BeatNote>()
        val beatBgaEvents = mutableListOf<BeatBgaEvent>()

        for (ev in rawEvents) {
            val cleaned = ev.data.filter { !it.isWhitespace() }
            val objectCount = cleaned.length / 2
            if (objectCount <= 0) continue

            val mStart = measureStartBeats[ev.measure]
            val mLen = measureStartBeats[ev.measure + 1] - mStart

            val padLane = channelMapper(ev.channel)
            val isHexBpm = ev.channel == "03"
            val isExtBpm = ev.channel == "08"
            val isBgm = ev.channel == "01"
            val bgaLayer = mapBgaChannelToLayer(ev.channel)

            if (padLane == null && !isHexBpm && !isExtBpm && !isBgm && bgaLayer == null) continue

            for (i in 0 until objectCount) {
                val token = cleaned.substring(i * 2, i * 2 + 2).uppercase()
                if (token == "00") continue

                val beatPos = mStart + (i.toDouble() / objectCount.toDouble()) * mLen
                when {
                    isHexBpm -> {
                        val hexBpm = token.toIntOrNull(16)
                        if (hexBpm != null && hexBpm > 0) {
                            tempoChanges.add(BeatTempoChange(beat = beatPos, bpm = hexBpm.toDouble()))
                        }
                    }
                    isExtBpm -> {
                        val extBpm = bpmMap[token]
                        if (extBpm != null && extBpm > 0.0) {
                            tempoChanges.add(BeatTempoChange(beat = beatPos, bpm = extBpm))
                        }
                    }
                    isBgm -> {
                        val sound = wavMap[token].orEmpty()
                        if (sound.isNotEmpty()) {
                            beatBgmNotes.add(BeatNote(beat = beatPos, lane = 0, sound = sound))
                        }
                    }
                    bgaLayer != null -> {
                        val mediaPath = resolveBgaToken(
                            channel = ev.channel,
                            token = token,
                            bmpMap = bmpMap,
                            aviMap = aviMap,
                            videoMap = videoMap,
                            fallbackVideoFile = fallbackVideoFile
                        )
                        if (!mediaPath.isNullOrEmpty()) {
                            val type = if (ev.channel == "54" || BmsDtxParser.isVideoExtension(mediaPath)) {
                                BgaMediaType.VIDEO
                            } else {
                                BgaMediaType.IMAGE
                            }
                            beatBgaEvents.add(
                                BeatBgaEvent(
                                    beat = beatPos,
                                    layer = bgaLayer,
                                    mediaPath = mediaPath,
                                    type = type
                                )
                            )
                        }
                    }
                    padLane != null -> {
                        val sound = wavMap[token].orEmpty()
                        beatNotes.add(BeatNote(beat = beatPos, lane = padLane, sound = sound))
                    }
                }
            }
        }

        if (beatNotes.isEmpty() && beatBgmNotes.isEmpty()) {
            return BuiltTimeline(
                notes = emptyList(),
                bgmNotes = emptyList(),
                bgaEvents = emptyList(),
                durationMs = 0L
            )
        }

        // Collapse duplicate tempo events at the same beat (keep latest) and sort by beat
        val sortedTempos = tempoChanges
            .sortedBy { it.beat }
            .fold(mutableListOf<BeatTempoChange>()) { acc, item ->
                if (acc.isNotEmpty() && kotlin.math.abs(acc.last().beat - item.beat) < 1e-9) {
                    acc[acc.lastIndex] = item
                } else {
                    acc.add(item)
                }
                acc
            }

        // Build cumulative elapsed ms at each tempo segment start
        val segmentStartMs = DoubleArray(sortedTempos.size)
        for (i in 1 until sortedTempos.size) {
            val prev = sortedTempos[i - 1]
            val curr = sortedTempos[i]
            val deltaBeats = (curr.beat - prev.beat).coerceAtLeast(0.0)
            segmentStartMs[i] = segmentStartMs[i - 1] + (deltaBeats * 60_000.0 / prev.bpm)
        }

        fun beatToMs(targetBeat: Double): Long {
            var segIdx = 0
            for (i in 1 until sortedTempos.size) {
                if (sortedTempos[i].beat <= targetBeat + 1e-9) {
                    segIdx = i
                } else {
                    break
                }
            }
            val seg = sortedTempos[segIdx]
            val deltaBeats = (targetBeat - seg.beat).coerceAtLeast(0.0)
            val ms = segmentStartMs[segIdx] + (deltaBeats * 60_000.0 / seg.bpm)
            return ms.roundToLong().coerceAtLeast(0L)
        }

        val entries = beatNotes
            .map { note ->
                ChartNoteEntry(
                    timeMs = beatToMs(note.beat),
                    lane = note.lane,
                    sound = note.sound
                )
            }
            .sortedWith(compareBy<ChartNoteEntry> { it.timeMs }.thenBy { it.lane })

        val bgmEntries = beatBgmNotes
            .map { note ->
                ChartNoteEntry(
                    timeMs = beatToMs(note.beat),
                    lane = 0,
                    sound = note.sound
                )
            }
            .sortedBy { it.timeMs }

        val bgaTimeline = beatBgaEvents
            .map { ev ->
                BgaTimelineEvent(
                    timeMs = beatToMs(ev.beat),
                    layer = ev.layer,
                    mediaPath = ev.mediaPath,
                    type = ev.type
                )
            }
            .sortedWith(compareBy<BgaTimelineEvent> { it.timeMs }.thenBy { it.layer })

        val durationMs = maxOf(
            entries.maxOfOrNull { it.timeMs } ?: 0L,
            bgmEntries.maxOfOrNull { it.timeMs } ?: 0L
        )
        return BuiltTimeline(
            notes = entries,
            bgmNotes = bgmEntries,
            bgaEvents = bgaTimeline,
            durationMs = durationMs
        )
    }

    private fun mapBgaChannelToLayer(channel: String): Int? {
        return when (channel) {
            "54" -> -1 // Video channel (#AVIxx / #VIDEOxx / #VIDEOFILE)
            "04" -> 0  // BGA Base
            "07" -> 1  // BGA Layer 1
            "55" -> 2  // DTX BGA Layer 2
            "56" -> 3  // DTX BGA Layer 3
            "57" -> 4  // DTX BGA Layer 4
            "58" -> 5  // DTX BGA Layer 5
            "59" -> 6  // DTX BGA Layer 6
            "60" -> 7  // DTX BGA Layer 7
            else -> null
        }
    }

    private fun resolveBgaToken(
        channel: String,
        token: String,
        bmpMap: Map<String, String>,
        aviMap: Map<String, String>,
        videoMap: Map<String, String>,
        fallbackVideoFile: String?
    ): String? {
        return if (channel == "54") {
            aviMap[token] ?: videoMap[token] ?: bmpMap[token] ?: fallbackVideoFile
        } else {
            bmpMap[token] ?: aviMap[token] ?: videoMap[token]
        }
    }
}
