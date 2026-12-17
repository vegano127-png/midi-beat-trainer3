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
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioPanel)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Play / Stop Button
            val playColor = if (isPlaying) LedCoral else LedAmber
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(playColor)
                    .clickable(onClick = onTogglePlay)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("play_stop_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.cd_stop_trainer else R.string.cd_start_trainer
                    ),
                    tint = StudioObsidian,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = stringResource(if (isPlaying) R.string.action_stop else R.string.action_play),
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioObsidian
                )
            }

            // BPM Stepper Cluster (48dp IconButtons wrapping compact visual boxes)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { onAdjustBpm(-5) },
                    modifier = Modifier.testTag("bpm_decrease_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(StudioElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = stringResource(R.string.cd_decrease_bpm),
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 2.dp)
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
                    modifier = Modifier.testTag("bpm_increase_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(StudioElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_increase_bpm),
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Inline Metronome Toggle + 4-Beat LED Strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isMetronomeEnabled) LedCyan.copy(alpha = 0.12f) else StudioElevated)
                    .border(
                        1.dp,
                        if (isMetronomeEnabled) LedCyan.copy(alpha = 0.6f) else StudioBorder,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onToggleMetronome)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("metronome_toggle_button")
            ) {
                Icon(
                    imageVector = if (isMetronomeEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                    contentDescription = stringResource(R.string.cd_toggle_metronome),
                    tint = if (isMetronomeEnabled) LedCyan else TextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.label_click),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMetronomeEnabled) LedCyan else TextMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (beat in 0..3) {
                        val isActive = isPlaying && currentBeatInBar == beat
                        val dotColor = when {
                            isActive && beat == 0 -> LedAmber
                            isActive -> LedCyan
                            else -> StudioBorder
                        }
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }

        // Ultra-compact Telemetry Ribbon: Score · Combo · Accuracy
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(StudioPanel)
                .border(1.dp, StudioBorder.copy(alpha = 0.6f), RoundedCornerShape(7.dp))
                .padding(horizontal = 10.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactTelemetryItem(
                label = stringResource(R.string.label_score),
                value = "${stats.score}",
                valueColor = TextPrimary
            )
            CompactTelemetryItem(
                label = stringResource(R.string.label_combo),
                value = "${stats.combo}x",
                valueColor = if (stats.combo >= 4) LedLime else LedAmber
            )
            CompactTelemetryItem(
                label = stringResource(R.string.label_accuracy),
                value = "${stats.accuracyPercent}%",
                valueColor = LedCyan
            )
        }
    }
}

@Composable
private fun CompactTelemetryItem(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor
        )
    }
}
