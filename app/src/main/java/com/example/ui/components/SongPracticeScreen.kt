package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.rhythm.DrumTrainerUiState
import com.example.rhythm.PlayDisplayMode
import com.example.songs.BuiltInPracticeSong
import com.example.songs.SongCategory
import com.example.songs.SongDifficulty
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedLime
import com.example.ui.theme.LedViolet
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SongPracticeScreen(
    uiState: DrumTrainerUiState,
    onSelectSong: (BuiltInPracticeSong) -> Unit,
    onToggleAccompaniment: () -> Unit,
    onToggleAutoPlay: () -> Unit,
    onTogglePlay: () -> Unit,
    onAdjustBpm: (Int) -> Unit,
    onToggleMetronome: () -> Unit,
    onSelectDisplayMode: (PlayDisplayMode) -> Unit,
    onOpenMidiSheet: () -> Unit,
    onOpenTimingSettings: () -> Unit,
    onPadDown: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSongPickerSheet by remember { mutableStateOf(false) }
    val selectedSong = uiState.songPractice.selectedSong

    if (uiState.displayMode == PlayDisplayMode.JP1) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Jp1CompactStatusBar(
                midiStatus = uiState.midiStatus,
                isPlaying = uiState.isPlaying,
                stats = uiState.stats,
                lastJudgment = uiState.lastJudgment,
                currentMode = uiState.displayMode,
                noteSpeed = uiState.noteSpeed,
                onTogglePlay = onTogglePlay,
                onOpenMidiSheet = onOpenMidiSheet,
                onOpenTimingSettings = onOpenTimingSettings,
                onSelectMode = onSelectDisplayMode
            )

            // Compact song bar in JP-1 mode so user can switch songs cleanly
            SongSelectorCompactRow(
                selectedSong = selectedSong,
                isAccompanimentEnabled = uiState.songPractice.isAccompanimentEnabled,
                onOpenSongPicker = { showSongPickerSheet = true },
                onToggleAccompaniment = onToggleAccompaniment,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            RhythmHighway(
                isPlaying = uiState.isPlaying,
                isCountIn = uiState.isCountIn,
                isCustomChartMode = true,
                isAutoPlayEnabled = uiState.isAutoPlayEnabled,
                chartElapsedMs = uiState.chartElapsedMs,
                chartDurationMs = uiState.chartDurationMs,
                fallingNotes = uiState.fallingNotes,
                lastJudgment = uiState.lastJudgment,
                padStates = uiState.padStates,
                isJp1Mode = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Top controls row: Song metadata strip + single compact action row
            SongTopControlsBar(
                uiState = uiState,
                selectedSong = selectedSong,
                onOpenSongPicker = { showSongPickerSheet = true },
                onToggleAccompaniment = onToggleAccompaniment,
                onOpenMidiSheet = onOpenMidiSheet,
                onOpenTimingSettings = onOpenTimingSettings,
                onSelectDisplayMode = onSelectDisplayMode
            )

            TransportBar(
                isPlaying = uiState.isPlaying,
                bpm = uiState.bpm,
                isMetronomeEnabled = uiState.isMetronomeEnabled,
                currentBeatInBar = uiState.currentBeatInBar,
                stats = uiState.stats,
                onTogglePlay = onTogglePlay,
                onAdjustBpm = onAdjustBpm,
                onToggleMetronome = onToggleMetronome
            )

            RhythmHighway(
                isPlaying = uiState.isPlaying,
                isCountIn = uiState.isCountIn,
                isCustomChartMode = true,
                isAutoPlayEnabled = uiState.isAutoPlayEnabled,
                chartElapsedMs = uiState.chartElapsedMs,
                chartDurationMs = uiState.chartDurationMs,
                fallingNotes = uiState.fallingNotes,
                lastJudgment = uiState.lastJudgment,
                padStates = uiState.padStates,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.68f)
            )

            DrumPadGrid(
                padStates = uiState.padStates,
                learningPadIndex = uiState.learningPadIndex,
                onPadDown = onPadDown,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.32f)
            )
        }
    }

    if (showSongPickerSheet) {
        PracticeSongPickerSheet(
            songs = uiState.songPractice.songs,
            selectedSong = selectedSong,
            isAccompanimentEnabled = uiState.songPractice.isAccompanimentEnabled,
            isAutoPlayEnabled = uiState.isAutoPlayEnabled,
            onSelectSong = { song ->
                onSelectSong(song)
                showSongPickerSheet = false
            },
            onToggleAccompaniment = onToggleAccompaniment,
            onToggleAutoPlay = onToggleAutoPlay,
            onDismiss = { showSongPickerSheet = false }
        )
    }
}

