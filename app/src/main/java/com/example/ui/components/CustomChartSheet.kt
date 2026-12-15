package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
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
    customAudioStatus: CustomAudioLoadStatus,
    customChartError: String?,
    chartImportFeedback: ChartImportFeedback?,
    isAutoPlayEnabled: Boolean,
    onPickChartFolder: () -> Unit,
    onPickChartFile: () -> Unit,
    onPickAudioFolder: () -> Unit,
    onToggleAutoPlay: () -> Unit,
    onSwitchToBuiltIn: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioPanel,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Primary File Picker: .bms / .bme / .dtx / .json
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LedCyan.copy(alpha = 0.16f))
                    .border(1.dp, LedCyan, RoundedCornerShape(12.dp))
                    .clickable(onClick = onPickChartFile)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("pick_bms_dtx_file_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = LedCyan,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.action_pick_bms_dtx_file),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.action_pick_bms_dtx_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Secondary Pickers: Chart+Audio Folder & Audio Folder
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(LedAmber.copy(alpha = 0.14f))
                        .border(1.dp, LedAmber.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onPickChartFolder)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("pick_chart_folder_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = LedAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_pick_chart_folder),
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
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("pick_audio_folder_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AudioFile,
                        contentDescription = null,
                        tint = LedCyan,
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

            // BMS / BME / DTX / JSON Parse Result & Status Card
            if (chartImportFeedback != null) {
                ChartParseResultCard(feedback = chartImportFeedback)
            }

            // Loaded Chart & Audio Status Card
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
                            "[${customChart.formatLabel}] ${customChart.name} · ${customChart.notes.size}노트 · ${formatMs(customChart.durationMs)}"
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
                            "$customFolderName · 채보 파일 대기 중"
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

            // Auto-play toggle for previewing loaded chart on AudioTrack clock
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

            if (isCustomChartMode) {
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

            // Explicit Back to Main Screen button at bottom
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
        // Success / Failure Status Banner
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
            // Summary metadata: Title, BPM, Note Count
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
            }

            // First 10 notes preview (time_ms + lane)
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

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
