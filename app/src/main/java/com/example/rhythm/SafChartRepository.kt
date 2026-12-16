package com.example.rhythm

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

data class IndexedAudioFolder(
    val folderName: String,
    val chartJsonUri: Uri?,
    val audioFilesByLowerName: Map<String, Uri>,
    val bgaFilesByLowerName: Map<String, Uri> = emptyMap(),
    val audioFilesByLowerStem: Map<String, Uri> = emptyMap(),
    val bgaFilesByLowerStem: Map<String, Uri> = emptyMap(),
    val audioFilesByFolder: Map<String, Map<String, Uri>> = emptyMap(),
    val audioStemsByFolder: Map<String, Map<String, Uri>> = emptyMap(),
    val bgaFilesByFolder: Map<String, Map<String, Uri>> = emptyMap(),
    val bgaStemsByFolder: Map<String, Map<String, Uri>> = emptyMap(),
    val extensionsByUri: Map<Uri, String> = emptyMap()
)

data class ScannedLibraryResult(
    val indexedFolder: IndexedAudioFolder,
    val scannedCharts: List<ScannedChartEntry>
)

data class ImportedChartOutcome(
    val fileName: String,
    val formatLabel: String,
    val result: Result<ParsedChartResult>
)

/**
 * Zero-permission Storage Access Framework (SAF) helper for reading chart.json, .bms, .bme, .dtx
 * and indexing / caching audio samples + BGA image/video files from a user-selected folder.
 */
