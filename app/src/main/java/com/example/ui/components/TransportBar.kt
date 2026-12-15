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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.rhythm.ScoreStats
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

@Composable
fun TransportBar(
    isPlaying: Boolean,
    bpm: Int,
    isMetronomeEnabled: Boolean,
    currentBeatInBar: Int,
    stats: ScoreStats,
    onTogglePlay: () -> Unit,
    onAdjustBpm: (Int) -> Unit,
    onToggleMetronome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioPanel)
                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Play / Stop Button
            val playColor = if (isPlaying) LedCoral else LedAmber
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(playColor)
                    .clickable(onClick = onTogglePlay)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("play_stop_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.cd_stop_trainer else R.string.cd_start_trainer
                    ),
                    tint = StudioObsidian,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(if (isPlaying) R.string.action_stop else R.string.action_play),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioObsidian
                )
            }

            // BPM Stepper Cluster
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { onAdjustBpm(-5) },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioElevated)
                        .testTag("bpm_decrease_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = stringResource(R.string.cd_decrease_bpm),
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = "$bpm",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        modifier = Modifier.testTag("bpm_value_text")
                    )
                    Text(
                        text = stringResource(R.string.label_bpm),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                IconButton(
                    onClick = { onAdjustBpm(5) },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioElevated)
                        .testTag("bpm_increase_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_increase_bpm),
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Metronome Toggle + 4-Beat LED Strip
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isMetronomeEnabled) LedCyan.copy(alpha = 0.12f) else StudioElevated)
                    .border(
                        1.dp,
                        if (isMetronomeEnabled) LedCyan.copy(alpha = 0.6f) else StudioBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable(onClick = onToggleMetronome)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("metronome_toggle_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isMetronomeEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                        contentDescription = stringResource(R.string.cd_toggle_metronome),
                        tint = if (isMetronomeEnabled) LedCyan else TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.label_click),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMetronomeEnabled) LedCyan else TextMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (beat in 0..3) {
                        val isActive = isPlaying && currentBeatInBar == beat
                        val dotColor = when {
                            isActive && beat == 0 -> LedAmber
                            isActive -> LedCyan
                            else -> StudioBorder
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }

        // Telemetry row: Score, Combo, Accuracy
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryStatChip(
                label = stringResource(R.string.label_score),
                value = "${stats.score}",
                valueColor = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            TelemetryStatChip(
                label = stringResource(R.string.label_combo),
                value = "${stats.combo}x",
                valueColor = if (stats.combo >= 4) LedLime else LedAmber,
                modifier = Modifier.weight(1f)
            )
            TelemetryStatChip(
                label = stringResource(R.string.label_accuracy),
                value = "${stats.accuracyPercent}%",
                valueColor = LedCyan,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TelemetryStatChip(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(StudioPanel)
            .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor
        )
    }
}
