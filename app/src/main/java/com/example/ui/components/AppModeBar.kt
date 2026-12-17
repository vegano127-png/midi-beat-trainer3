package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.rhythm.AppPracticeMode
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedLime
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextSecondary

@Composable
fun AppModeBar(
    currentMode: AppPracticeMode,
    onSelectMode: (AppPracticeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(StudioPanel)
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .padding(2.dp)
            .testTag("app_mode_bar"),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppPracticeMode.entries.forEach { mode ->
            val selected = mode == currentMode
            val accent = when (mode) {
                AppPracticeMode.DRUM_PRACTICE -> LedAmber
                AppPracticeMode.MIDI_LEARNING -> LedCyan
                AppPracticeMode.SONG_PRACTICE -> LedLime
            }
            val icon = when (mode) {
                AppPracticeMode.DRUM_PRACTICE -> Icons.Filled.GraphicEq
                AppPracticeMode.MIDI_LEARNING -> Icons.Filled.Tune
                AppPracticeMode.SONG_PRACTICE -> Icons.Filled.LibraryMusic
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) accent else StudioElevated)
                    .clickable { onSelectMode(mode) }
                    .padding(horizontal = 4.dp, vertical = 5.dp)
                    .testTag("app_mode_${mode.name.lowercase()}"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = mode.label,
                    tint = if (selected) StudioObsidian else accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = " ${mode.label}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) StudioObsidian else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