class SafChartRepository(
    context: Context
) {
    private val appContext = context.applicationContext

    fun hasPersistedReadPermission(treeUri: Uri): Boolean {
        return runCatching {
            appContext.contentResolver.persistedUriPermissions.any { perm ->
                perm.uri == treeUri && perm.isReadPermission
            }
        }.getOrDefault(false)
    }

    suspend fun readChartFromFile(uri: Uri): Result<CustomChart> = withContext(Dispatchers.IO) {
        val imported = importChartFile(uri)
        imported.result.map { it.toCustomChart() }
    }

    suspend fun importChartFile(uri: Uri): ImportedChartOutcome = withContext(Dispatchers.IO) {
        val fileName = queryDisplayName(uri) ?: "unknown"
        val formatLabel = BmsDtxParser.detectFormat(fileName)?.label
            ?: fileName.substringAfterLast('.', "UNKNOWN").uppercase()

        val result = runCatching {
            val rawBytes = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes()
            } ?: error("선택한 채보 파일('$fileName')을 열 수 없습니다.")

            val text = decodeChartBytes(rawBytes)
            BmsDtxParser.parseByExtension(text, fileName).getOrThrow()
        }

        ImportedChartOutcome(
            fileName = fileName,
            formatLabel = formatLabel,
            result = result
        )
    }

    suspend fun scanFolder(treeUri: Uri): Result<IndexedAudioFolder> = withContext(Dispatchers.IO) {
        scanFolderInternal(treeUri).map { it.first }
    }

    suspend fun scanLibraryFolder(treeUri: Uri): Result<ScannedLibraryResult> = withContext(Dispatchers.IO) {
        scanFolderInternal(treeUri).map { (folder, discoveredCharts) ->
            val entries = discoveredCharts
                .sortedWith(compareBy<DiscoveredChartFile> { it.folderPath }.thenBy { it.fileName.lowercase() })
                .mapNotNull { item ->
                    val parsed = runCatching {
                        val rawBytes = appContext.contentResolver.openInputStream(item.uri)?.use { stream ->
                            stream.readBytes()
                        } ?: return@runCatching null
                        val text = decodeChartBytes(rawBytes)
                        BmsDtxParser.parseByExtension(text, item.fileName).getOrNull()
                    }.getOrNull() ?: return@mapNotNull null

                    val customChart = parsed.toCustomChart()
                    ScannedChartEntry(
                        chartUriString = item.uri.toString(),
                        folderPath = item.folderPath,
                        folderName = item.folderDisplayName,
                        fileName = item.fileName,
                        title = parsed.title,
                        bpm = parsed.bpm,
                        formatLabel = parsed.format.label,
                        difficultyLabel = parsed.difficultyLabel,
                        noteCount = parsed.notes.size,
                        bgmCount = parsed.bgmNotes.size,
                        bgaCount = customChart.referencedBgaFiles.size
                    )
                }

            ScannedLibraryResult(
                indexedFolder = folder,
                scannedCharts = entries
            )
        }
    }

    private data class DiscoveredChartFile(
        val uri: Uri,
        val folderPath: String,
        val folderDisplayName: String,
        val fileName: String
    )

    private fun scanFolderInternal(treeUri: Uri): Result<Pair<IndexedAudioFolder, List<DiscoveredChartFile>>> {
        return runCatching {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootFolderName = queryTreeName(treeUri, treeDocId) ?: "오디오 폴더"
            val audioMap = linkedMapOf<String, Uri>()
            val audioStemMap = linkedMapOf<String, Uri>()
            val bgaMap = linkedMapOf<String, Uri>()
            val bgaStemMap = linkedMapOf<String, Uri>()
            val audioByFolder = hashMapOf<String, MutableMap<String, Uri>>()
            val audioStemsByFolder = hashMapOf<String, MutableMap<String, Uri>>()
            val bgaByFolder = hashMapOf<String, MutableMap<String, Uri>>()
            val bgaStemsByFolder = hashMapOf<String, MutableMap<String, Uri>>()
            val extensionsByUri = hashMapOf<Uri, String>()
            val discoveredCharts = mutableListOf<DiscoveredChartFile>()
            var chartJsonUri: Uri? = null
            var fallbackBmsDtxUri: Uri? = null

            // BFS traversal so all subfolders are scanned and isolated per folder
            val queue = ArrayDeque<Triple<String, String, String>>() // docId, relativePrefix, displayFolderName
            queue.add(Triple(treeDocId, "", rootFolderName))

            while (queue.isNotEmpty()) {
                val (currentDocId, prefix, currentFolderName) = queue.removeFirst()
                val folderKey = prefix.lowercase()
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDocId)
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                )

                appContext.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

                    while (cursor.moveToNext()) {
                        val docId = if (idCol >= 0) cursor.getString(idCol) else continue
                        val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                        val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                        val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)

                        if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                            val nextPrefix = if (prefix.isEmpty()) displayName else "$prefix/$displayName"
                            queue.add(Triple(docId, nextPrefix, displayName.ifBlank { currentFolderName }))
                        } else {
                            val lowerName = displayName.lowercase()
                            val relPath = if (folderKey.isEmpty()) lowerName else "$folderKey/$lowerName"
                            val baseStem = lowerName.substringBeforeLast('.')
                            val relStem = relPath.substringBeforeLast('.')
                            val ext = lowerName.substringAfterLast('.', "")
                            if (ext.isNotEmpty()) {
                                extensionsByUri[childUri] = ext
                            }

                            val isBmsDtx = lowerName.endsWith(".bms") ||
                                lowerName.endsWith(".bme") ||
                                lowerName.endsWith(".dtx")

                            if (lowerName == "chart.json" && chartJsonUri == null) {
                                chartJsonUri = childUri
                            } else if (isBmsDtx) {
                                if (fallbackBmsDtxUri == null) {
                                    fallbackBmsDtxUri = childUri
                                }
                                discoveredCharts.add(
                                    DiscoveredChartFile(
                                        uri = childUri,
                                        folderPath = folderKey,
                                        folderDisplayName = currentFolderName,
                                        fileName = displayName
                                    )
                                )
                            } else if (isSupportedAudioFile(lowerName)) {
                                audioMap.putIfAbsent(relPath, childUri)
                                audioMap.putIfAbsent(lowerName, childUri)
                                audioStemMap.putIfAbsent(relStem, childUri)
                                audioStemMap.putIfAbsent(baseStem, childUri)
                                audioByFolder.getOrPut(folderKey) { linkedMapOf() }.putIfAbsent(lowerName, childUri)
                                audioStemsByFolder.getOrPut(folderKey) { linkedMapOf() }.putIfAbsent(baseStem, childUri)
                            } else if (isSupportedBgaFile(lowerName)) {
                                bgaMap.putIfAbsent(relPath, childUri)
                                bgaMap.putIfAbsent(lowerName, childUri)
                                bgaStemMap.putIfAbsent(relStem, childUri)
                                bgaStemMap.putIfAbsent(baseStem, childUri)
                                bgaByFolder.getOrPut(folderKey) { linkedMapOf() }.putIfAbsent(lowerName, childUri)
                                bgaStemsByFolder.getOrPut(folderKey) { linkedMapOf() }.putIfAbsent(baseStem, childUri)
                            }
                        }
                    }
                }
            }

            IndexedAudioFolder(
                folderName = rootFolderName,
                chartJsonUri = chartJsonUri ?: fallbackBmsDtxUri,
                audioFilesByLowerName = audioMap,
                bgaFilesByLowerName = bgaMap,
                audioFilesByLowerStem = audioStemMap,
                bgaFilesByLowerStem = bgaStemMap,
                audioFilesByFolder = audioByFolder,
                audioStemsByFolder = audioStemsByFolder,
                bgaFilesByFolder = bgaByFolder,
                bgaStemsByFolder = bgaStemsByFolder,
                extensionsByUri = extensionsByUri
            ) to discoveredCharts
        }
    }

    private fun decodeChartBytes(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }

        // Try strict UTF-8 first; if invalid bytes appear, fall back to Shift_JIS (standard BMS/DTX encoding)
        val utf8Valid = runCatching {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        }.getOrNull()
        if (utf8Valid != null) return utf8Valid

        val sjis = runCatching { Charset.forName("Shift_JIS") }.getOrNull()
        return if (sjis != null) String(bytes, sjis) else String(bytes, Charsets.UTF_8)
    }

    /**
     * Copies audio files from SAF URIs into app cache so SoundEngine can load them reliably
     * via local file paths without AssetFileDescriptor length issues.
     */
    suspend fun stageAudioFilesToCache(
        folder: IndexedAudioFolder,
        requestedSounds: Set<String>,
        preferredFolderPath: String = ""
    ): Map<String, File> = withContext(Dispatchers.IO) {
        val cacheDir = File(appContext.cacheDir, "custom_chart_audio")
        if (cacheDir.exists()) {
            cacheDir.deleteRecursively()
        }
        cacheDir.mkdirs()

        val targetsToCopy = if (requestedSounds.isNotEmpty()) {
            requestedSounds.mapNotNull { rawSound ->
                val uri = resolveMediaUri(
                    rawKey = rawSound,
                    preferredFolderPath = preferredFolderPath,
                    byFolder = folder.audioFilesByFolder,
                    stemsByFolder = folder.audioStemsByFolder,
                    byName = folder.audioFilesByLowerName,
                    byStem = folder.audioFilesByLowerStem
                )
                if (uri != null) rawSound to uri else null
            }
        } else {
            val scopedMap = folder.audioFilesByFolder[preferredFolderPath.lowercase()]
                ?: folder.audioFilesByLowerName
            scopedMap.entries.take(64).map { it.key to it.value }
        }

        stageTargetsToDirectory(
            targets = targetsToCopy,
            cacheDir = cacheDir,
            filePrefix = "sample",
            defaultExt = "wav",
            extensionsByUri = folder.extensionsByUri
        )
    }

    /**
     * Copies referenced BGA image & video files from the chart folder into local cache
     * so BitmapFactory and TextureView/MediaPlayer can render them reliably.
     */
    suspend fun stageBgaFilesToCache(
        folder: IndexedAudioFolder,
        requestedBgaFiles: Set<String>,
        preferredFolderPath: String = ""
    ): Map<String, File> = withContext(Dispatchers.IO) {
        val cacheDir = File(appContext.cacheDir, "custom_chart_bga")
        if (cacheDir.exists()) {
            cacheDir.deleteRecursively()
        }
        if (requestedBgaFiles.isEmpty()) {
            return@withContext emptyMap()
        }
        cacheDir.mkdirs()

        val targetsToCopy = requestedBgaFiles.mapNotNull { rawPath ->
            val uri = resolveMediaUri(
                rawKey = rawPath,
                preferredFolderPath = preferredFolderPath,
                byFolder = folder.bgaFilesByFolder,
                stemsByFolder = folder.bgaStemsByFolder,
                byName = folder.bgaFilesByLowerName,
                byStem = folder.bgaFilesByLowerStem
            )
            if (uri != null) rawPath to uri else null
        }

        stageTargetsToDirectory(
            targets = targetsToCopy,
            cacheDir = cacheDir,
            filePrefix = "bga",
            defaultExt = "png",
            extensionsByUri = folder.extensionsByUri
        )
    }

    private fun resolveMediaUri(
        rawKey: String,
        preferredFolderPath: String,
        byFolder: Map<String, Map<String, Uri>>,
        stemsByFolder: Map<String, Map<String, Uri>>,
        byName: Map<String, Uri>,
        byStem: Map<String, Uri>
    ): Uri? {
        val normalized = rawKey.replace('\\', '/').trim().lowercase()
        val baseName = normalized.substringAfterLast('/')
        val normalizedStem = normalized.substringBeforeLast('.')
        val baseStem = baseName.substringBeforeLast('.')
        val folderKey = preferredFolderPath.trim().lowercase()

        if (folderKey.isNotEmpty() || byFolder.containsKey("")) {
            val scopedPath = if (folderKey.isEmpty()) normalized else "$folderKey/$normalized"
            val scopedStemPath = if (folderKey.isEmpty()) normalizedStem else "$folderKey/$normalizedStem"
            val folderNames = byFolder[folderKey]
            val folderStems = stemsByFolder[folderKey]
            val scopedMatch = byName[scopedPath]
                ?: folderNames?.get(baseName)
                ?: byStem[scopedStemPath]
                ?: folderStems?.get(baseStem)
            if (scopedMatch != null) return scopedMatch
        }

        return byName[normalized]
            ?: byName[baseName]
            ?: byStem[normalizedStem]
            ?: byStem[baseStem]
    }

    private fun stageTargetsToDirectory(
        targets: List<Pair<String, Uri>>,
        cacheDir: File,
        filePrefix: String,
        defaultExt: String,
        extensionsByUri: Map<Uri, String>
    ): Map<String, File> {
        val staged = linkedMapOf<String, File>()
        val uriToLocalFile = mutableMapOf<Uri, File>()

        targets.forEachIndexed { index, (key, uri) ->
            val existing = uriToLocalFile[uri]
            if (existing != null) {
                staged[key] = existing
            } else {
                val safeExt = (extensionsByUri[uri] ?: key.substringAfterLast('.', defaultExt))
                    .lowercase()
                    .filter { it.isLetterOrDigit() }
                    .ifEmpty { defaultExt }
                val destFile = File(cacheDir, "${filePrefix}_${index}.$safeExt")
                val copied = runCatching {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                        true
                    } ?: false
                }.getOrDefault(false)

                if (copied && destFile.length() > 0L) {
                    uriToLocalFile[uri] = destFile
                    staged[key] = destFile
                }
            }
        }

        return staged
    }

    private fun queryDisplayName(uri: Uri): String? {
        val queried = runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.trim()?.takeIf(String::isNotEmpty) else null
                } else null
            }
        }.getOrNull()

        return queried ?: uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.substringAfterLast(':')
            ?.trim()
            ?.takeIf(String::isNotEmpty)
    }

    private fun queryTreeName(treeUri: Uri, rootDocId: String): String? {
        val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        return appContext.contentResolver.query(
            rootUri,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }

    private fun isSupportedAudioFile(lowerName: String): Boolean {
        return lowerName.endsWith(".wav") ||
            lowerName.endsWith(".ogg") ||
            lowerName.endsWith(".mp3") ||
            lowerName.endsWith(".flac") ||
            lowerName.endsWith(".m4a") ||
            lowerName.endsWith(".aac")
    }

    private fun isSupportedBgaFile(lowerName: String): Boolean {
        return lowerName.endsWith(".bmp") ||
            lowerName.endsWith(".png") ||
            lowerName.endsWith(".jpg") ||
            lowerName.endsWith(".jpeg") ||
            lowerName.endsWith(".webp") ||
            lowerName.endsWith(".gif") ||
            lowerName.endsWith(".mp4") ||
            lowerName.endsWith(".webm") ||
            lowerName.endsWith(".avi") ||
            lowerName.endsWith(".mkv") ||
            lowerName.endsWith(".mov") ||
            lowerName.endsWith(".mpg") ||
            lowerName.endsWith(".mpeg") ||
            lowerName.endsWith(".m4v") ||
            lowerName.endsWith(".3gp")
    }
}
