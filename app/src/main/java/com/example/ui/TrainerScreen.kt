package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rhythm.AppPracticeMode
import com.example.rhythm.PlayDisplayMode
import com.example.ui.components.AppModeBar
import com.example.ui.components.CustomChartSheet
import com.example.ui.components.DrumPadGrid
import com.example.ui.components.Jp1CompactStatusBar
import com.example.ui.components.MidiDeviceSheet
import com.example.ui.components.MidiLearningScreen
import com.example.ui.components.RhythmHighway
import com.example.ui.components.SongPracticeScreen
import com.example.ui.components.TopStudioBar
import com.example.ui.components.TrainerSettingsSheet
import com.example.ui.components.TransportBar
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedLime
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextPrimary

@Composable
fun TrainerScreen(
    viewModel: TrainerViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showMidiSheet by remember { mutableStateOf(false) }
    var showChartSheet by remember { mutableStateOf(false) }
    var showTimingSettingsSheet by remember { mutableStateOf(false) }
    var pendingAutoLoadChart by remember { mutableStateOf(true) }

    BackHandler(enabled = uiState.appMode != AppPracticeMode.DRUM_PRACTICE) {
        viewModel.setAppMode(AppPracticeMode.DRUM_PRACTICE)
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.onChartFolderSelected(uri, autoLoadChart = pendingAutoLoadChart)
        }
    }

    val jsonFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onChartFileSelected(uri)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioObsidian)
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AppModeBar(
                    currentMode = uiState.appMode,
                    onSelectMode = viewModel::setAppMode
                )

                when (uiState.appMode) {
                    AppPracticeMode.MIDI_LEARNING -> {
                        MidiLearningScreen(
                            learnState = uiState.midiLearning,
                            midiStatus = uiState.midiStatus,
                            padStates = uiState.padStates,
                            learningPadIndex = uiState.learningPadIndex,
                            onSelectSubTab = viewModel::setMidiLearnSubTab,
                            onOpenMidiSheet = { showMidiSheet = true },
                            onPadDown = { padIndex -> viewModel.onPadPressed(padIndex) },
                            onStartCcLearn = viewModel::startCcLearn,
                            onAdjustBindingCcNumber = viewModel::adjustBindingCcNumber,
                            onSetCcParamValue = viewModel::setCcParamValue,
                            onResetCcMappings = viewModel::resetCcMappings,
                            onSelectDifficulty = viewModel::selectMissionDifficulty,
                            onSelectMission = viewModel::selectMission,
                            onToggleMissionRunning = viewModel::toggleMissionRunning,
                            onNextMission = viewModel::selectNextMission,
                            onAdjustMissionBpm = viewModel::adjustMissionBpm,
                            onToggleMissionMetronome = viewModel::toggleMissionMetronome,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }

                    AppPracticeMode.SONG_PRACTICE -> {
                        SongPracticeScreen(
                            uiState = uiState,
                            onSelectSong = viewModel::selectPracticeSong,
                            onToggleAccompaniment = viewModel::toggleSongAccompaniment,
                            onToggleAutoPlay = viewModel::toggleAutoPlay,
                            onTogglePlay = viewModel::togglePlayback,
                            onAdjustBpm = viewModel::adjustBpm,
                            onToggleMetronome = viewModel::toggleMetronome,
                            onSelectDisplayMode = viewModel::setDisplayMode,
                            onOpenMidiSheet = { showMidiSheet = true },
                            onOpenTimingSettings = { showTimingSettingsSheet = true },
                            onPadDown = { padIndex -> viewModel.onPadPressed(padIndex) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }

                    AppPracticeMode.DRUM_PRACTICE -> {
                        if (uiState.displayMode == PlayDisplayMode.JP1) {
                            // JP-1 Mode: Compact status strip + nearly full-screen falling note highway
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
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
                                    onTogglePlay = viewModel::togglePlayback,
                                    onOpenMidiSheet = { showMidiSheet = true },
                                    onOpenTimingSettings = { showTimingSettingsSheet = true },
                                    onSelectMode = viewModel::setDisplayMode
                                )

                                RhythmHighway(
                                    isPlaying = uiState.isPlaying,
                                    isCountIn = uiState.isCountIn,
                                    isCustomChartMode = uiState.isCustomChartMode,
                                    isAutoPlayEnabled = uiState.isAutoPlayEnabled,
                                    chartElapsedMs = uiState.chartElapsedMs,
                                    chartDurationMs = uiState.chartDurationMs,
                                    fallingNotes = uiState.fallingNotes,
                                    lastJudgment = uiState.lastJudgment,
                                    padStates = uiState.padStates,
                                    hasBgmNotes = uiState.customChart?.bgmNotes?.isNotEmpty() == true,
                                    isBgaEnabled = uiState.isBgaEnabled,
                                    bgaBrightness = uiState.bgaBrightness,
                                    activeBgaImages = uiState.activeBgaImages,
                                    activeBgaVideoPath = uiState.activeBgaVideoPath,
                                    isJp1Mode = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                            }
                        } else {
                        // Phone Mode: Tall falling note highway + compact 16-pad grid at bottom
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            val isWideLandscape = maxWidth >= 680.dp && maxWidth > maxHeight

                            if (isWideLandscape) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .fillMaxHeight(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TopStudioBar(
                                            midiStatus = uiState.midiStatus,
                                            selectedPattern = uiState.selectedPattern,
                                            availablePatterns = uiState.availablePatterns,
                                            isCustomChartMode = uiState.isCustomChartMode,
                                            customChart = uiState.customChart,
                                            customAudioStatus = uiState.customAudioStatus,
                                            displayMode = uiState.displayMode,
                                            noteSpeed = uiState.noteSpeed,
                                            onSelectDisplayMode = viewModel::setDisplayMode,
                                            onSelectPattern = viewModel::selectPattern,
                                            onOpenMidiSheet = { showMidiSheet = true },
                                            onOpenChartSheet = { showChartSheet = true },
                                            onOpenTimingSettings = { showTimingSettingsSheet = true }
                                        )
                                        TransportBar(
                                            isPlaying = uiState.isPlaying,
                                            bpm = uiState.bpm,
                                            isMetronomeEnabled = uiState.isMetronomeEnabled,
                                            currentBeatInBar = uiState.currentBeatInBar,
                                            stats = uiState.stats,
                                            onTogglePlay = viewModel::togglePlayback,
                                            onAdjustBpm = viewModel::adjustBpm,
                                            onToggleMetronome = viewModel::toggleMetronome
                                        )
                                        RhythmHighway(
                                            isPlaying = uiState.isPlaying,
                                            isCountIn = uiState.isCountIn,
                                            isCustomChartMode = uiState.isCustomChartMode,
                                            isAutoPlayEnabled = uiState.isAutoPlayEnabled,
                                            chartElapsedMs = uiState.chartElapsedMs,
                                            chartDurationMs = uiState.chartDurationMs,
                                            fallingNotes = uiState.fallingNotes,
                                            lastJudgment = uiState.lastJudgment,
                                            padStates = uiState.padStates,
                                            hasBgmNotes = uiState.customChart?.bgmNotes?.isNotEmpty() == true,
                                            isBgaEnabled = uiState.isBgaEnabled,
                                            bgaBrightness = uiState.bgaBrightness,
                                            activeBgaImages = uiState.activeBgaImages,
                                            activeBgaVideoPath = uiState.activeBgaVideoPath,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(bottom = 6.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(0.75f)
                                            .fillMaxHeight()
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        DrumPadGrid(
                                            padStates = uiState.padStates,
                                            learningPadIndex = uiState.learningPadIndex,
                                            onPadDown = { padIndex -> viewModel.onPadPressed(padIndex) },
                                            compact = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 680.dp)
                                        .padding(bottom = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    TopStudioBar(
                                        midiStatus = uiState.midiStatus,
                                        selectedPattern = uiState.selectedPattern,
                                        availablePatterns = uiState.availablePatterns,
                                        isCustomChartMode = uiState.isCustomChartMode,
                                        customChart = uiState.customChart,
                                        customAudioStatus = uiState.customAudioStatus,
                                        displayMode = uiState.displayMode,
                                        noteSpeed = uiState.noteSpeed,
                                        onSelectDisplayMode = viewModel::setDisplayMode,
                                        onSelectPattern = viewModel::selectPattern,
                                        onOpenMidiSheet = { showMidiSheet = true },
                                        onOpenChartSheet = { showChartSheet = true },
                                        onOpenTimingSettings = { showTimingSettingsSheet = true }
                                    )

                                    TransportBar(
                                        isPlaying = uiState.isPlaying,
                                        bpm = uiState.bpm,
                                        isMetronomeEnabled = uiState.isMetronomeEnabled,
                                        currentBeatInBar = uiState.currentBeatInBar,
                                        stats = uiState.stats,
                                        onTogglePlay = viewModel::togglePlayback,
                                        onAdjustBpm = viewModel::adjustBpm,
                                        onToggleMetronome = viewModel::toggleMetronome
                                    )

                                    RhythmHighway(
                                        isPlaying = uiState.isPlaying,
                                        isCountIn = uiState.isCountIn,
                                        isCustomChartMode = uiState.isCustomChartMode,
                                        isAutoPlayEnabled = uiState.isAutoPlayEnabled,
                                        chartElapsedMs = uiState.chartElapsedMs,
                                        chartDurationMs = uiState.chartDurationMs,
                                        fallingNotes = uiState.fallingNotes,
                                        lastJudgment = uiState.lastJudgment,
                                        padStates = uiState.padStates,
                                        hasBgmNotes = uiState.customChart?.bgmNotes?.isNotEmpty() == true,
                                        isBgaEnabled = uiState.isBgaEnabled,
                                        bgaBrightness = uiState.bgaBrightness,
                                        activeBgaImages = uiState.activeBgaImages,
                                        activeBgaVideoPath = uiState.activeBgaVideoPath,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(0.68f)
                                    )

                                    DrumPadGrid(
                                        padStates = uiState.padStates,
                                        learningPadIndex = uiState.learningPadIndex,
                                        onPadDown = { padIndex -> viewModel.onPadPressed(padIndex) },
                                        compact = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(0.32f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
            }

            // Live real-time knob feedback pill when turning any mapped JP-1 knob
            uiState.midiLearning.liveKnobFeedback?.let { knobHud ->
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 50.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(StudioPanel.copy(alpha = 0.95f))
                        .border(1.2.dp, LedCyan, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("live_knob_feedback_pill"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = LedCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${knobHud.knobLabel} · ${knobHud.functionLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "${knobHud.formattedValue} (${knobHud.rawValue}/127)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = LedLime
                    )
                }
            }
        }
    }

    if (showMidiSheet) {
        MidiDeviceSheet(
            midiStatus = uiState.midiStatus,
            selectedPreset = uiState.selectedPreset,
            padStates = uiState.padStates,
            learningPadIndex = uiState.learningPadIndex,
            isHardwareLedEnabled = uiState.isHardwareLedEnabled,
            ledMode = uiState.ledMode,
            ledChannel = uiState.ledChannel,
            testLedPadIndex = uiState.testLedPadIndex,
            testLedColor = uiState.testLedColor,
            knobMappings = uiState.midiLearning.knobMappings,
            learningKnobIndex = uiState.midiLearning.learningKnobIndex,
            lastCcEvent = uiState.midiLearning.lastCcEvent,
            onSelectPreset = viewModel::selectMidiPreset,
            onStartMidiLearn = viewModel::startMidiLearn,
            onToggleHardwareLed = viewModel::toggleHardwareLedEnabled,
            onSelectLedMode = viewModel::setLedMode,
            onAdjustLedChannel = viewModel::adjustLedChannel,
            onSelectTestLedPad = viewModel::selectTestLedPad,
            onSelectTestLedColor = viewModel::selectTestLedColor,
            onSendTestLed = viewModel::sendTestPadColor,
            onTestAllPadColors = viewModel::testAllPadColors,
            onClearAllLeds = viewModel::clearAllHardwareLeds,
            onStartKnobLearn = viewModel::startKnobLearn,
            onAdjustKnobCc = viewModel::adjustKnobCcNumber,
            onSelectKnobFunction = viewModel::setKnobFunction,
            onSetKnobValue = viewModel::setKnobValue,
            onResetKnobMappings = viewModel::resetKnobMappings,
            onRefreshDevices = viewModel::refreshMidiDevices,
            onDismiss = {
                viewModel.startMidiLearn(null)
                viewModel.startKnobLearn(null)
                showMidiSheet = false
            }
        )
    }

    if (showChartSheet) {
        CustomChartSheet(
            isCustomChartMode = uiState.isCustomChartMode,
            customChart = uiState.customChart,
            customFolderName = uiState.customFolderName,
            savedChartFolderUri = uiState.savedChartFolderUri,
            scannedCharts = uiState.scannedCharts,
            selectedScannedChartUri = uiState.selectedScannedChartUri,
            isScanningFolder = uiState.isScanningFolder,
            folderScanMessage = uiState.folderScanMessage,
            customAudioStatus = uiState.customAudioStatus,
            customChartError = uiState.customChartError,
            chartImportFeedback = uiState.chartImportFeedback,
            isAutoPlayEnabled = uiState.isAutoPlayEnabled,
            onSetOrChangeSongFolder = {
                pendingAutoLoadChart = true
                folderPickerLauncher.launch(null)
            },
            onRescanSongFolder = viewModel::rescanSavedFolder,
            onSelectScannedChart = { entry ->
                viewModel.selectScannedChart(entry, autoStartPlayback = true)
            },
            onPickChartFile = {
                jsonFilePickerLauncher.launch(arrayOf("*/*"))
            },
            onPickAudioFolder = {
                pendingAutoLoadChart = false
                folderPickerLauncher.launch(null)
            },
            onToggleAutoPlay = viewModel::toggleAutoPlay,
            onSwitchToBuiltIn = viewModel::clearCustomChartMode,
            onDismiss = { showChartSheet = false }
        )
    }

    if (showTimingSettingsSheet) {
        TrainerSettingsSheet(
            noteSpeed = uiState.noteSpeed,
            lookaheadMs = uiState.lookaheadMs,
            judgmentWindows = uiState.judgmentWindows,
            audioClockStatus = uiState.audioClockStatus,
            isBgaEnabled = uiState.isBgaEnabled,
            bgaBrightness = uiState.bgaBrightness,
            onSetNoteSpeed = viewModel::setNoteSpeed,
            onAdjustNoteSpeed = viewModel::adjustNoteSpeed,
            onSetBgaEnabled = viewModel::setBgaEnabled,
            onSetBgaBrightness = viewModel::setBgaBrightness,
            onAdjustBgaBrightness = viewModel::adjustBgaBrightness,
            onApplyJudgmentPreset = viewModel::applyJudgmentPreset,
            onAdjustPerfectWindow = viewModel::adjustPerfectWindow,
            onAdjustGoodWindow = viewModel::adjustGoodWindow,
            onAdjustMissWindow = viewModel::adjustMissWindow,
            onTestAudioClick = viewModel::playClockTestClick,
            onDismiss = { showTimingSettingsSheet = false }
        )
    }
}
