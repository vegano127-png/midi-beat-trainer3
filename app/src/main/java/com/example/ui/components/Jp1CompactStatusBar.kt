package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.midi.MidiStatus
import com.example.rhythm.JudgmentFeedback
import com.example.rhythm.JudgmentType
import com.example.rhythm.PlayDisplayMode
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
fun Jp1CompactStatusBar(
    midiStatus: MidiStatus,
    isPlaying: Boolean,
    stats: ScoreStats,
    lastJudgment: JudgmentFeedback?,
    currentMode: PlayDisplayMode,
    noteSpeed: Float,
    onTogglePlay: () -> Unit,
    onOpenMidiSheet: () -> Unit,
    onOpenTimingSettings: () -> Unit,
    onSelectMode: (PlayDisplayMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val connectedDevice = midiStatus.devices.firstOrNull { it.isConnected }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(StudioPanel)
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("jp1_compact_status_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Play/Stop + MIDI Connection Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isPlaying) LedCoral else LedAmber)
                    .clickable(onClick = onTogglePlay)
                    .testTag("jp1_play_stop_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.cd_stop_trainer else R.string.cd_start_trainer
                    ),
                    tint = StudioObsidian,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (connectedDevice != null) LedCyan.copy(alpha = 0.12f) else StudioElevated)
                    .border(
                        1.dp,
                        if (connectedDevice != null) LedCyan else StudioBorder,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onOpenMidiSheet)
                    .padding(horizontal = 7.dp, vertical = 6.dp)
                    .testTag("jp1_midi_status_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (connectedDevice != null) LedLime else TextMuted)
                )
                Icon(
                    imageVector = Icons.Filled.Usb,
                    contentDescription = stringResource(R.string.cd_midi_device_status),
                    tint = if (connectedDevice != null) LedCyan else TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = connectedDevice?.name ?: stringResource(R.string.action_midi_settings),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = if (connectedDevice != null) LedCyan else TextSecondary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        // Center: Score + Judgment
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.testTag("jp1_score_status")
        ) {
            Text(
                text = "${stats.score}",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )
            if (stats.combo > 0) {
                Text(
                    text = "${stats.combo}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = LedAmber
                )
            }
            if (lastJudgment != null) {
                val jColor = when (lastJudgment.type) {
                    JudgmentType.PERFECT -> LedLime
                    JudgmentType.GOOD -> LedCyan
                    JudgmentType.MISS -> LedCoral
                }
                Text(
                    text = lastJudgment.type.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = jColor
                )
            }
        }

        // Right: Speed/Timing Chip + Mode Switcher (Phone | JP-1)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val speedLabel = if ((noteSpeed * 100f).toInt() % 10 == 0) {
                "%.1fx".format(noteSpeed)
            } else {
                "%.2fx".format(noteSpeed)
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenTimingSettings)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("jp1_timing_settings_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Speed,
                    contentDescription = stringResource(R.string.cd_open_timing_settings),
                    tint = LedCyan,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = speedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            PlayModeToggle(
                currentMode = currentMode,
                onSelectMode = onSelectMode
            )
        }
    }
}