@Composable
private fun SongTopControlsBar(
    uiState: DrumTrainerUiState,
    selectedSong: BuiltInPracticeSong?,
    onOpenSongPicker: () -> Unit,
    onToggleAccompaniment: () -> Unit,
    onOpenMidiSheet: () -> Unit,
    onOpenTimingSettings: () -> Unit,
    onSelectDisplayMode: (PlayDisplayMode) -> Unit
) {
    val connectedDevice = uiState.midiStatus.devices.firstOrNull { it.isConnected }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 1.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Slim 1-line metadata header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val meta = if (selectedSong != null) {
                "${selectedSong.category.label} · ${selectedSong.difficulty.label} · ${selectedSong.chart.notes.size}노트"
            } else {
                "총 ${uiState.songPractice.songs.size}곡 내장"
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = LedLime,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = connectedDevice?.name?.let { "$it 연결됨" } ?: "터치 또는 MIDI 입력",
                style = MaterialTheme.typography.labelSmall,
                color = if (connectedDevice != null) LedCyan else TextSecondary,
                maxLines = 1
            )
        }

        // Single compact action row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioPanel)
                    .border(1.dp, LedLime.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenSongPicker)
                    .padding(horizontal = 7.dp, vertical = 5.dp)
                    .testTag("song_picker_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LibraryMusic,
                        contentDescription = "연습곡 선택",
                        tint = LedLime,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = selectedSong?.title ?: "곡 선택",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "곡 목록 열기",
                    tint = LedLime,
                    modifier = Modifier.size(15.dp)
                )
            }

            // Accompaniment toggle
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (uiState.songPractice.isAccompanimentEnabled) LedLime.copy(alpha = 0.14f) else StudioElevated
                    )
                    .border(
                        1.dp,
                        if (uiState.songPractice.isAccompanimentEnabled) LedLime else StudioBorder,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onToggleAccompaniment)
                    .padding(horizontal = 7.dp, vertical = 5.dp)
                    .testTag("song_accompaniment_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = "반주 켜기/끄기",
                    tint = if (uiState.songPractice.isAccompanimentEnabled) LedLime else TextMuted,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (uiState.songPractice.isAccompanimentEnabled) "반주" else "무음",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.songPractice.isAccompanimentEnabled) LedLime else TextSecondary
                )
            }

            // Speed settings
            val speedLabel = if ((uiState.noteSpeed * 100f).toInt() % 10 == 0) {
                "%.1fx".format(uiState.noteSpeed)
            } else {
                "%.2fx".format(uiState.noteSpeed)
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenTimingSettings)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("song_timing_settings_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Speed,
                    contentDescription = "속도 및 판정 설정",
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

            // USB MIDI settings
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (connectedDevice != null) LedCyan.copy(alpha = 0.14f) else StudioElevated)
                    .border(1.dp, if (connectedDevice != null) LedCyan else StudioBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenMidiSheet)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("song_midi_settings_button"),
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
                    contentDescription = "MIDI 설정",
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
                    tint = TextSecondary,
                    modifier = Modifier.size(12.dp)
                )
            }

            PlayModeToggle(
                currentMode = uiState.displayMode,
                onSelectMode = onSelectDisplayMode
            )
        }
    }
}

@Composable
private fun SongSelectorCompactRow(
    selectedSong: BuiltInPracticeSong?,
    isAccompanimentEnabled: Boolean,
    onOpenSongPicker: () -> Unit,
    onToggleAccompaniment: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .background(StudioPanel)
                .border(1.dp, LedLime.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenSongPicker)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("jp1_song_picker_button"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedSong?.let { "${it.title} (${it.difficulty.label})" } ?: "연습곡 선택",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "연습곡 선택",
                tint = LedLime,
                modifier = Modifier.size(15.dp)
            )
        }

        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .background(if (isAccompanimentEnabled) LedLime.copy(alpha = 0.14f) else StudioElevated)
                .border(1.dp, if (isAccompanimentEnabled) LedLime else StudioBorder, RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleAccompaniment)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isAccompanimentEnabled) "반주 ON" else "반주 OFF",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isAccompanimentEnabled) LedLime else TextSecondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PracticeSongPickerSheet(
    songs: List<BuiltInPracticeSong>,
    selectedSong: BuiltInPracticeSong?,
    isAccompanimentEnabled: Boolean,
    isAutoPlayEnabled: Boolean,
    onSelectSong: (BuiltInPracticeSong) -> Unit,
    onToggleAccompaniment: () -> Unit,
    onToggleAutoPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val grouped = remember(songs) { SongCategory.entries.map { cat -> cat to songs.filter { it.category == cat } } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioPanel,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "일반 연습곡 선택 (내장 ${songs.size}곡)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "저작권 걱정 없는 내장 신디사이저/드럼 연습곡을 골라 연주하세요.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioElevated)
                        .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "반주 동시 재생",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                    Switch(
                        checked = isAccompanimentEnabled,
                        onCheckedChange = { onToggleAccompaniment() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioObsidian,
                            checkedTrackColor = LedLime
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioElevated)
                        .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "자동 연주",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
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

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                grouped.forEach { (category, catSongs) ->
                    item(key = "header_${category.name}") {
                        Text(
                            text = "${category.label} (${catSongs.size}곡)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = LedAmber,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }
                    items(catSongs, key = { it.id }) { song ->
                        val isSelected = song.id == selectedSong?.id
                        val diffColor = when (song.difficulty) {
                            SongDifficulty.BEGINNER -> LedLime
                            SongDifficulty.INTERMEDIATE -> LedCyan
                            SongDifficulty.ADVANCED -> LedViolet
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) LedLime.copy(alpha = 0.14f) else StudioElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) LedLime else StudioBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectSong(song) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("practice_song_item_${song.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${song.subtitle} · BPM ${song.bpm} · ${song.chart.notes.size}노트",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.size(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(diffColor.copy(alpha = 0.18f))
                                        .border(1.dp, diffColor, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = song.difficulty.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = diffColor
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "선택된 곡",
                                        tint = LedLime,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
