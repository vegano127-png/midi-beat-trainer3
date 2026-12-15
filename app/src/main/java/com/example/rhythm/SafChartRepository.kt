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
    val audioFilesByLowerName: Map<String, Uri>
)

data class ImportedChartOutcome(
    val fileName: String,
    val formatLabel: String,
    val result: Result<ParsedChartResult>
)

/**
 * Zero-permission Storage Access Framework (SAF) helper for reading chart.json, .bms, .bme, .dtx
 * and indexing / caching audio samples from a user-selected folder.
 */
class SafChartRepository(
    context: Context
) {
    private val appContext = context.applicationContext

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
        runCatching {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val folderName = queryTreeName(treeUri, treeDocId) ?: "오디오 폴더"
            val audioMap = linkedMapOf<String, Uri>()
            var chartJsonUri: Uri? = null
            var fallbackBmsDtxUri: Uri? = null

            // BFS traversal so subfolders (if any) are also indexed
            val queue = ArrayDeque<Pair<String, String>>() // docId to relativePrefix
            queue.add(treeDocId to "")

            while (queue.isNotEmpty()) {
                val (currentDocId, prefix) = queue.removeFirst()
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
                            queue.add(docId to nextPrefix)
                        } else {
                            val lowerName = displayName.lowercase()
                            if (lowerName == "chart.json" && chartJsonUri == null) {
                                chartJsonUri = childUri
                            } else if ((lowerName.endsWith(".bms") || lowerName.endsWith(".bme") || lowerName.endsWith(".dtx")) && fallbackBmsDtxUri == null) {
                                fallbackBmsDtxUri = childUri
                            } else if (isSupportedAudioFile(lowerName)) {
                                val relPath = if (prefix.isEmpty()) lowerName else "$prefix/$lowerName"
                                audioMap.putIfAbsent(relPath, childUri)
                                audioMap.putIfAbsent(lowerName, childUri)
                            }
                        }
                    }
                }
            }

            IndexedAudioFolder(
                folderName = folderName,
                chartJsonUri = chartJsonUri ?: fallbackBmsDtxUri,
                audioFilesByLowerName = audioMap
            )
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
     * Copies audio files from SAF URIs into app cache so SoundPool can load them reliably
     * via local file paths without AssetFileDescriptor length issues.
     */
    suspend fun stageAudioFilesToCache(
        folder: IndexedAudioFolder,
        requestedSounds: Set<String>
    ): Map<String, File> = withContext(Dispatchers.IO) {
        val cacheDir = File(appContext.cacheDir, "custom_chart_audio")
        if (cacheDir.exists()) {
            cacheDir.deleteRecursively()
        }
        cacheDir.mkdirs()

        val targetsToCopy = if (requestedSounds.isNotEmpty()) {
            requestedSounds.mapNotNull { rawSound ->
                val normalized = rawSound.replace('\\', '/').trim().lowercase()
                val baseName = normalized.substringAfterLast('/')
                val uri = folder.audioFilesByLowerName[normalized]
                    ?: folder.audioFilesByLowerName[baseName]
                if (uri != null) rawSound to uri else null
            }
        } else {
            folder.audioFilesByLowerName.entries.take(64).map { it.key to it.value }
        }

        val staged = linkedMapOf<String, File>()
        val uriToLocalFile = mutableMapOf<Uri, File>()

        targetsToCopy.forEachIndexed { index, (soundKey, uri) ->
            val existing = uriToLocalFile[uri]
            if (existing != null) {
                staged[soundKey] = existing
            } else {
                val safeExt = soundKey.substringAfterLast('.', "wav")
                    .lowercase()
                    .filter { it.isLetterOrDigit() }
                    .ifEmpty { "wav" }
                val destFile = File(cacheDir, "sample_${index}.$safeExt")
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
                    staged[soundKey] = destFile
                }
            }
        }

        staged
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
}
