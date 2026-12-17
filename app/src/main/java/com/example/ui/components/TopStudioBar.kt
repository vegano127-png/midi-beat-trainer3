package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.midi.MidiMessageParser
import com.example.midi.MidiStatus
import com.example.rhythm.CustomChart
import com.example.rhythm.DrumPattern
import com.example.rhythm.PlayDisplayMode
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedLime
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TopStudioBar(
    midiStatus: MidiStatus,
    selectedPattern: DrumPattern,
    availablePatterns: List<DrumPattern>,
    isCustomChartMode: Boolean,
    customChart: CustomChart?,
    customAudioStatus: CustomAudioLoadStatus,
    displayMode: PlayDisplayMode,
    noteSpeed: Float,
    onSelectDisplayMode: (PlayDisplayMode) -> Unit,
    onSelectPattern: (DrumPattern) -> Unit,
    onOpenMidiSheet: () -> Unit,
    onOpenChartSheet: () -> Unit,
    onOpenTimingSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var patternMenuExpanded by remember { mutableStateOf(false) }

    val connectedDevice = midiStatus.devices.firstOrNull { it.isConnected }
    val lastEvent = midiStatus.lastNoteEvent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 1.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Ultra-slim header + MIDI telemetry line (~16dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val telemetryText = if (lastEvent != null) {
                val noteLabel = MidiMessageParser.noteName(lastEvent.note)
                "MIDI · $noteLabel (${lastEvent.note}) · ${lastEvent.velocity}"
            } else if (connectedDevice != null) {
                "${connectedDevice.name} 연결됨"
            } else {
                stringResource(R.string.midi_touch_fallback_hint)
            }
            Text(
                text = telemetryText,
                style = MaterialTheme.typography.labelSmall,
                color = if (lastEvent != null) LedCyan else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Single compact action row: Pattern + Chart + Speed + MIDI + Phone/JP-1 toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioPanel)
                        .border(
                            1.dp,
                            if (isCustomChartMode) LedCyan.copy(alpha = 0.7f) else StudioBorder,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            if (isCustomChartMode) {
                                onOpenChartSheet()
                            } else {
                                patternMenuExpanded = true
                            }
                        }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                        .testTag("pattern_selector_button"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val titleText = if (isCustomChartMode && customChart != null) {
                        customChart.name
                    } else {
                        selectedPattern.name
                    }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isCustomChartMode) LedCyan else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_select_pattern),
                        tint = TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                DropdownMenu(
                    expanded = patternMenuExpanded,
                    onDismissRequest = { patternMenuExpanded = false },
                    modifier = Modifier.background(StudioElevated)
                ) {
                    availablePatterns.forEach { pattern ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = pattern.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (!isCustomChartMode && pattern.id == selectedPattern.id) LedAmber else TextPrimary
                                    )
                                    Text(
                                        text = pattern.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            },
                            onClick = {
                                patternMenuExpanded = false
                                onSelectPattern(pattern)
                            }
                        )
                    }
                }
            }

            // Custom Chart & Audio Folder Loader Button
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isCustomChartMode) LedCyan.copy(alpha = 0.14f) else StudioElevated)
                    .border(
                        1.dp,
                        if (isCustomChartMode) LedCyan else StudioBorder,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onOpenChartSheet)
                    .padding(horizontal = 7.dp, vertical = 5.dp)
                    .testTag("open_chart_loader_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderOpen,
                    contentDescription = stringResource(R.string.cd_load_custom_chart),
                    tint = if (isCustomChartMode) LedCyan else LedAmber,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isCustomChartMode && customAudioStatus.loadedCount > 0) {
                        "${customAudioStatus.loadedCount}"
                    } else {
                        stringResource(R.string.action_load_chart_short)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    maxLines = 1
                )
            }

            // Speed / Timing settings chip
            val speedLabel = if ((noteSpeed * 100f).toInt() % 10 == 0) {
                "%.1fx".format(noteSpeed)
            } else {
                "%.2fx".format(noteSpeed)
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenTimingSettings)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("open_timing_settings_button"),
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
                    color = TextPrimary,
                    maxLines = 1
                )
            }

            // Explicit USB MIDI & Knob Mapping Settings Button
            val midiBorder = if (connectedDevice != null) LedCyan else StudioBorder
            val midiBg = if (connectedDevice != null) LedCyan.copy(alpha = 0.14f) else StudioElevated
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(midiBg)
                    .border(1.dp, midiBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenMidiSheet)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("midi_status_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (connectedDevice != null) LedLime else TextMuted)
                )
                Icon(
                    imageVector = Icons.Filled.Usb,
                    contentDescription = stringResource(R.string.cd_midi_device_status),
                    tint = if (connectedDevice != null) LedCyan else LedAmber,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = connectedDevice?.name?.take(6) ?: "MIDI",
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

            PlayModeToggle(
                currentMode = displayMode,
                onSelectMode = onSelectDisplayMode
            )
        }
    }
}
