package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.CustomAudioLoadStatus
import com.example.rhythm.ChartImportFeedback
import com.example.rhythm.CustomChart
import com.example.rhythm.DrumPadCatalog
import com.example.rhythm.ScannedChartEntry
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCoral
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedLime
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomChartSheet(
    isCustomChartMode: Boolean,
    customChart: CustomChart?,
    customFolderName: String?,
    savedChartFolderUri: String?,
    scannedCharts: List<ScannedChartEntry>,
    selectedScannedChartUri: String?,
    isScanningFolder: Boolean,
    folderScanMessage: String?,
    customAudioStatus: CustomAudioLoadStatus,
    customChartError: String?,
    chartImportFeedback: ChartImportFeedback?,
    isAutoPlayEnabled: Boolean,
    onSetOrChangeSongFolder: () -> Unit,
    onRescanSongFolder: () -> Unit,
    onSelectScannedChart: (ScannedChartEntry) -> Unit,
    onPickChartFile: () -> Unit,
    onPickAudioFolder: () -> Unit,
    onToggleAutoPlay: () -> Unit,
    onSwitchToBuiltIn: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasFolderConfigured = !savedChartFolderUri.isNullOrBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioPanel,
        contentColor = TextPrimary
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("chart_sheet_back_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_to_trainer),
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_back),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.chart_sheet_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.chart_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Primary Action: 곡 폴더 설정 / 폴더 변경 + 다시 스캔
            item(key = "folder_controls") {
                if (!hasFolderConfigured) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LedCyan.copy(alpha = 0.16f))
                            .border(1.5.dp, LedCyan, RoundedCornerShape(12.dp))
                            .clickable(onClick = onSetOrChangeSongFolder)
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .testTag("set_song_folder_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CreateNewFolder,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.action_set_song_folder),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.action_set_song_folder_desc),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioObsidian)
                            .border(1.dp, LedCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderOpen,
                                contentDescription = null,
                                tint = LedAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = customFolderName ?: "설정된 곡 폴더",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "스캔된 곡 ${scannedCharts.size}곡 · 하위 폴더 자동 연결",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LedCyan
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(LedAmber.copy(alpha = 0.16f))
                                    .border(1.dp, LedAmber.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                                    .clickable(onClick = onSetOrChangeSongFolder)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("change_song_folder_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    tint = LedAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "  ${stringResource(R.string.action_change_song_folder)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioElevated)
                                    .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isScanningFolder, onClick = onRescanSongFolder)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("rescan_song_folder_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = LedCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "  ${stringResource(R.string.action_rescan_song_folder)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Scan progress & completion banner ("총 N곡을 찾았습니다")
            if (isScanningFolder || folderScanMessage != null) {
                item(key = "scan_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isScanningFolder) LedAmber.copy(alpha = 0.14f)
                                else LedLime.copy(alpha = 0.14f)
                            )
                            .border(
                                1.dp,
                                if (isScanningFolder) LedAmber.copy(alpha = 0.7f) else LedLime.copy(alpha = 0.7f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("folder_scan_message"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isScanningFolder) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = LedAmber,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = LedLime,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (isScanningFolder) {
                                stringResource(R.string.scanning_folder_progress)
                            } else {
                                folderScanMessage.orEmpty()
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Scanned Song List Header
            item(key = "scanned_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LibraryMusic,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.scanned_songs_header),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "${scannedCharts.size}곡",
                        style = MaterialTheme.typography.labelMedium,
                        color = LedCyan
                    )
                }
            }

            if (scannedCharts.isEmpty() && !isScanningFolder) {
                item(key = "scanned_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioObsidian)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.scanned_songs_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = scannedCharts,
                    key = { idx, item -> "${item.chartUriString}_$idx" }
                ) { index, entry ->
                    ScannedSongRow(
                        entry = entry,
                        isSelected = isCustomChartMode && selectedScannedChartUri == entry.chartUriString,
                        index = index,
                        onClick = {
                            onSelectScannedChart(entry)
                            onDismiss()
                        }
                    )
                }
            }

            // Secondary Single File / Audio Folder Pickers
            item(key = "manual_pickers") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onPickChartFile)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("pick_bms_dtx_file_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "단일 파일 열기",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onPickAudioFolder)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("pick_audio_folder_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AudioFile,
                            contentDescription = null,
                            tint = LedAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_pick_audio_folder),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // BMS / BME / DTX / JSON Parse Result & Status Card
            if (chartImportFeedback != null) {
                item(key = "parse_feedback") {
                    ChartParseResultCard(feedback = chartImportFeedback)
                }
            }

            // Loaded Chart & Audio Status Card
            item(key = "status_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioObsidian)
                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.chart_status_header),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.label_chart_file),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = if (customChart != null) {
                                "[${customChart.formatLabel}] ${customChart.name} · ${customChart.notes.size}노트 · BGM ${customChart.bgmNotes.size} · BGA ${customChart.referencedBgaFiles.size}"
                            } else {
                                stringResource(R.string.value_none_loaded)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (customChart != null) LedLime else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.label_audio_folder),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        val audioSummary = when {
                            customAudioStatus.isLoading ->
                                "불러오는 중 ${customAudioStatus.loadedCount}/${customAudioStatus.totalCount}…"
                            customAudioStatus.totalCount > 0 ->
                                "${customFolderName ?: "폴더"} · ${customAudioStatus.loadedCount}/${customAudioStatus.totalCount} 준비됨"
                            customFolderName != null ->
                                "$customFolderName · 준비됨"
                            else -> stringResource(R.string.value_none_loaded)
                        }
                        Text(
                            text = audioSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (customAudioStatus.totalCount > 0) LedCyan else TextMuted
                        )
                    }

                    if (customChartError != null && chartImportFeedback?.isSuccess != false) {
                        Text(
                            text = customChartError,
                            style = MaterialTheme.typography.labelSmall,
                            color = LedCoral
                        )
                    }
                }
            }

            // Auto-play toggle
            item(key = "autoplay_toggle") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioElevated)
                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleAutoPlay)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("autoplay_toggle_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_autoplay_preview),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.desc_autoplay_preview),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = isAutoPlayEnabled,
                        onCheckedChange = { onToggleAutoPlay() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioObsidian,
                            checkedTrackColor = LedCyan
                        )
                    )
                }
            }

            if (isCustomChartMode) {
                item(key = "switch_builtin") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                onSwitchToBuiltIn()
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("switch_builtin_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.action_use_builtin_patterns),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            item(key = "done_button") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioElevated)
                        .border(1.dp, LedCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("chart_sheet_done_button"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = LedCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "  ${stringResource(R.string.action_back_to_main)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannedSongRow(
    entry: ScannedChartEntry,
    isSelected: Boolean,
    index: Int,
    onClick: () -> Unit
) {
    val difficultyColor = when (entry.difficultyLabel) {
        "초급" -> LedLime
        "고급" -> LedCoral
        else -> LedAmber
    }
    val bpmText = if (entry.bpm % 1.0 == 0.0) {
        "BPM ${entry.bpm.toInt()}"
    } else {
        "BPM %.1f".format(entry.bpm)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) LedCyan.copy(alpha = 0.14f) else StudioObsidian)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) LedCyan else StudioBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("scanned_chart_item_$index"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BadgeChip(label = entry.formatLabel, color = LedCyan)
                BadgeChip(label = entry.difficultyLabel, color = difficultyColor)
                Text(
                    text = bpmText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "· ${entry.noteCount}노트",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            val mediaFlags = buildList {
                if (entry.folderName.isNotBlank()) add(entry.folderName)
                if (entry.bgmCount > 0) add("BGM")
                if (entry.bgaCount > 0) add("BGA")
            }.joinToString(" · ")
            if (mediaFlags.isNotEmpty()) {
                Text(
                    text = mediaFlags,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "${entry.title} 재생",
            tint = if (isSelected) LedCyan else LedAmber,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun BadgeChip(label: String, color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun ChartParseResultCard(feedback: ChartImportFeedback) {
    val accentColor = if (feedback.isSuccess) LedLime else LedCoral

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioObsidian)
            .border(1.dp, accentColor.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            .padding(14.dp)
            .testTag("chart_parse_result_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("chart_parse_status_banner"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (feedback.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (feedback.isSuccess) "파싱 성공 · ${feedback.formatLabel}" else "파싱 실패 · ${feedback.formatLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = feedback.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }

        if (feedback.isSuccess) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioElevated)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ParseMetaRow(label = "곡 제목", value = feedback.title)
                ParseMetaRow(label = "파일명", value = feedback.fileName)
                ParseMetaRow(
                    label = "BPM",
                    value = if (feedback.bpm % 1.0 == 0.0) "${feedback.bpm.toInt()}" else "%.2f".format(feedback.bpm)
                )
                ParseMetaRow(label = "노트 수", value = "${feedback.noteCount}개")
                if (feedback.bgmCount > 0 || feedback.bgaCount > 0) {
                    ParseMetaRow(
                        label = "BGM / BGA",
                        value = "BGM ${feedback.bgmCount}개 · BGA 미디어 ${feedback.bgaCount}개"
                    )
                }
            }

            Text(
                text = stringResource(R.string.chart_first_ten_notes_header),
                style = MaterialTheme.typography.labelSmall,
                color = LedCyan
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioElevated)
                    .padding(8.dp)
                    .testTag("chart_first_ten_notes_list"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                feedback.previewNotes.take(10).forEachIndexed { idx, note ->
                    val padIndex = ((note.lane % 16) + 16) % 16
                    val padSpec = DrumPadCatalog.pads[padIndex]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = "${note.timeMs} ms",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = LedCyan
                        )
                        Text(
                            text = "레인 ${note.lane} (${padSpec.padNumber}·${padSpec.shortName})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                        if (note.sound.isNotBlank()) {
                            Text(
                                text = note.sound.substringAfterLast('/'),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParseMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
