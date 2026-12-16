package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioClockStatus
import com.example.rhythm.JudgmentPreset
import com.example.rhythm.JudgmentWindows
import com.example.ui.TrainerViewModel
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
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrainerSettingsSheet(
    noteSpeed: Float,
    lookaheadMs: Int,
    judgmentWindows: JudgmentWindows,
    audioClockStatus: AudioClockStatus,
    isBgaEnabled: Boolean,
    bgaBrightness: Float,
    onSetNoteSpeed: (Float) -> Unit,
    onAdjustNoteSpeed: (Float) -> Unit,
    onSetBgaEnabled: (Boolean) -> Unit,
    onSetBgaBrightness: (Float) -> Unit,
    onAdjustBgaBrightness: (Float) -> Unit,
    onApplyJudgmentPreset: (JudgmentPreset) -> Unit,
    onAdjustPerfectWindow: (Int) -> Unit,
    onAdjustGoodWindow: (Int) -> Unit,
    onAdjustMissWindow: (Int) -> Unit,
    onTestAudioClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val speedPresets = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with explicit top-left Back button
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
                        .testTag("settings_sheet_back_button"),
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
                        text = stringResource(R.string.settings_sheet_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_sheet_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Section 1: Note Speed
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioObsidian)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                            imageVector = Icons.Filled.Speed,
                            contentDescription = null,
                            tint = LedCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_note_speed_header),
                            style = MaterialTheme.typography.labelMedium,
                            color = LedCyan
                        )
                    }
                    Text(
                        text = "${formatSpeed(noteSpeed)} · ${lookaheadMs}ms",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        modifier = Modifier.testTag("note_speed_value_text")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { onAdjustNoteSpeed(-0.1f) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioElevated)
                            .testTag("note_speed_decrease_button")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "노트 속도 감소", tint = TextPrimary)
                    }

                    Slider(
                        value = noteSpeed,
                        onValueChange = onSetNoteSpeed,
                        valueRange = TrainerViewModel.MIN_NOTE_SPEED..TrainerViewModel.MAX_NOTE_SPEED,
                        colors = SliderDefaults.colors(
                            thumbColor = LedCyan,
                            activeTrackColor = LedCyan,
                            inactiveTrackColor = StudioElevated
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("note_speed_slider")
                    )

                    IconButton(
                        onClick = { onAdjustNoteSpeed(0.1f) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioElevated)
                            .testTag("note_speed_increase_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "노트 속도 증가", tint = TextPrimary)
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    speedPresets.forEach { preset ->
                        val selected = abs(noteSpeed - preset) < 0.03f
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) LedCyan.copy(alpha = 0.18f) else StudioElevated)
                                .border(
                                    1.dp,
                                    if (selected) LedCyan else StudioBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSetNoteSpeed(preset) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("speed_preset_${preset}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formatSpeed(preset),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) LedCyan else TextPrimary
                            )
                        }
                    }
                }
            }

            // Section 2: BGA Background & Note Visibility
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioObsidian)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = LedCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_bga_visibility_header),
                        style = MaterialTheme.typography.labelMedium,
                        color = LedCyan
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioElevated)
                        .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                        .clickable { onSetBgaEnabled(!isBgaEnabled) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("bga_enabled_toggle"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_bga_toggle_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_bga_toggle_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = isBgaEnabled,
                        onCheckedChange = onSetBgaEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioObsidian,
                            checkedTrackColor = LedCyan
                        )
                    )
                }

                val overlayPercent = ((0.85f - bgaBrightness.coerceIn(0f, 1f) * 0.70f) * 100f).roundToInt()
                val brightnessPercent = (bgaBrightness.coerceIn(0f, 1f) * 100f).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_bga_brightness_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "밝기 ${brightnessPercent}% (암막 ${overlayPercent}%)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isBgaEnabled) LedCyan else TextMuted,
                        modifier = Modifier.testTag("bga_brightness_value_text")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { onAdjustBgaBrightness(-0.1f) },
                        enabled = isBgaEnabled,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioElevated)
                            .testTag("bga_brightness_decrease_button")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "BGA 밝기 낮추기", tint = TextPrimary)
                    }

                    Slider(
                        value = bgaBrightness,
                        onValueChange = onSetBgaBrightness,
                        valueRange = 0f..1f,
                        enabled = isBgaEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = LedCyan,
                            activeTrackColor = LedCyan,
                            inactiveTrackColor = StudioElevated
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bga_brightness_slider")
                    )

                    IconButton(
                        onClick = { onAdjustBgaBrightness(0.1f) },
                        enabled = isBgaEnabled,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioElevated)
                            .testTag("bga_brightness_increase_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "BGA 밝기 높이기", tint = TextPrimary)
                    }
                }
            }

            // Section 3: Judgment Windows (Perfect / Good / Miss)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioObsidian)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_judgment_header),
                    style = MaterialTheme.typography.labelMedium,
                    color = LedAmber
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JudgmentPreset.entries.forEach { preset ->
                        val selected = judgmentWindows == preset.windows
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) LedAmber.copy(alpha = 0.18f) else StudioElevated)
                                .border(
                                    1.dp,
                                    if (selected) LedAmber else StudioBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onApplyJudgmentPreset(preset) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("judgment_preset_${preset.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) LedAmber else TextPrimary
                            )
                        }
                    }
                }

                // Proportional Visual Bar of Perfect / Good / Miss ranges
                JudgmentWindowBar(windows = judgmentWindows)

                JudgmentWindowStepperRow(
                    label = "퍼펙트 (PERFECT)",
                    valueMs = judgmentWindows.perfectMs,
                    accentColor = LedLime,
                    decreaseTag = "perfect_window_decrease",
                    increaseTag = "perfect_window_increase",
                    onDecrease = { onAdjustPerfectWindow(-5) },
                    onIncrease = { onAdjustPerfectWindow(5) }
                )

                JudgmentWindowStepperRow(
                    label = "굿 (GOOD)",
                    valueMs = judgmentWindows.goodMs,
                    accentColor = LedCyan,
                    decreaseTag = "good_window_decrease",
                    increaseTag = "good_window_increase",
                    onDecrease = { onAdjustGoodWindow(-5) },
                    onIncrease = { onAdjustGoodWindow(5) }
                )

                JudgmentWindowStepperRow(
                    label = "미스 (MISS)",
                    valueMs = judgmentWindows.missMs,
                    accentColor = LedCoral,
                    decreaseTag = "miss_window_decrease",
                    increaseTag = "miss_window_increase",
                    onDecrease = { onAdjustMissWindow(-5) },
                    onIncrease = { onAdjustMissWindow(5) }
                )
            }

            // Section 3: AudioTrack Low-Latency & Clock Synchronization
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioObsidian)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = LedLime,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_audio_clock_header),
                            style = MaterialTheme.typography.labelMedium,
                            color = LedLime
                        )
                    }
                    Text(
                        text = if (audioClockStatus.isTimestampSynced) "하드웨어 동기화" else "프레임 클럭",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (audioClockStatus.isTimestampSynced) LedLime else LedCyan
                    )
                }

                ClockSpecRow(
                    label = "오디오 엔진",
                    value = audioClockStatus.engineLabel,
                    valueColor = TextPrimary
                )
                ClockSpecRow(
                    label = "스트림 규격",
                    value = "${audioClockStatus.sampleRateHz} Hz · 버스트 ${audioClockStatus.burstFrames}f (버퍼 ${audioClockStatus.bufferFrames}f)",
                    valueColor = TextSecondary
                )
                ClockSpecRow(
                    label = "출력 지연 시간",
                    value = "%.1f ms (보정 적용)".format(audioClockStatus.outputLatencyMs),
                    valueColor = LedCyan
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioElevated)
                        .border(1.dp, LedLime.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onTestAudioClick)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("test_audio_click_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_test_audio_click),
                        style = MaterialTheme.typography.labelMedium,
                        color = LedLime
                    )
                }
            }

            // Explicit Bottom Back Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioElevated)
                    .border(1.dp, LedCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("settings_sheet_done_button"),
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
private fun JudgmentWindowBar(windows: JudgmentWindows) {
    val total = windows.missMs.coerceAtLeast(40).toFloat()
    val perfectFrac = (windows.perfectMs / total).coerceIn(0.1f, 0.8f)
    val goodFrac = ((windows.goodMs - windows.perfectMs) / total).coerceIn(0.05f, 0.8f)
    val missFrac = (1f - perfectFrac - goodFrac).coerceAtLeast(0.05f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(StudioElevated)
    ) {
        Box(
            modifier = Modifier
                .weight(perfectFrac)
                .fillMaxHeight()
                .background(LedLime)
        )
        Box(
            modifier = Modifier
                .weight(goodFrac)
                .fillMaxHeight()
                .background(LedCyan)
        )
        Box(
            modifier = Modifier
                .weight(missFrac)
                .fillMaxHeight()
                .background(LedCoral)
        )
    }
}

@Composable
private fun JudgmentWindowStepperRow(
    label: String,
    valueMs: Int,
    accentColor: Color,
    decreaseTag: String,
    increaseTag: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioElevated)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = "±$valueMs ms",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onDecrease,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioPanel)
                    .testTag(decreaseTag)
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "$label 판정 시간 감소", tint = TextPrimary)
            }
            IconButton(
                onClick = onIncrease,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioPanel)
                    .testTag(increaseTag)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "$label 판정 시간 증가", tint = TextPrimary)
            }
        }
    }
}

@Composable
private fun ClockSpecRow(
    label: String,
    value: String,
    valueColor: Color
) {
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
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = valueColor
        )
    }
}

private fun formatSpeed(speed: Float): String {
    return if ((speed * 100f).toInt() % 10 == 0) {
        "%.1fx".format(speed)
    } else {
        "%.2fx".format(speed)
    }
}
