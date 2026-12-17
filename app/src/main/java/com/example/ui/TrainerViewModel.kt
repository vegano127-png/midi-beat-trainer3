package com.example.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.learning.CcTargetParam
import com.example.learning.KnobFunction
import com.example.learning.KnobMappingSlot
import com.example.learning.KnobMappingStorage
import com.example.learning.LiveKnobFeedback
import com.example.learning.MidiLearnSubTab
import com.example.learning.MidiLearningMissions
import com.example.learning.MidiMission
import com.example.learning.MissionDifficulty
import com.example.learning.MissionJudgeEngine
import com.example.learning.defaultKnobMappings
import com.example.midi.MidiControlChangeEvent
import com.example.midi.MidiInputSource
import com.example.midi.MidiLedMessageEncoder
import com.example.midi.MidiLedMode
import com.example.midi.MidiNoteEvent
import com.example.midi.PadLedColor
import com.example.rhythm.ActiveFallingNote
import com.example.rhythm.AppPracticeMode
import com.example.rhythm.BgaMediaType
import com.example.rhythm.BmsDtxParser
import com.example.rhythm.ChartImportFeedback
import com.example.rhythm.ChartLibraryStorage
import com.example.rhythm.CustomChart
import com.example.rhythm.DrumPadCatalog
import com.example.rhythm.DrumPattern
import com.example.rhythm.DrumTrainerUiState
import com.example.rhythm.ImportedChartOutcome
import com.example.rhythm.IndexedAudioFolder
import com.example.rhythm.JudgmentFeedback
import com.example.rhythm.JudgmentPreset
import com.example.rhythm.JudgmentType
import com.example.rhythm.JudgmentWindows
import com.example.rhythm.MidiMapPreset
import com.example.rhythm.PadVisualState
import com.example.rhythm.ParsedChartResult
import com.example.rhythm.PlayDisplayMode
import com.example.rhythm.RhythmJudgeEngine
import com.example.rhythm.SafChartRepository
import com.example.rhythm.ScannedChartEntry
import com.example.rhythm.ScannedLibraryData
import com.example.songs.BuiltInPracticeSong
import com.example.songs.BuiltInPracticeSongs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

class TrainerViewModel(
    private val midiInput: MidiInputSource,
    private val soundEngine: SoundEngine,
    private val chartRepository: SafChartRepository? = null,
    private val chartLibraryStorage: ChartLibraryStorage? = null,
    private val knobMappingStorage: KnobMappingStorage? = null,
    private val judgeEngine: RhythmJudgeEngine = RhythmJudgeEngine(),
    private val nanoTimeProvider: () -> Long = { System.nanoTime() }
) : ViewModel() {

    private var padNoteMap: MutableMap<Int, Int> =
        DrumPadCatalog.defaultNoteMap(MidiMapPreset.MPC_STANDARD).toMutableMap()

    private data class PadHighlightEntry(
        val intensity: Float,
        val judgmentType: JudgmentType? = null,
        val combo: Int = 0,
        val burstId: Long = 0L
    )

    // padIndex -> visual highlight & judgment burst state (on-screen pad flash)
    private val activePadHighlights = mutableMapOf<Int, PadHighlightEntry>()
    private val padDecayJobs = mutableMapOf<Int, Job>()
    private var nextPadBurstId: Long = 1L

    // Hardware JP-1 RGB LED state tracking to avoid redundant MIDI output traffic
    private val currentHardwareLedColors = Array(16) { PadLedColor.OFF }
    private val padLedHoldOffUntilNano = LongArray(16)
    private val ledBlinkJobs = mutableMapOf<Int, Job>()
    private var hardwareDeviceConnectedWithOutput: Boolean = false

    // Synchronized Audio Clock anchors
    private var segmentStartAudioNs: Long = 0L
    private var segmentStartBeat: Double = -4.0
    private var nextMetronomeBeatToSchedule: Int = -4
    private var chartZeroAudioNs: Long = 0L

    private var currentBeat: Double = -4.0
    private var lastWholeBeat: Int = -5
    private var currentTimeMs: Double = -CUSTOM_COUNT_IN_MS.toDouble()
    private var playbackJob: Job? = null

    private var indexedAudioFolder: IndexedAudioFolder? = null

    // Saved Drum Practice mode chart state so Song Practice does not overwrite user charts
    private var drumPracticeCustomChart: CustomChart? = null
    private var drumPracticeUseCustomChart: Boolean = false
    private var drumPracticeFolderPath: String = ""

    // MIDI Learning Mode mission engine & clock
    private val missionJudge = MissionJudgeEngine()
    private var missionJob: Job? = null
    private var knobFeedbackClearJob: Job? = null
    private var missionStartAudioNs: Long = 0L
    private var nextMissionMetronomeBeat: Int = 0
    private var lastMissionWholeBeat: Int = -1

    // Backing track cursor for Song Practice Mode & BGM cursor for BMS/DTX channel 01
    private var nextBackingNoteIndex: Int = 0
    private var nextBgmNoteIndex: Int = 0

    // Staged BGA images & video files keyed by normalized chart media path
    private val bgaBitmapsByKey = mutableMapOf<String, ImageBitmap>()
    private val bgaFilesByKey = mutableMapOf<String, File>()

    private val _uiState = MutableStateFlow(
        DrumTrainerUiState(
            padStates = buildPadStates(emptyList())
        )
    )
    val uiState: StateFlow<DrumTrainerUiState> = _uiState.asStateFlow()

    init {
        midiInput.start()
        applyAllCcDspToSoundEngine()
        restoreSavedKnobMappings()

        // Preload built-in first song sounds asynchronously so Song Practice starts instantly
        BuiltInPracticeSongs.all.firstOrNull()?.let { firstSong ->
            soundEngine.preloadBuiltInSounds(firstSong.allSoundKeys)
        }

        viewModelScope.launch {
            midiInput.status.collect { status ->
                val isReadyOut = status.devices.any { it.isConnected && it.isOutputReady }
                val shouldSyncNow = !hardwareDeviceConnectedWithOutput && isReadyOut && _uiState.value.isHardwareLedEnabled
                hardwareDeviceConnectedWithOutput = isReadyOut
                _uiState.update { it.copy(midiStatus = status) }
                if (shouldSyncNow) {
                    syncAllPadBaseColors(force = true)
                }
            }
        }

        viewModelScope.launch {
            soundEngine.isReady.collect { ready ->
                _uiState.update { it.copy(isAudioReady = ready) }
            }
        }

        viewModelScope.launch {
            soundEngine.customAudioStatus.collect { audioStatus ->
                _uiState.update { it.copy(customAudioStatus = audioStatus) }
            }
        }

        viewModelScope.launch {
            soundEngine.audioClockStatus.collect { clockStatus ->
                _uiState.update { it.copy(audioClockStatus = clockStatus) }
            }
        }

        viewModelScope.launch {
            midiInput.noteEvents.collect { event ->
                handleMidiEvent(event)
            }
        }

        viewModelScope.launch {
            midiInput.ccEvents.collect { ccEvent ->
                handleMidiCcEvent(ccEvent)
            }
        }

        restoreSavedChartLibrary()
    }

    private fun restoreSavedKnobMappings() {
        val loaded = knobMappingStorage?.load() ?: defaultKnobMappings()
        _uiState.update { current ->
            val updatedBindings = current.midiLearning.ccBindings.toMutableMap()
            loaded.forEach { slot ->
                when (slot.function) {
                    KnobFunction.MASTER_VOLUME -> {
                        updatedBindings[CcTargetParam.MASTER_VOLUME]?.let {
                            updatedBindings[CcTargetParam.MASTER_VOLUME] = it.copy(value = slot.lastValue)
                        }
                    }
                    KnobFunction.DRUM_PITCH -> {
                        updatedBindings[CcTargetParam.DRUM_PITCH]?.let {
                            updatedBindings[CcTargetParam.DRUM_PITCH] = it.copy(value = slot.lastValue)
                        }
                    }
                    KnobFunction.FILTER_BRIGHTNESS -> {
                        updatedBindings[CcTargetParam.FILTER_BRIGHTNESS]?.let {
                            updatedBindings[CcTargetParam.FILTER_BRIGHTNESS] = it.copy(value = slot.lastValue)
                        }
                    }
                    else -> Unit
                }
            }
            current.copy(
                midiLearning = current.midiLearning.copy(
                    knobMappings = loaded,
                    ccBindings = updatedBindings
                )
            )
        }
        // Apply persistent audio/timing settings from loaded knobs (do not force BPM/speed over defaults unless stored)
        val hasPersisted = knobMappingStorage?.load() != null
        loaded.forEach { slot ->
            when (slot.function) {
                KnobFunction.BPM_TEMPO, KnobFunction.NOTE_SPEED -> {
                    if (hasPersisted) applyKnobFunction(slot.function, slot.lastValue)
                }
                else -> applyKnobFunction(slot.function, slot.lastValue)
            }
        }
    }

    private fun restoreSavedChartLibrary() {
        val saved = chartLibraryStorage?.load() ?: return
        if (saved.folderUriString != null || saved.charts.isNotEmpty()) {
            _uiState.update { current ->
                current.copy(
                    savedChartFolderUri = saved.folderUriString,
                    customFolderName = saved.folderName ?: current.customFolderName,
                    scannedCharts = saved.charts,
                    folderScanMessage = if (saved.charts.isNotEmpty()) {
                        "총 ${saved.charts.size}곡을 불러왔습니다"
                    } else {
                        current.folderScanMessage
                    }
                )
            }
        }

        val savedUriStr = saved.folderUriString ?: return
        val repo = chartRepository ?: return
        val treeUri = runCatching { Uri.parse(savedUriStr) }.getOrNull() ?: return
        if (repo.hasPersistedReadPermission(treeUri)) {
            viewModelScope.launch {
                scanLibraryFolderInternal(treeUri, clearSelectionMessage = false)
            }
        }
    }

    fun togglePlayback() {
        if (_uiState.value.isPlaying) {
            stopPlayback()
        } else {
            startPlayback()
        }
    }

    fun startPlayback() {
        if (_uiState.value.isPlaying) return
        judgeEngine.reset()
        soundEngine.clearScheduledAudio()
        restoreIdleHardwareLeds()

        val customMode = _uiState.value.isCustomChartMode
        val startAudioNs = soundEngine.currentAudioTimeNanos(nanoTimeProvider())

        segmentStartAudioNs = startAudioNs
        segmentStartBeat = if (customMode) -3.0 else -4.0
        nextMetronomeBeatToSchedule = segmentStartBeat.toInt()
        chartZeroAudioNs = startAudioNs + CUSTOM_COUNT_IN_MS * 1_000_000L
        nextBackingNoteIndex = 0
        nextBgmNoteIndex = 0

        currentBeat = segmentStartBeat
        lastWholeBeat = segmentStartBeat.toInt() - 1
        currentTimeMs = -CUSTOM_COUNT_IN_MS.toDouble()

        val initialBga = resolveActiveBgaAtTime(0.0)
        _uiState.update {
            it.copy(
                isPlaying = true,
                isCountIn = true,
                currentBeatInBar = 0,
                chartElapsedMs = 0L,
                lastJudgment = null,
                stats = judgeEngine.stats,
                fallingNotes = emptyList(),
                activeBgaImages = initialBga.first,
                activeBgaVideoPath = initialBga.second
            )
        }

        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (isActive && _uiState.value.isPlaying) {
                val nowSystemNs = nanoTimeProvider()
                val nowAudioNs = soundEngine.currentAudioTimeNanos(nowSystemNs)
                val bpm = _uiState.value.bpm

                currentBeat = computeBeatAtAudioNs(nowAudioNs, bpm)

                val wholeBeat = floor(currentBeat).toInt()
                var beatInBar = _uiState.value.currentBeatInBar
                if (wholeBeat > lastWholeBeat) {
                    lastWholeBeat = wholeBeat
                    beatInBar = ((wholeBeat % 4) + 4) % 4
                }

                // Sample-accurate metronome scheduling ahead of hardware output latency
                val scheduleAheadBeats = (AUDIO_SCHEDULE_HORIZON_MS * bpm) / 60_000.0
                val scheduleHorizonBeat = floor(currentBeat + scheduleAheadBeats).toInt()
                while (nextMetronomeBeatToSchedule <= scheduleHorizonBeat) {
                    val beatIdx = nextMetronomeBeatToSchedule++
                    if (_uiState.value.isMetronomeEnabled) {
                        val beatAudioNs = beatToAudioNs(beatIdx.toDouble(), bpm)
                        val isAccent = (((beatIdx % 4) + 4) % 4) == 0
                        if (beatAudioNs <= nowAudioNs) {
                            soundEngine.playMetronome(accent = isAccent)
                        } else {
                            soundEngine.scheduleMetronomeAtAudioTimeNs(
                                targetAudioTimeNs = beatAudioNs,
                                accent = isAccent
                            )
                        }
                    }
                }

                if (_uiState.value.isCustomChartMode) {
                    currentTimeMs = (nowAudioNs - chartZeroAudioNs) / 1_000_000.0

                    if (_uiState.value.appMode == AppPracticeMode.SONG_PRACTICE &&
                        _uiState.value.songPractice.isAccompanimentEnabled
                    ) {
                        val backing = _uiState.value.songPractice.selectedSong?.backingNotes.orEmpty()
                        val horizonMs = currentTimeMs + AUDIO_SCHEDULE_HORIZON_MS
                        while (nextBackingNoteIndex < backing.size) {
                            val bNote = backing[nextBackingNoteIndex]
                            if (bNote.timeMs <= horizonMs) {
                                nextBackingNoteIndex++
                                if (bNote.timeMs >= currentTimeMs - 20.0) {
                                    val targetAudioNs = chartZeroAudioNs + bNote.timeMs * 1_000_000L
                                    soundEngine.scheduleBgmSoundAtAudioTimeNs(
                                        soundName = bNote.sound,
                                        targetAudioTimeNs = targetAudioNs,
                                        velocity = 78
                                    )
                                }
                            } else {
                                break
                            }
                        }
                    }

                    // Automatic Channel 01 BGM scheduling for BMS / BME / DTX charts
                    val bgmNotes = _uiState.value.customChart?.bgmNotes.orEmpty()
                    if (bgmNotes.isNotEmpty()) {
                        val horizonMs = currentTimeMs + AUDIO_SCHEDULE_HORIZON_MS
                        while (nextBgmNoteIndex < bgmNotes.size) {
                            val bNote = bgmNotes[nextBgmNoteIndex]
                            if (bNote.timeMs <= horizonMs) {
                                nextBgmNoteIndex++
                                if (bNote.timeMs >= currentTimeMs - 25.0) {
                                    val targetAudioNs = chartZeroAudioNs + bNote.timeMs * 1_000_000L
                                    soundEngine.scheduleBgmSoundAtAudioTimeNs(
                                        soundName = bNote.sound,
                                        targetAudioTimeNs = targetAudioNs,
                                        velocity = 104
                                    )
                                }
                            } else {
                                break
                            }
                        }
                    }

                    if (_uiState.value.isAutoPlayEnabled) {
                        val cues = judgeEngine.collectAutoPlayAudioCues(
                            currentTimeMs = currentTimeMs,
                            scheduleHorizonMs = AUDIO_SCHEDULE_HORIZON_MS
                        )
                        cues.forEach { cue ->
                            val targetAudioNs = chartZeroAudioNs + (cue.targetTimeMs * 1_000_000.0).toLong()
                            soundEngine.scheduleCustomSoundAtAudioTimeNs(
                                soundName = cue.soundName.orEmpty(),
                                padIndex = cue.padIndex,
                                targetAudioTimeNs = targetAudioNs,
                                velocity = 112
                            )
                        }
                    }

                    val stepResult = judgeEngine.updateMs(
                        currentTimeMs = currentTimeMs,
                        autoPlay = _uiState.value.isAutoPlayEnabled
                    )

                    stepResult.expiredMisses.forEach { miss ->
                        highlightPad(miss.padIndex, 0.5f, judgment = miss)
                    }
                    stepResult.autoTriggered.forEach { auto ->
                        highlightPad(auto.padIndex, 0.95f, judgment = auto.feedback)
                        if (!auto.wasAudioPreScheduled) {
                            playNoteOrFallback(auto.padIndex, auto.soundName, velocity = 112)
                        }
                    }

                    val activeLeadPads = judgeEngine.padsWithinLeadTimeMs(
                        currentTimeMs = currentTimeMs,
                        leadWindowMs = HARDWARE_LED_LEAD_MS
                    )
                    syncHardwareTimelineLeds(activeLeadPads, highlightCueAsWhite = false)

                    val visibleNotes = judgeEngine.visibleFallingNotesMs(currentTimeMs)
                    val latestFeedback = stepResult.autoTriggered.lastOrNull()?.feedback
                        ?: stepResult.expiredMisses.lastOrNull()
                    val (bgaImages, bgaVideo) = resolveActiveBgaAtTime(currentTimeMs)

                    _uiState.update { current ->
                        current.copy(
                            currentBeatInBar = beatInBar,
                            isCountIn = currentTimeMs < 0.0,
                            chartElapsedMs = currentTimeMs.toLong().coerceAtLeast(0L),
                            fallingNotes = visibleNotes,
                            padStates = buildPadStates(visibleNotes),
                            stats = judgeEngine.stats,
                            lastJudgment = latestFeedback ?: current.lastJudgment,
                            activeBgaImages = bgaImages,
                            activeBgaVideoPath = bgaVideo
                        )
                    }

                    if (judgeEngine.isCustomChartFinished(currentTimeMs)) {
                        stopPlayback(resetStats = false)
                        break
                    }
                } else {
                    val expiredMisses = judgeEngine.update(currentBeat, bpm)
                    expiredMisses.forEach { miss ->
                        highlightPad(miss.padIndex, 0.5f, judgment = miss)
                    }

                    val activeLeadPads = judgeEngine.padsWithinLeadTime(
                        currentBeat = currentBeat,
                        bpm = bpm,
                        leadWindowMs = HARDWARE_LED_LEAD_MS
                    )
                    syncHardwareTimelineLeds(activeLeadPads, highlightCueAsWhite = false)

                    val visibleNotes = judgeEngine.visibleFallingNotes(currentBeat, bpm)
                    val latestMiss = expiredMisses.lastOrNull()

                    _uiState.update { current ->
                        current.copy(
                            currentBeatInBar = beatInBar,
                            isCountIn = currentBeat < 0.0,
                            fallingNotes = visibleNotes,
                            padStates = buildPadStates(visibleNotes),
                            stats = judgeEngine.stats,
                            lastJudgment = latestMiss ?: current.lastJudgment
                        )
                    }
                }

                delay(8L)
            }
        }
    }

    fun stopPlayback(resetStats: Boolean = true) {
        playbackJob?.cancel()
        playbackJob = null
        soundEngine.clearScheduledAudio()
        activePadHighlights.clear()
        padDecayJobs.values.forEach { it.cancel() }
        padDecayJobs.clear()
        if (resetStats) {
            judgeEngine.reset()
        }
        restoreIdleHardwareLeds()
        val idleBga = resolveActiveBgaAtTime(0.0)
        _uiState.update {
            it.copy(
                isPlaying = false,
                isCountIn = false,
                currentBeatInBar = 0,
                chartElapsedMs = 0L,
                fallingNotes = emptyList(),
                padStates = buildPadStates(emptyList()),
                activeBgaImages = idleBga.first,
                activeBgaVideoPath = idleBga.second
            )
        }
    }

    private fun computeBeatAtAudioNs(audioNs: Long, bpm: Int): Double {
        return segmentStartBeat + ((audioNs - segmentStartAudioNs) / 60_000_000_000.0) * bpm.coerceAtLeast(30)
    }

    private fun beatToAudioNs(beat: Double, bpm: Int): Long {
        val deltaBeats = beat - segmentStartBeat
        val deltaNs = (deltaBeats * 60_000_000_000.0 / bpm.coerceAtLeast(30)).toLong()
        return segmentStartAudioNs + deltaNs
    }

    // --- Note Speed & Judgment Windows ---

    fun setNoteSpeed(speed: Float) {
        val clamped = speed.coerceIn(MIN_NOTE_SPEED, MAX_NOTE_SPEED)
        val snapped = (clamped * 20f).roundToInt() / 20f
        val effectiveLookahead = (BASE_LOOKAHEAD_MS / snapped).roundToInt().coerceIn(500, 4000)
        judgeEngine.setLookaheadMs(effectiveLookahead.toDouble())

        _uiState.update { current ->
            val updatedNotes = if (current.isPlaying) {
                val nowAudioNs = soundEngine.currentAudioTimeNanos(nanoTimeProvider())
                if (current.isCustomChartMode) {
                    val tMs = (nowAudioNs - chartZeroAudioNs) / 1_000_000.0
                    judgeEngine.visibleFallingNotesMs(tMs)
                } else {
                    val b = computeBeatAtAudioNs(nowAudioNs, current.bpm)
                    judgeEngine.visibleFallingNotes(b, current.bpm)
                }
            } else {
                current.fallingNotes
            }
            current.copy(
                noteSpeed = snapped,
                lookaheadMs = effectiveLookahead,
                fallingNotes = updatedNotes
            )
        }
    }

    fun adjustNoteSpeed(delta: Float) {
        setNoteSpeed(_uiState.value.noteSpeed + delta)
    }

    fun applyJudgmentPreset(preset: JudgmentPreset) {
        setJudgmentWindows(preset.windows)
    }

    fun adjustPerfectWindow(deltaMs: Int) {
        val next = _uiState.value.judgmentWindows.let { it.withPerfect(it.perfectMs + deltaMs) }
        setJudgmentWindows(next)
    }

    fun adjustGoodWindow(deltaMs: Int) {
        val next = _uiState.value.judgmentWindows.let { it.withGood(it.goodMs + deltaMs) }
        setJudgmentWindows(next)
    }

    fun adjustMissWindow(deltaMs: Int) {
        val next = _uiState.value.judgmentWindows.let { it.withMiss(it.missMs + deltaMs) }
        setJudgmentWindows(next)
    }

    fun setJudgmentWindows(windows: JudgmentWindows) {
        judgeEngine.setJudgmentWindows(windows)
        _uiState.update { it.copy(judgmentWindows = windows) }
    }

    fun setJudgmentOffsetMs(offsetMs: Int) {
        val clamped = offsetMs.coerceIn(-150, 150)
        judgeEngine.setJudgmentOffsetMs(clamped)
        _uiState.update { it.copy(judgmentOffsetMs = clamped) }
    }

    fun playClockTestClick() {
        soundEngine.playMetronome(accent = true)
    }

    fun setBgaEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isBgaEnabled = enabled) }
    }

    fun setBgaBrightness(brightness: Float) {
        val clamped = brightness.coerceIn(0f, 1f)
        _uiState.update { it.copy(bgaBrightness = clamped) }
    }

    fun adjustBgaBrightness(delta: Float) {
        setBgaBrightness(_uiState.value.bgaBrightness + delta)
    }

    // --- JP-1 RGB LED Control ---

    fun setPadColor(padIndex: Int, color: PadLedColor) {
        if (padIndex !in 0..15) return
        if (currentHardwareLedColors[padIndex] == color) return
        sendPadLedInternal(padIndex, color)
    }

    fun selectTestLedPad(padIndex: Int) {
        if (padIndex !in 0..15) return
        _uiState.update { it.copy(testLedPadIndex = padIndex) }
        soundEngine.playPad(padIndex, 95)
    }

    fun selectTestLedColor(color: PadLedColor) {
        _uiState.update { it.copy(testLedColor = color) }
    }

    fun sendTestPadColor() {
        val state = _uiState.value
        sendPadLedInternal(state.testLedPadIndex, state.testLedColor)
        if (state.testLedColor != PadLedColor.OFF) {
            highlightPad(state.testLedPadIndex, 0.9f)
            soundEngine.playPad(state.testLedPadIndex, 110)
        }
    }

    fun testAllPadColors() {
        if (!_uiState.value.isHardwareLedEnabled) {
            _uiState.update { it.copy(isHardwareLedEnabled = true) }
        }
        ledBlinkJobs.values.forEach { it.cancel() }
        ledBlinkJobs.clear()
        syncAllPadBaseColors(force = true)
        for (padIndex in 0 until 16) {
            highlightPad(padIndex, 1.0f)
        }
    }

    fun clearAllHardwareLeds() {
        ledBlinkJobs.values.forEach { it.cancel() }
        ledBlinkJobs.clear()
        for (padIndex in 0 until 16) {
            padLedHoldOffUntilNano[padIndex] = 0L
            if (currentHardwareLedColors[padIndex] != PadLedColor.OFF) {
                sendPadLedInternal(padIndex, PadLedColor.OFF)
            }
        }
    }

    private fun syncAllPadBaseColors(force: Boolean = false) {
        if (!_uiState.value.isHardwareLedEnabled) return
        for (padIndex in 0 until 16) {
            padLedHoldOffUntilNano[padIndex] = 0L
            val target = PadLedColor.forPad(padIndex)
            if (force || currentHardwareLedColors[padIndex] != target) {
                sendPadLedInternal(padIndex, target)
            }
        }
    }

    private fun restoreIdleHardwareLeds() {
        if (_uiState.value.isHardwareLedEnabled && hardwareDeviceConnectedWithOutput) {
            ledBlinkJobs.values.forEach { it.cancel() }
            ledBlinkJobs.clear()
            syncAllPadBaseColors(force = false)
        } else {
            clearAllHardwareLeds()
        }
    }

    fun setLedMode(mode: MidiLedMode) {
        clearAllHardwareLeds()
        _uiState.update { it.copy(ledMode = mode) }
        if (hardwareDeviceConnectedWithOutput && _uiState.value.isHardwareLedEnabled) {
            syncAllPadBaseColors(force = true)
        }
    }

    fun adjustLedChannel(delta: Int) {
        clearAllHardwareLeds()
        _uiState.update { current ->
            val next = (current.ledChannel + delta).coerceIn(0, 15)
            current.copy(ledChannel = next)
        }
        if (hardwareDeviceConnectedWithOutput && _uiState.value.isHardwareLedEnabled) {
            syncAllPadBaseColors(force = true)
        }
    }

    fun toggleHardwareLedEnabled() {
        val next = !_uiState.value.isHardwareLedEnabled
        _uiState.update { it.copy(isHardwareLedEnabled = next) }
        if (next) {
            if (hardwareDeviceConnectedWithOutput) {
                syncAllPadBaseColors(force = true)
            }
        } else {
            clearAllHardwareLeds()
        }
    }

    private fun turnOffPadLedAfterJudgment(padIndex: Int) {
        if (padIndex !in 0..15) return
        val now = nanoTimeProvider()
        if (hardwareDeviceConnectedWithOutput && _uiState.value.isHardwareLedEnabled) {
            if (now >= padLedHoldOffUntilNano[padIndex]) {
                val base = PadLedColor.forPad(padIndex)
                if (currentHardwareLedColors[padIndex] != base) {
                    sendPadLedInternal(padIndex, base)
                }
            }
        } else {
            padLedHoldOffUntilNano[padIndex] = now + POST_JUDGMENT_BLINK_NS
            if (currentHardwareLedColors[padIndex] != PadLedColor.OFF) {
                sendPadLedInternal(padIndex, PadLedColor.OFF)
            }
        }
    }

    private fun syncHardwareTimelineLeds(
        activeLeadPads: Set<Int>,
        highlightCueAsWhite: Boolean = false
    ) {
        if (!_uiState.value.isHardwareLedEnabled) return
        val now = nanoTimeProvider()
        for (pad in DrumPadCatalog.pads) {
            val padIndex = pad.index
            val isHeldOff = now < padLedHoldOffUntilNano[padIndex]
            if (isHeldOff) continue

            val targetColor = if (hardwareDeviceConnectedWithOutput) {
                if (highlightCueAsWhite && padIndex in activeLeadPads) {
                    PadLedColor.WHITE
                } else {
                    PadLedColor.forPad(padIndex)
                }
            } else {
                if (padIndex in activeLeadPads) PadLedColor.forPad(padIndex) else PadLedColor.OFF
            }
            if (currentHardwareLedColors[padIndex] != targetColor) {
                sendPadLedInternal(padIndex, targetColor)
            }
        }
    }

    private fun flashPadLedOnHit(
        padIndex: Int,
        flashColor: PadLedColor = PadLedColor.WHITE,
        durationMs: Long = HIT_BLINK_DURATION_MS
    ) {
        if (padIndex !in 0..15) return
        if (!_uiState.value.isHardwareLedEnabled || !hardwareDeviceConnectedWithOutput) return
        val now = nanoTimeProvider()
        padLedHoldOffUntilNano[padIndex] = now + (durationMs + 15L) * 1_000_000L
        if (currentHardwareLedColors[padIndex] != flashColor) {
            sendPadLedInternal(padIndex, flashColor)
        }
        ledBlinkJobs[padIndex]?.cancel()
        ledBlinkJobs[padIndex] = viewModelScope.launch {
            delay(durationMs)
            if (_uiState.value.isHardwareLedEnabled && hardwareDeviceConnectedWithOutput) {
                val baseColor = PadLedColor.forPad(padIndex)
                if (currentHardwareLedColors[padIndex] != baseColor) {
                    sendPadLedInternal(padIndex, baseColor)
                }
            }
        }
    }

    private fun flashPerfectArcadeLed(padIndex: Int, streak: Int) {
        if (padIndex !in 0..15) return
        if (!_uiState.value.isHardwareLedEnabled || !hardwareDeviceConnectedWithOutput) return
        if (streak < 2) {
            flashPadLedOnHit(
                padIndex = padIndex,
                flashColor = PadLedColor.WHITE,
                durationMs = PERFECT_LED_FLASH_MS
            )
            return
        }

        val steps = if (streak >= 4) {
            listOf(PadLedColor.WHITE, PadLedColor.CYAN, PadLedColor.PAD_GOLD)
        } else {
            listOf(PadLedColor.WHITE, PadLedColor.CYAN)
        }
        val stepMs = 34L
        val totalMs = steps.size * stepMs
        val now = nanoTimeProvider()
        padLedHoldOffUntilNano[padIndex] = now + (totalMs + 20L) * 1_000_000L

        sendPadLedInternal(padIndex, steps.first())
        ledBlinkJobs[padIndex]?.cancel()
        ledBlinkJobs[padIndex] = viewModelScope.launch {
            for (i in 1 until steps.size) {
                delay(stepMs)
                if (_uiState.value.isHardwareLedEnabled && hardwareDeviceConnectedWithOutput) {
                    sendPadLedInternal(padIndex, steps[i])
                }
            }
            delay(stepMs)
            if (_uiState.value.isHardwareLedEnabled && hardwareDeviceConnectedWithOutput) {
                val baseColor = PadLedColor.forPad(padIndex)
                if (currentHardwareLedColors[padIndex] != baseColor) {
                    sendPadLedInternal(padIndex, baseColor)
                }
            }
        }
    }

    private fun sendPadLedInternal(padIndex: Int, color: PadLedColor) {
        val state = _uiState.value
        val midiNote = padNoteMap[padIndex] ?: DrumPadCatalog.pads[padIndex].defaultMidiNote
        val bytes = MidiLedMessageEncoder.encodePadColor(
            mode = state.ledMode,
            channel = state.ledChannel,
            midiNote = midiNote,
            color = color
        )
        currentHardwareLedColors[padIndex] = color
        val desc = "패드 ${padIndex + 1} (노트 $midiNote) → ${color.label}"
        midiInput.sendMidi(bytes, desc)
    }

    // --- Rhythm / Audio / Chart Controls ---

    fun adjustBpm(delta: Int) {
        setBpm(_uiState.value.bpm + delta)
    }

    fun setBpm(newBpm: Int) {
        val clamped = newBpm.coerceIn(50, 200)
        val oldBpm = _uiState.value.bpm
        if (clamped == oldBpm) return

        if (_uiState.value.isPlaying) {
            val nowAudioNs = soundEngine.currentAudioTimeNanos(nanoTimeProvider())
            segmentStartBeat = computeBeatAtAudioNs(nowAudioNs, oldBpm)
            segmentStartAudioNs = nowAudioNs
            currentBeat = segmentStartBeat
            soundEngine.clearScheduledAudio()
            nextMetronomeBeatToSchedule = floor(segmentStartBeat).toInt() + 1
        }
        _uiState.update { it.copy(bpm = clamped) }
    }

    fun toggleMetronome() {
        val next = !_uiState.value.isMetronomeEnabled
        if (!next) {
            soundEngine.clearScheduledAudio()
        }
        _uiState.update { it.copy(isMetronomeEnabled = next) }
    }

    fun setDisplayMode(mode: PlayDisplayMode) {
        _uiState.update { it.copy(displayMode = mode) }
    }

    fun toggleDisplayMode() {
        _uiState.update { current ->
            val next = if (current.displayMode == PlayDisplayMode.PHONE) {
                PlayDisplayMode.JP1
            } else {
                PlayDisplayMode.PHONE
            }
            current.copy(displayMode = next)
        }
    }

    fun toggleAutoPlay() {
        val next = !_uiState.value.isAutoPlayEnabled
        if (!next) {
            soundEngine.clearScheduledAudio()
        }
        _uiState.update { it.copy(isAutoPlayEnabled = next) }
    }

    fun selectPattern(pattern: DrumPattern) {
        val wasPlaying = _uiState.value.isPlaying
        if (wasPlaying) {
            stopPlayback()
        }
        drumPracticeUseCustomChart = false
        judgeEngine.setPattern(pattern)
        _uiState.update {
            it.copy(
                isCustomChartMode = false,
                selectedPattern = pattern,
                lastJudgment = null,
                stats = judgeEngine.stats,
                activeBgaImages = emptyList(),
                activeBgaVideoPath = null,
                hasActiveBgaMedia = false
            )
        }
        if (wasPlaying) {
            startPlayback()
        }
    }

    fun loadCustomChart(chart: CustomChart, preferredFolderPath: String = "") {
        val wasPlaying = _uiState.value.isPlaying
        if (wasPlaying) {
            stopPlayback()
        }
        drumPracticeCustomChart = chart
        drumPracticeUseCustomChart = true
        drumPracticeFolderPath = preferredFolderPath
        judgeEngine.setCustomChart(chart)
        bgaBitmapsByKey.clear()
        bgaFilesByKey.clear()
        _uiState.update {
            it.copy(
                isCustomChartMode = true,
                customChart = chart,
                chartDurationMs = chart.durationMs,
                chartElapsedMs = 0L,
                customChartError = null,
                lastJudgment = null,
                stats = judgeEngine.stats,
                activeBgaImages = emptyList(),
                activeBgaVideoPath = null,
                hasActiveBgaMedia = false
            )
        }
        indexedAudioFolder?.let { folder ->
            viewModelScope.launch {
                stageAndLoadMedia(folder, chart, preferredFolderPath)
            }
        }
    }

    fun onChartFileSelected(uri: Uri) {
        val repo = chartRepository ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(customChartError = null) }
            val outcome = repo.importChartFile(uri)
            applyImportedOutcome(outcome)
        }
    }

    fun importChartContent(content: String, fileName: String) {
        val formatLabel = BmsDtxParser.detectFormat(fileName)?.label
            ?: fileName.substringAfterLast('.', "UNKNOWN").uppercase()
        val outcome = ImportedChartOutcome(
            fileName = fileName,
            formatLabel = formatLabel,
            result = BmsDtxParser.parseByExtension(content, fileName)
        )
        applyImportedOutcome(outcome)
    }

    fun dismissImportFeedback() {
        _uiState.update { it.copy(chartImportFeedback = null, customChartError = null) }
    }

    private fun applyImportedOutcome(
        outcome: ImportedChartOutcome,
        preferredFolderPath: String = "",
        stageMediaNow: Boolean = true
    ) {
        outcome.result
            .onSuccess { parsed ->
                applyParsedChartResult(
                    fileName = outcome.fileName,
                    parsed = parsed,
                    preferredFolderPath = preferredFolderPath,
                    stageMediaNow = stageMediaNow
                )
            }
            .onFailure { err ->
                val errorText = err.message ?: "${outcome.formatLabel} 파일을 파싱하지 못했습니다."
                _uiState.update {
                    it.copy(
                        customChartError = errorText,
                        chartImportFeedback = ChartImportFeedback(
                            isSuccess = false,
                            message = errorText,
                            fileName = outcome.fileName,
                            formatLabel = outcome.formatLabel
                        )
                    )
                }
            }
    }

    private fun applyParsedChartResult(
        fileName: String,
        parsed: ParsedChartResult,
        preferredFolderPath: String = "",
        stageMediaNow: Boolean = true
    ) {
        val chart = parsed.toCustomChart()
        if (stageMediaNow) {
            loadCustomChart(chart, preferredFolderPath)
        } else {
            if (_uiState.value.isPlaying) {
                stopPlayback()
            }
            drumPracticeCustomChart = chart
            drumPracticeUseCustomChart = true
            drumPracticeFolderPath = preferredFolderPath
            judgeEngine.setCustomChart(chart)
            bgaBitmapsByKey.clear()
            bgaFilesByKey.clear()
            _uiState.update {
                it.copy(
                    isCustomChartMode = true,
                    customChart = chart,
                    chartDurationMs = chart.durationMs,
                    chartElapsedMs = 0L,
                    customChartError = null,
                    lastJudgment = null,
                    stats = judgeEngine.stats,
                    activeBgaImages = emptyList(),
                    activeBgaVideoPath = null,
                    hasActiveBgaMedia = false
                )
            }
        }
        val syncedBpm = parsed.bpm.roundToInt().coerceIn(50, 200)
        val feedback = ChartImportFeedback(
            isSuccess = true,
            message = "${parsed.format.label} 파싱 완료: 노트 ${parsed.notes.size}개, BGM ${parsed.bgmNotes.size}개, BGA ${chart.referencedBgaFiles.size}개",
            fileName = fileName,
            formatLabel = parsed.format.label,
            title = parsed.title,
            bpm = parsed.bpm,
            noteCount = parsed.notes.size,
            bgmCount = parsed.bgmNotes.size,
            bgaCount = chart.referencedBgaFiles.size,
            previewNotes = parsed.firstTenNotes
        )
        _uiState.update {
            it.copy(
                bpm = if (parsed.bpm > 0.0) syncedBpm else it.bpm,
                customChartError = null,
                chartImportFeedback = feedback
            )
        }
    }

    fun onSongLibraryFolderSelected(treeUri: Uri) {
        if (chartRepository == null) return
        viewModelScope.launch {
            scanLibraryFolderInternal(treeUri, clearSelectionMessage = true)
        }
    }

    fun rescanSavedFolder() {
        val savedUriStr = _uiState.value.savedChartFolderUri ?: return
        val treeUri = runCatching { Uri.parse(savedUriStr) }.getOrNull() ?: return
        onSongLibraryFolderSelected(treeUri)
    }

    private suspend fun scanLibraryFolderInternal(
        treeUri: Uri,
        clearSelectionMessage: Boolean
    ) {
        val repo = chartRepository ?: return
        _uiState.update {
            it.copy(
                isScanningFolder = true,
                customChartError = null,
                folderScanMessage = if (clearSelectionMessage) "폴더와 하위 폴더를 스캔하는 중…" else it.folderScanMessage
            )
        }

        repo.scanLibraryFolder(treeUri)
            .onSuccess { libraryResult ->
                val folder = libraryResult.indexedFolder
                val charts = libraryResult.scannedCharts
                val uriString = treeUri.toString()
                indexedAudioFolder = folder

                chartLibraryStorage?.save(
                    ScannedLibraryData(
                        folderUriString = uriString,
                        folderName = folder.folderName,
                        charts = charts
                    )
                )

                val message = if (charts.isNotEmpty()) {
                    "총 ${charts.size}곡을 찾았습니다"
                } else {
                    "선택한 폴더에서 .bms, .bme, .dtx 곡을 찾지 못했습니다"
                }

                _uiState.update {
                    it.copy(
                        savedChartFolderUri = uriString,
                        customFolderName = folder.folderName,
                        scannedCharts = charts,
                        isScanningFolder = false,
                        folderScanMessage = message
                    )
                }

                val currentChart = _uiState.value.customChart
                if (currentChart != null && _uiState.value.appMode == AppPracticeMode.DRUM_PRACTICE && drumPracticeUseCustomChart) {
                    stageAndLoadMedia(folder, currentChart, drumPracticeFolderPath)
                }
            }
            .onFailure { err ->
                _uiState.update {
                    it.copy(
                        isScanningFolder = false,
                        customChartError = err.message ?: "선택한 폴더를 스캔하지 못했습니다."
                    )
                }
            }
    }

    fun selectScannedChart(entry: ScannedChartEntry, autoStartPlayback: Boolean = true) {
        val repo = chartRepository ?: return
        viewModelScope.launch {
            if (_uiState.value.isPlaying) {
                stopPlayback()
            }
            _uiState.update {
                it.copy(
                    customChartError = null,
                    selectedScannedChartUri = entry.chartUriString
                )
            }

            if (indexedAudioFolder == null) {
                val savedUriStr = _uiState.value.savedChartFolderUri
                if (savedUriStr != null) {
                    val treeUri = runCatching { Uri.parse(savedUriStr) }.getOrNull()
                    if (treeUri != null) {
                        repo.scanFolder(treeUri).onSuccess { folder ->
                            indexedAudioFolder = folder
                        }
                    }
                }
            }

            val chartUri = runCatching { Uri.parse(entry.chartUriString) }.getOrNull()
            if (chartUri == null) {
                _uiState.update { it.copy(customChartError = "잘못된 곡 파일 경로입니다.") }
                return@launch
            }

            val outcome = repo.importChartFile(chartUri)
            outcome.result
                .onSuccess { parsed ->
                    val chart = parsed.toCustomChart()
                    applyParsedChartResult(
                        fileName = outcome.fileName,
                        parsed = parsed,
                        preferredFolderPath = entry.folderPath,
                        stageMediaNow = false
                    )
                    indexedAudioFolder?.let { folder ->
                        stageAndLoadMedia(folder, chart, preferredFolderPath = entry.folderPath)
                    }
                    if (autoStartPlayback) {
                        startPlayback()
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(customChartError = err.message ?: "'${entry.title}' 곡을 불러오지 못했습니다.")
                    }
                }
        }
    }

    fun onChartFolderSelected(treeUri: Uri, autoLoadChart: Boolean = true) {
        if (autoLoadChart) {
            onSongLibraryFolderSelected(treeUri)
            return
        }
        val repo = chartRepository ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(customChartError = null) }
            repo.scanFolder(treeUri)
                .onSuccess { folder ->
                    indexedAudioFolder = folder
                    _uiState.update { it.copy(customFolderName = folder.folderName) }
                    stageAndLoadMedia(folder, _uiState.value.customChart, drumPracticeFolderPath)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(customChartError = err.message ?: "선택한 폴더를 스캔하지 못했습니다.")
                    }
                }
        }
    }

    private suspend fun stageAndLoadMedia(
        folder: IndexedAudioFolder,
        chart: CustomChart?,
        preferredFolderPath: String = ""
    ) {
        val repo = chartRepository ?: return
        val requestedAudio = chart?.referencedSounds ?: emptySet()
        val stagedAudio = repo.stageAudioFilesToCache(
            folder = folder,
            requestedSounds = requestedAudio,
            preferredFolderPath = preferredFolderPath
        )
        if (stagedAudio.isEmpty()) {
            _uiState.update {
                it.copy(
                    customChartError = if (requestedAudio.isNotEmpty()) {
                        "'${folder.folderName}' 폴더에서 일치하는 오디오 파일을 찾지 못했습니다."
                    } else {
                        "'${folder.folderName}' 폴더에 오디오 파일이 없습니다."
                    }
                )
            }
            soundEngine.clearCustomSamples()
        } else {
            soundEngine.loadCustomSamples(stagedAudio)
        }

        val requestedBga = chart?.referencedBgaFiles ?: emptySet()
        val stagedBga = repo.stageBgaFilesToCache(
            folder = folder,
            requestedBgaFiles = requestedBga,
            preferredFolderPath = preferredFolderPath
        )
        bgaBitmapsByKey.clear()
        bgaFilesByKey.clear()
        if (stagedBga.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                val decodedCache = hashMapOf<String, ImageBitmap>()
                stagedBga.forEach { (rawKey, file) ->
                    val normalized = rawKey.replace('\\', '/').trim().lowercase()
                    val baseName = normalized.substringAfterLast('/')
                    bgaFilesByKey[rawKey] = file
                    bgaFilesByKey[normalized] = file
                    bgaFilesByKey.putIfAbsent(baseName, file)

                    if (!BmsDtxParser.isVideoExtension(file.name)) {
                        val bmp = decodedCache.getOrPut(file.absolutePath) {
                            decodeScaledImageBitmap(file) ?: return@forEach
                        }
                        bgaBitmapsByKey[rawKey] = bmp
                        bgaBitmapsByKey[normalized] = bmp
                        bgaBitmapsByKey.putIfAbsent(baseName, bmp)
                    }
                }
            }
        }

        val previewBga = resolveActiveBgaAtTime(0.0)
        _uiState.update {
            it.copy(
                activeBgaImages = previewBga.first,
                activeBgaVideoPath = previewBga.second,
                hasActiveBgaMedia = bgaFilesByKey.isNotEmpty()
            )
        }
    }

    private fun decodeScaledImageBitmap(file: File): ImageBitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            val maxDim = maxOf(opts.outWidth, opts.outHeight)
            var sample = 1
            while (maxDim / sample > 1080) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)?.asImageBitmap()
        }.getOrNull()
    }

    private fun lookupBgaBitmap(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        val normalized = path.replace('\\', '/').trim().lowercase()
        val baseName = normalized.substringAfterLast('/')
        return bgaBitmapsByKey[path] ?: bgaBitmapsByKey[normalized] ?: bgaBitmapsByKey[baseName]
    }

    private fun lookupBgaVideoFile(path: String?): File? {
        if (path.isNullOrBlank()) return null
        val normalized = path.replace('\\', '/').trim().lowercase()
        val baseName = normalized.substringAfterLast('/')
        return bgaFilesByKey[path] ?: bgaFilesByKey[normalized] ?: bgaFilesByKey[baseName]
    }

    private fun resolveActiveBgaAtTime(timeMs: Double): Pair<List<ImageBitmap>, String?> {
        val state = _uiState.value
        if (state.appMode != AppPracticeMode.DRUM_PRACTICE || !state.isCustomChartMode) {
            return emptyList<ImageBitmap>() to null
        }
        val chart = state.customChart ?: return emptyList<ImageBitmap>() to null
        if (bgaFilesByKey.isEmpty()) return emptyList<ImageBitmap>() to null

        val clampedMs = timeMs.coerceAtLeast(0.0)
        val activeLayerImages = sortedMapOf<Int, String>()
        var activeVideoPath: String? = null

        for (ev in chart.bgaEvents) {
            if (ev.timeMs > clampedMs) break
            if (ev.layer == -1 || ev.type == BgaMediaType.VIDEO) {
                activeVideoPath = ev.mediaPath
            } else {
                activeLayerImages[ev.layer] = ev.mediaPath
            }
        }

        if (activeLayerImages.isEmpty() && !chart.staticBgaImage.isNullOrBlank()) {
            activeLayerImages[0] = chart.staticBgaImage
        }
        if (activeVideoPath == null && !chart.bgaVideoFile.isNullOrBlank()) {
            activeVideoPath = chart.bgaVideoFile
        }

        val images = activeLayerImages.entries
            .sortedBy { it.key }
            .mapNotNull { lookupBgaBitmap(it.value) }

        val videoFile = lookupBgaVideoFile(activeVideoPath)
            ?.takeIf { BmsDtxParser.isVideoExtension(it.name) }

        return images to videoFile?.absolutePath
    }

    fun clearCustomChartMode() {
        stopPlayback()
        drumPracticeUseCustomChart = false
        judgeEngine.setPattern(_uiState.value.selectedPattern)
        _uiState.update {
            it.copy(
                isCustomChartMode = false,
                lastJudgment = null,
                stats = judgeEngine.stats,
                activeBgaImages = emptyList(),
                activeBgaVideoPath = null,
                hasActiveBgaMedia = false
            )
        }
    }

    // --- Top-Level Mode Switching & Song Practice Mode ---

    fun setAppMode(mode: AppPracticeMode) {
        val current = _uiState.value
        if (current.appMode == mode) return

        stopPlayback()
        stopMission()

        when (mode) {
            AppPracticeMode.DRUM_PRACTICE -> {
                val savedChart = drumPracticeCustomChart
                if (drumPracticeUseCustomChart && savedChart != null) {
                    judgeEngine.setCustomChart(savedChart)
                    val idleBga = if (bgaFilesByKey.isNotEmpty()) {
                        _uiState.update { it.copy(appMode = mode, isCustomChartMode = true, customChart = savedChart) }
                        resolveActiveBgaAtTime(0.0)
                    } else {
                        emptyList<ImageBitmap>() to null
                    }
                    _uiState.update {
                        it.copy(
                            appMode = mode,
                            isCustomChartMode = true,
                            customChart = savedChart,
                            chartDurationMs = savedChart.durationMs,
                            chartElapsedMs = 0L,
                            lastJudgment = null,
                            stats = judgeEngine.stats,
                            activeBgaImages = idleBga.first,
                            activeBgaVideoPath = idleBga.second,
                            hasActiveBgaMedia = bgaFilesByKey.isNotEmpty()
                        )
                    }
                } else {
                    judgeEngine.setPattern(current.selectedPattern)
                    _uiState.update {
                        it.copy(
                            appMode = mode,
                            isCustomChartMode = false,
                            customChart = savedChart,
                            lastJudgment = null,
                            stats = judgeEngine.stats,
                            activeBgaImages = emptyList(),
                            activeBgaVideoPath = null,
                            hasActiveBgaMedia = false
                        )
                    }
                }
            }
            AppPracticeMode.MIDI_LEARNING -> {
                _uiState.update {
                    it.copy(
                        appMode = mode,
                        activeBgaImages = emptyList(),
                        activeBgaVideoPath = null
                    )
                }
            }
            AppPracticeMode.SONG_PRACTICE -> {
                val song = current.songPractice.selectedSong ?: BuiltInPracticeSongs.all.first()
                _uiState.update {
                    it.copy(
                        appMode = mode,
                        activeBgaImages = emptyList(),
                        activeBgaVideoPath = null,
                        hasActiveBgaMedia = false
                    )
                }
                applyPracticeSong(song)
            }
        }
    }

    fun selectPracticeSong(song: BuiltInPracticeSong) {
        if (_uiState.value.isPlaying) {
            stopPlayback()
        }
        applyPracticeSong(song)
    }

    private fun applyPracticeSong(song: BuiltInPracticeSong) {
        soundEngine.preloadBuiltInSounds(song.allSoundKeys)
        judgeEngine.setCustomChart(song.chart)
        _uiState.update { current ->
            current.copy(
                isCustomChartMode = true,
                customChart = song.chart,
                chartDurationMs = song.chart.durationMs,
                chartElapsedMs = 0L,
                bpm = song.bpm,
                lastJudgment = null,
                stats = judgeEngine.stats,
                songPractice = current.songPractice.copy(selectedSong = song)
            )
        }
    }

    fun toggleSongAccompaniment() {
        _uiState.update { current ->
            val next = !current.songPractice.isAccompanimentEnabled
            current.copy(
                songPractice = current.songPractice.copy(isAccompanimentEnabled = next)
            )
        }
    }

    // --- MIDI Learning Mode: CC Explorer & DSP Mapping ---

    fun setMidiLearnSubTab(tab: MidiLearnSubTab) {
        if (tab != MidiLearnSubTab.MISSIONS && _uiState.value.midiLearning.evaluation.isRunning) {
            stopMission()
        }
        _uiState.update { current ->
            current.copy(midiLearning = current.midiLearning.copy(activeSubTab = tab))
        }
    }

    fun startCcLearn(param: CcTargetParam?) {
        _uiState.update { current ->
            val next = if (current.midiLearning.learningCcParam == param) null else param
            current.copy(midiLearning = current.midiLearning.copy(learningCcParam = next))
        }
    }

    fun adjustBindingCcNumber(param: CcTargetParam, delta: Int) {
        _uiState.update { current ->
            val bindings = current.midiLearning.ccBindings.toMutableMap()
            val existing = bindings[param] ?: return@update current
            val nextCc = (existing.ccNumber + delta).coerceIn(0, 127)
            bindings[param] = existing.copy(ccNumber = nextCc)
            current.copy(
                midiLearning = current.midiLearning.copy(
                    ccBindings = bindings,
                    learningCcParam = null
                )
            )
        }
    }

    fun setCcParamValue(param: CcTargetParam, rawValue: Int) {
        val clamped = rawValue.coerceIn(0, 127)
        val matchingFunc = when (param) {
            CcTargetParam.MASTER_VOLUME -> KnobFunction.MASTER_VOLUME
            CcTargetParam.DRUM_PITCH -> KnobFunction.DRUM_PITCH
            CcTargetParam.FILTER_BRIGHTNESS -> KnobFunction.FILTER_BRIGHTNESS
        }
        _uiState.update { current ->
            val bindings = current.midiLearning.ccBindings.toMutableMap()
            val existing = bindings[param] ?: return@update current
            bindings[param] = existing.copy(value = clamped)
            val updatedKnobs = current.midiLearning.knobMappings.map { slot ->
                if (slot.function == matchingFunc) slot.copy(lastValue = clamped) else slot
            }
            current.copy(
                midiLearning = current.midiLearning.copy(
                    ccBindings = bindings,
                    knobMappings = updatedKnobs
                )
            )
        }
        applyCcParamDsp(param, clamped)
    }

    fun resetCcMappings() {
        _uiState.update { current ->
            current.copy(
                midiLearning = current.midiLearning.copy(
                    ccBindings = CcTargetParam.entries.associateWith {
                        com.example.learning.CcBinding(it)
                    },
                    learningCcParam = null
                )
            )
        }
        applyAllCcDspToSoundEngine()
    }

    // --- 8-Knob Mapping Controls (JP-1) ---

    fun startKnobLearn(knobIndex: Int?) {
        _uiState.update { current ->
            val next = if (knobIndex != null && current.midiLearning.learningKnobIndex == knobIndex) {
                null
            } else {
                knobIndex?.coerceIn(0, 7)
            }
            current.copy(midiLearning = current.midiLearning.copy(learningKnobIndex = next))
        }
    }

    fun adjustKnobCcNumber(knobIndex: Int, delta: Int) {
        if (knobIndex !in 0..7) return
        var updatedList: List<KnobMappingSlot>? = null
        _uiState.update { current ->
            val list = current.midiLearning.knobMappings.map { slot ->
                if (slot.knobIndex == knobIndex) {
                    slot.copy(ccNumber = (slot.ccNumber + delta).coerceIn(0, 127))
                } else {
                    slot
                }
            }
            updatedList = list
            current.copy(
                midiLearning = current.midiLearning.copy(
                    knobMappings = list,
                    learningKnobIndex = null
                )
            )
        }
        updatedList?.let { knobMappingStorage?.save(it) }
    }

    fun setKnobFunction(knobIndex: Int, function: KnobFunction) {
        if (knobIndex !in 0..7) return
        var updatedList: List<KnobMappingSlot>? = null
        var appliedValue = function.defaultValue
        _uiState.update { current ->
            val list = current.midiLearning.knobMappings.map { slot ->
                if (slot.knobIndex == knobIndex) {
                    appliedValue = function.defaultValue
                    slot.copy(function = function, lastValue = function.defaultValue)
                } else {
                    slot
                }
            }
            updatedList = list
            current.copy(midiLearning = current.midiLearning.copy(knobMappings = list))
        }
        updatedList?.let { knobMappingStorage?.save(it) }
        applyKnobFunction(function, appliedValue)
    }

    fun setKnobValue(knobIndex: Int, rawValue: Int) {
        if (knobIndex !in 0..7) return
        val clamped = rawValue.coerceIn(0, 127)
        var targetSlot: KnobMappingSlot? = null
        var updatedList: List<KnobMappingSlot>? = null
        _uiState.update { current ->
            val updatedKnobs = current.midiLearning.knobMappings.map { slot ->
                if (slot.knobIndex == knobIndex) {
                    val nextSlot = slot.copy(lastValue = clamped)
                    targetSlot = nextSlot
                    nextSlot
                } else {
                    slot
                }
            }
            updatedList = updatedKnobs
            val updatedBindings = syncCcBindingsFromKnob(
                bindings = current.midiLearning.ccBindings,
                function = targetSlot?.function ?: KnobFunction.NONE,
                ccValue = clamped
            )
            val feedback = targetSlot?.let { slot ->
                LiveKnobFeedback(
                    knobLabel = slot.label,
                    functionLabel = slot.function.label,
                    ccNumber = slot.ccNumber,
                    rawValue = clamped,
                    formattedValue = slot.function.formatValue(clamped)
                )
            }
            current.copy(
                midiLearning = current.midiLearning.copy(
                    knobMappings = updatedKnobs,
                    ccBindings = updatedBindings,
                    liveKnobFeedback = feedback
                )
            )
        }
        updatedList?.let { knobMappingStorage?.save(it) }
        targetSlot?.let { applyKnobFunction(it.function, clamped) }
        scheduleKnobFeedbackDismiss()
    }

    fun resetKnobMappings() {
        val defaults = defaultKnobMappings()
        _uiState.update { current ->
            val updatedBindings = current.midiLearning.ccBindings.toMutableMap()
            defaults.forEach { slot ->
                syncCcBindingsFromKnob(updatedBindings, slot.function, slot.lastValue)
            }
            current.copy(
                midiLearning = current.midiLearning.copy(
                    knobMappings = defaults,
                    learningKnobIndex = null,
                    ccBindings = updatedBindings,
                    liveKnobFeedback = null
                )
            )
        }
        knobMappingStorage?.save(defaults)
        defaults.forEach { applyKnobFunction(it.function, it.lastValue) }
    }

    private fun handleMidiCcEvent(ccEvent: MidiControlChangeEvent) {
        val functionsToApply = mutableListOf<Pair<KnobFunction, Int>>()
        val bindingsToApply = mutableListOf<Pair<CcTargetParam, Int>>()
        var learnedKnobSlots: List<KnobMappingSlot>? = null

        _uiState.update { current ->
            val learnState = current.midiLearning
            val updatedDetected = learnState.detectedCcValues.toMutableMap().apply {
                put(ccEvent.controller, ccEvent.value)
            }
            val updatedBindings = learnState.ccBindings.toMutableMap()
            var nextLearningParam = learnState.learningCcParam
            var nextLearningKnob = learnState.learningKnobIndex

            // 1) Legacy Explorer CC learn
            if (nextLearningParam != null) {
                val target = updatedBindings[nextLearningParam]
                if (target != null) {
                    updatedBindings[nextLearningParam] = target.copy(
                        ccNumber = ccEvent.controller,
                        value = ccEvent.value
                    )
                    bindingsToApply.add(nextLearningParam to ccEvent.value)
                }
                nextLearningParam = null
            }

            // 2) 8-Knob mapping CC learn
            var updatedKnobs = learnState.knobMappings
            if (nextLearningKnob != null) {
                updatedKnobs = updatedKnobs.map { slot ->
                    if (slot.knobIndex == nextLearningKnob) {
                        slot.copy(ccNumber = ccEvent.controller, lastValue = ccEvent.value)
                    } else {
                        slot
                    }
                }
                learnedKnobSlots = updatedKnobs
                nextLearningKnob = null
            }

            // 3) Apply matching 8-knob slots
            var matchedFeedback: LiveKnobFeedback? = null
            updatedKnobs = updatedKnobs.map { slot ->
                if (slot.ccNumber == ccEvent.controller) {
                    functionsToApply.add(slot.function to ccEvent.value)
                    syncCcBindingsFromKnob(updatedBindings, slot.function, ccEvent.value)
                    if (matchedFeedback == null) {
                        matchedFeedback = LiveKnobFeedback(
                            knobLabel = slot.label,
                            functionLabel = slot.function.label,
                            ccNumber = slot.ccNumber,
                            rawValue = ccEvent.value,
                            formattedValue = slot.function.formatValue(ccEvent.value)
                        )
                    }
                    slot.copy(lastValue = ccEvent.value)
                } else {
                    slot
                }
            }

            if (matchedFeedback == null) {
                matchedFeedback = LiveKnobFeedback(
                    knobLabel = "CC #${ccEvent.controller}",
                    functionLabel = "미할당 노브",
                    ccNumber = ccEvent.controller,
                    rawValue = ccEvent.value,
                    formattedValue = "${ccEvent.value}/127"
                )
            }

            // 4) Apply matching Explorer CC bindings not already overridden by a knob function
            updatedBindings.values
                .filter { it.ccNumber == ccEvent.controller }
                .forEach { binding ->
                    updatedBindings[binding.param] = binding.copy(value = ccEvent.value)
                    if (bindingsToApply.none { it.first == binding.param }) {
                        bindingsToApply.add(binding.param to ccEvent.value)
                    }
                }

            current.copy(
                midiLearning = learnState.copy(
                    lastCcEvent = ccEvent,
                    detectedCcValues = updatedDetected,
                    ccBindings = updatedBindings,
                    learningCcParam = nextLearningParam,
                    knobMappings = updatedKnobs,
                    learningKnobIndex = nextLearningKnob,
                    liveKnobFeedback = matchedFeedback
                )
            )
        }

        learnedKnobSlots?.let { knobMappingStorage?.save(it) }
        functionsToApply.forEach { (function, value) ->
            applyKnobFunction(function, value)
        }
        bindingsToApply.forEach { (param, value) ->
            applyCcParamDsp(param, value)
        }
        scheduleKnobFeedbackDismiss()
    }

    private fun scheduleKnobFeedbackDismiss() {
        knobFeedbackClearJob?.cancel()
        knobFeedbackClearJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { current ->
                current.copy(midiLearning = current.midiLearning.copy(liveKnobFeedback = null))
            }
        }
    }

    private fun syncCcBindingsFromKnob(
        bindings: Map<CcTargetParam, com.example.learning.CcBinding>,
        function: KnobFunction,
        ccValue: Int
    ): MutableMap<CcTargetParam, com.example.learning.CcBinding> {
        val mutable = (bindings as? MutableMap) ?: bindings.toMutableMap()
        val param = when (function) {
            KnobFunction.MASTER_VOLUME -> CcTargetParam.MASTER_VOLUME
            KnobFunction.DRUM_PITCH -> CcTargetParam.DRUM_PITCH
            KnobFunction.FILTER_BRIGHTNESS -> CcTargetParam.FILTER_BRIGHTNESS
            else -> null
        }
        if (param != null) {
            mutable[param]?.let { existing ->
                mutable[param] = existing.copy(value = ccValue)
            }
        }
        return mutable
    }

    private fun applyKnobFunction(function: KnobFunction, ccValue: Int) {
        val clamped = ccValue.coerceIn(0, 127)
        val norm = clamped / 127f
        when (function) {
            KnobFunction.NONE -> Unit
            KnobFunction.MASTER_VOLUME -> {
                soundEngine.setMasterVolume(norm)
            }
            KnobFunction.BPM_TEMPO -> {
                val targetBpm = 50 + ((clamped / 127.0) * 150.0).roundToInt()
                setBpm(targetBpm)
            }
            KnobFunction.NOTE_SPEED -> {
                val targetSpeed = MIN_NOTE_SPEED + norm * (MAX_NOTE_SPEED - MIN_NOTE_SPEED)
                setNoteSpeed(targetSpeed)
            }
            KnobFunction.JUDGMENT_OFFSET -> {
                val offsetMs = when {
                    clamped == 64 -> 0
                    clamped < 64 -> (((clamped - 64) / 64.0) * 150.0).roundToInt()
                    else -> (((clamped - 64) / 63.0) * 150.0).roundToInt()
                }
                setJudgmentOffsetMs(offsetMs)
            }
            KnobFunction.DRUM_PITCH -> {
                val semitones = when {
                    clamped == 64 -> 0.0
                    clamped < 64 -> ((clamped - 64) / 64.0) * 12.0
                    else -> ((clamped - 64) / 63.0) * 12.0
                }
                val ratio = 2.0.pow(semitones / 12.0).toFloat()
                soundEngine.setDrumPitchRatio(ratio)
            }
            KnobFunction.FILTER_BRIGHTNESS -> {
                soundEngine.setFilterBrightness(norm)
            }
            KnobFunction.METRONOME_VOLUME -> {
                soundEngine.setMetronomeVolume(norm)
            }
            KnobFunction.BGM_VOLUME -> {
                soundEngine.setBgmVolume(norm)
            }
        }
    }

    private fun applyAllCcDspToSoundEngine() {
        val bindings = _uiState.value.midiLearning.ccBindings
        bindings.forEach { (param, binding) ->
            applyCcParamDsp(param, binding.value)
        }
    }

    private fun applyCcParamDsp(param: CcTargetParam, ccValue: Int) {
        val clamped = ccValue.coerceIn(0, 127)
        val norm = clamped / 127f
        when (param) {
            CcTargetParam.MASTER_VOLUME -> {
                soundEngine.setMasterVolume(norm)
            }
            CcTargetParam.DRUM_PITCH -> {
                val semitones = when {
                    clamped == 64 -> 0.0
                    clamped < 64 -> ((clamped - 64) / 64.0) * 12.0
                    else -> ((clamped - 64) / 63.0) * 12.0
                }
                val ratio = 2.0.pow(semitones / 12.0).toFloat()
                soundEngine.setDrumPitchRatio(ratio)
            }
            CcTargetParam.FILTER_BRIGHTNESS -> {
                soundEngine.setFilterBrightness(norm)
            }
        }
    }

    // --- MIDI Learning Mode: 30 Missions & Simultaneous/Beat Judgment ---

    fun selectMissionDifficulty(difficulty: MissionDifficulty) {
        val list = MidiLearningMissions.byDifficulty(difficulty)
        val first = list.firstOrNull() ?: return
        stopMission()
        val eval = missionJudge.startMission(first).let { missionJudge.stopMission() }
        _uiState.update { current ->
            current.copy(
                midiLearning = current.midiLearning.copy(
                    selectedDifficulty = difficulty,
                    selectedMission = first,
                    missionBpm = first.recommendedBpm,
                    evaluation = eval
                )
            )
        }
    }

    fun selectMission(mission: MidiMission) {
        stopMission()
        missionJudge.startMission(mission)
        val idleEval = missionJudge.stopMission()
        _uiState.update { current ->
            current.copy(
                midiLearning = current.midiLearning.copy(
                    selectedDifficulty = mission.difficulty,
                    selectedMission = mission,
                    missionBpm = mission.recommendedBpm,
                    evaluation = idleEval
                )
            )
        }
    }

    fun selectNextMission() {
        val all = MidiLearningMissions.all
        val current = _uiState.value.midiLearning.selectedMission
        val idx = all.indexOfFirst { it.id == current.id }
        val next = if (idx in 0 until all.lastIndex) all[idx + 1] else all.first()
        selectMission(next)
    }

    fun adjustMissionBpm(delta: Int) {
        _uiState.update { current ->
            val next = (current.midiLearning.missionBpm + delta).coerceIn(50, 160)
            current.copy(midiLearning = current.midiLearning.copy(missionBpm = next))
        }
    }

    fun toggleMissionMetronome() {
        val next = !_uiState.value.midiLearning.isMetronomeEnabled
        if (!next) {
            soundEngine.clearScheduledAudio()
        }
        _uiState.update { current ->
            current.copy(midiLearning = current.midiLearning.copy(isMetronomeEnabled = next))
        }
    }

    fun toggleMissionRunning() {
        if (_uiState.value.midiLearning.evaluation.isRunning) {
            stopMission()
        } else {
            startMission()
        }
    }

    fun startMission() {
        val mission = _uiState.value.midiLearning.selectedMission
        missionJob?.cancel()
        soundEngine.clearScheduledAudio()
        restoreIdleHardwareLeds()

        val startAudioNs = soundEngine.currentAudioTimeNanos(nanoTimeProvider())
        missionStartAudioNs = startAudioNs
        nextMissionMetronomeBeat = 0
        lastMissionWholeBeat = -1

        val eval = missionJudge.startMission(mission)
        syncHardwareTimelineLeds(eval.nextExpectedPads, highlightCueAsWhite = true)

        _uiState.update { current ->
            current.copy(
                midiLearning = current.midiLearning.copy(
                    currentBeatInBar = 0,
                    evaluation = eval
                )
            )
        }

        missionJob = viewModelScope.launch {
            while (isActive && _uiState.value.midiLearning.evaluation.isRunning) {
                val nowAudioNs = soundEngine.currentAudioTimeNanos(nanoTimeProvider())
                val bpm = _uiState.value.midiLearning.missionBpm
                val beat = ((nowAudioNs - missionStartAudioNs) / 60_000_000_000.0) * bpm.coerceAtLeast(30)
                val wholeBeat = floor(beat).toInt()
                var beatInBar = _uiState.value.midiLearning.currentBeatInBar
                if (wholeBeat > lastMissionWholeBeat) {
                    lastMissionWholeBeat = wholeBeat
                    beatInBar = ((wholeBeat % 4) + 4) % 4
                }

                val aheadBeats = (AUDIO_SCHEDULE_HORIZON_MS * bpm) / 60_000.0
                val horizonBeat = floor(beat + aheadBeats).toInt()
                while (nextMissionMetronomeBeat <= horizonBeat) {
                    val bIdx = nextMissionMetronomeBeat++
                    if (_uiState.value.midiLearning.isMetronomeEnabled) {
                        val targetNs = missionStartAudioNs + (bIdx * 60_000_000_000.0 / bpm).toLong()
                        val accent = (bIdx % 4) == 0
                        if (targetNs <= nowAudioNs) {
                            soundEngine.playMetronome(accent)
                        } else {
                            soundEngine.scheduleMetronomeAtAudioTimeNs(targetNs, accent)
                        }
                    }
                }

                val nowTimeMs = (nowAudioNs - missionStartAudioNs) / 1_000_000.0
                _uiState.update { current ->
                    val checked = missionJudge.checkExpiredChord(nowTimeMs, current.midiLearning.evaluation)
                    current.copy(
                        midiLearning = current.midiLearning.copy(
                            currentBeatInBar = beatInBar,
                            evaluation = checked
                        )
                    )
                }

                delay(12L)
            }
        }
    }

    fun stopMission() {
        missionJob?.cancel()
        missionJob = null
        soundEngine.clearScheduledAudio()
        restoreIdleHardwareLeds()
        val idle = missionJudge.stopMission()
        _uiState.update { current ->
            current.copy(
                midiLearning = current.midiLearning.copy(
                    currentBeatInBar = 0,
                    evaluation = idle
                )
            )
        }
    }

    fun selectMidiPreset(preset: MidiMapPreset) {
        clearAllHardwareLeds()
        padNoteMap = DrumPadCatalog.defaultNoteMap(preset).toMutableMap()
        _uiState.update {
            it.copy(
                selectedPreset = preset,
                learningPadIndex = null,
                padStates = buildPadStates(it.fallingNotes)
            )
        }
        if (hardwareDeviceConnectedWithOutput && _uiState.value.isHardwareLedEnabled) {
            syncAllPadBaseColors(force = true)
        }
    }

    fun startMidiLearn(padIndex: Int?) {
        _uiState.update { current ->
            val next = if (current.learningPadIndex == padIndex) null else padIndex
            current.copy(learningPadIndex = next)
        }
    }

    fun refreshMidiDevices() {
        midiInput.refreshDevices()
    }

    fun onPadPressed(
        padIndex: Int,
        velocity: Int = 115,
        eventTimestampNanos: Long = nanoTimeProvider()
    ) {
        if (padIndex !in 0..15) return
        val intensity = (velocity / 127f).coerceIn(0.25f, 1.0f)

        val nowNs = nanoTimeProvider()
        val safeTimestampNs = if (abs(nowNs - eventTimestampNanos) <= 500_000_000L) {
            eventTimestampNanos
        } else {
            nowNs
        }
        val hitAudioNs = soundEngine.currentAudioTimeNanos(safeTimestampNs)

        if (_uiState.value.appMode == AppPracticeMode.MIDI_LEARNING) {
            highlightPad(padIndex, intensity)
            soundEngine.playPad(padIndex, velocity)
            val learnState = _uiState.value.midiLearning
            if (learnState.activeSubTab == MidiLearnSubTab.MISSIONS && learnState.evaluation.isRunning) {
                val bpm = learnState.missionBpm
                val hitTimeMs = (hitAudioNs - missionStartAudioNs) / 1_000_000.0
                val hitBeat = ((hitAudioNs - missionStartAudioNs) / 60_000_000_000.0) * bpm.coerceAtLeast(30)
                val nextEval = missionJudge.registerPadHit(
                    padIndex = padIndex,
                    hitTimeMs = hitTimeMs,
                    hitBeat = hitBeat,
                    bpm = bpm,
                    prevState = learnState.evaluation
                )
                if (nextEval.isRunning) {
                    syncHardwareTimelineLeds(nextEval.nextExpectedPads, highlightCueAsWhite = true)
                } else {
                    restoreIdleHardwareLeds()
                    if (nextEval.isCompleted) {
                        missionJob?.cancel()
                        missionJob = null
                        soundEngine.clearScheduledAudio()
                    }
                }
                _uiState.update { current ->
                    val completedIds = if (nextEval.isCompleted) {
                        current.midiLearning.completedMissionIds + current.midiLearning.selectedMission.id
                    } else {
                        current.midiLearning.completedMissionIds
                    }
                    current.copy(
                        midiLearning = current.midiLearning.copy(
                            lastPadIndex = padIndex,
                            completedMissionIds = completedIds,
                            evaluation = nextEval
                        )
                    )
                }
            } else {
                _uiState.update { current ->
                    current.copy(midiLearning = current.midiLearning.copy(lastPadIndex = padIndex))
                }
            }
            return
        }

        if (_uiState.value.isCustomChartMode) {
            val hitTimeMs = (hitAudioNs - chartZeroAudioNs) / 1_000_000.0
            val feedback = if (_uiState.value.isPlaying) {
                judgeEngine.registerHitMs(padIndex = padIndex, currentTimeMs = hitTimeMs)
            } else null

            val soundToPlay = feedback?.soundName
                ?: judgeEngine.resolveSoundForPad(padIndex, hitTimeMs)
            playNoteOrFallback(padIndex, soundToPlay, velocity)

            highlightPad(padIndex, intensity, judgment = feedback)
            if (feedback != null) {
                if (feedback.type == JudgmentType.GOOD) {
                    turnOffPadLedAfterJudgment(padIndex)
                }
                _uiState.update { current ->
                    current.copy(
                        lastJudgment = feedback,
                        stats = judgeEngine.stats,
                        fallingNotes = judgeEngine.visibleFallingNotesMs(hitTimeMs)
                    )
                }
            }
        } else {
            soundEngine.playPad(padIndex, velocity)

            if (_uiState.value.isPlaying) {
                val bpm = _uiState.value.bpm
                val hitBeat = computeBeatAtAudioNs(hitAudioNs, bpm)
                val feedback = judgeEngine.registerHit(
                    padIndex = padIndex,
                    currentBeat = hitBeat,
                    bpm = bpm
                )
                highlightPad(padIndex, intensity, judgment = feedback)
                if (feedback != null) {
                    if (feedback.type == JudgmentType.GOOD) {
                        turnOffPadLedAfterJudgment(padIndex)
                    }
                    _uiState.update { current ->
                        current.copy(
                            lastJudgment = feedback,
                            stats = judgeEngine.stats,
                            fallingNotes = judgeEngine.visibleFallingNotes(hitBeat, bpm)
                        )
                    }
                }
            } else {
                highlightPad(padIndex, intensity)
            }
        }
    }

    private fun playNoteOrFallback(padIndex: Int, soundName: String?, velocity: Int) {
        val playedCustom = if (!soundName.isNullOrBlank()) {
            soundEngine.playCustomSound(soundName, velocity)
        } else {
            false
        }
        if (!playedCustom) {
            soundEngine.playPad(padIndex, velocity)
        }
    }

    private fun handleMidiEvent(event: MidiNoteEvent) {
        if (!event.isNoteOn) return

        val learningIndex = _uiState.value.learningPadIndex
        if (learningIndex != null) {
            clearAllHardwareLeds()
            padNoteMap[learningIndex] = event.note
            _uiState.update {
                it.copy(
                    learningPadIndex = null,
                    padStates = buildPadStates(it.fallingNotes)
                )
            }
            if (hardwareDeviceConnectedWithOutput && _uiState.value.isHardwareLedEnabled) {
                syncAllPadBaseColors(force = true)
            }
            onPadPressed(learningIndex, event.velocity, event.timestampNanos)
            return
        }

        val matchingPads = padNoteMap.entries
            .filter { it.value == event.note }
            .map { it.key }

        if (_uiState.value.appMode == AppPracticeMode.MIDI_LEARNING) {
            val mappedPad = matchingPads.firstOrNull()
            _uiState.update { current ->
                current.copy(
                    midiLearning = current.midiLearning.copy(
                        lastNoteEvent = event,
                        lastPadIndex = mappedPad
                    )
                )
            }
        }

        matchingPads.forEach { padIndex ->
            onPadPressed(padIndex, event.velocity, event.timestampNanos)
        }
    }

    private fun highlightPad(
        padIndex: Int,
        intensity: Float,
        judgment: JudgmentFeedback? = null
    ) {
        val (decayMs, entry) = when (judgment?.type) {
            JudgmentType.PERFECT -> {
                flashPerfectArcadeLed(
                    padIndex = padIndex,
                    streak = judgment.perfectStreak
                )
                val boosted = (0.85f + (judgment.perfectStreak - 1).coerceAtLeast(0) * 0.04f).coerceIn(0.85f, 1.0f)
                220L to PadHighlightEntry(
                    intensity = boosted,
                    judgmentType = JudgmentType.PERFECT,
                    combo = judgment.perfectStreak,
                    burstId = nextPadBurstId++
                )
            }
            JudgmentType.GOOD -> {
                130L to PadHighlightEntry(
                    intensity = (intensity * 0.6f).coerceIn(0.25f, 0.65f),
                    judgmentType = JudgmentType.GOOD,
                    combo = judgment.combo,
                    burstId = nextPadBurstId++
                )
            }
            JudgmentType.MISS -> {
                flashPadLedOnHit(
                    padIndex = padIndex,
                    flashColor = PadLedColor.OFF,
                    durationMs = MISS_LED_DIM_MS
                )
                180L to PadHighlightEntry(
                    intensity = 0.45f,
                    judgmentType = JudgmentType.MISS,
                    combo = 0,
                    burstId = nextPadBurstId++
                )
            }
            null -> {
                flashPadLedOnHit(
                    padIndex = padIndex,
                    flashColor = PadLedColor.WHITE,
                    durationMs = HIT_BLINK_DURATION_MS
                )
                140L to PadHighlightEntry(
                    intensity = intensity,
                    judgmentType = null,
                    combo = 0,
                    burstId = 0L
                )
            }
        }

        activePadHighlights[padIndex] = entry
        _uiState.update { current ->
            current.copy(padStates = buildPadStates(current.fallingNotes))
        }
        padDecayJobs[padIndex]?.cancel()
        padDecayJobs[padIndex] = viewModelScope.launch {
            delay(decayMs)
            activePadHighlights.remove(padIndex)
            _uiState.update { current ->
                current.copy(padStates = buildPadStates(current.fallingNotes))
            }
        }
    }

    private fun buildPadStates(visibleNotes: List<ActiveFallingNote>): Map<Int, PadVisualState> {
        val goodWindow = judgeEngine.goodWindowMs
        val cuePads = visibleNotes
            .filter { it.timeUntilHitMs in -goodWindow..HARDWARE_LED_LEAD_MS }
            .map { it.padIndex }
            .toSet()

        return DrumPadCatalog.pads.associate { pad ->
            val highlight = activePadHighlights[pad.index]
            pad.index to PadVisualState(
                isLit = highlight != null,
                intensity = highlight?.intensity ?: 0f,
                isUpcomingCue = pad.index in cuePads,
                assignedMidiNote = padNoteMap[pad.index] ?: pad.defaultMidiNote,
                lastJudgmentType = highlight?.judgmentType,
                flashCombo = highlight?.combo ?: 0,
                flashBurstId = highlight?.burstId ?: 0L
            )
        }
    }

    override fun onCleared() {
        playbackJob?.cancel()
        missionJob?.cancel()
        padDecayJobs.values.forEach { it.cancel() }
        padDecayJobs.clear()
        clearAllHardwareLeds()
        midiInput.stop()
        soundEngine.release()
        super.onCleared()
    }

    class Factory(
        private val midiInput: MidiInputSource,
        private val soundEngine: SoundEngine,
        private val chartRepository: SafChartRepository,
        private val chartLibraryStorage: ChartLibraryStorage,
        private val knobMappingStorage: KnobMappingStorage? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TrainerViewModel(
                midiInput = midiInput,
                soundEngine = soundEngine,
                chartRepository = chartRepository,
                chartLibraryStorage = chartLibraryStorage,
                knobMappingStorage = knobMappingStorage
            ) as T
        }
    }

    companion object {
        const val HARDWARE_LED_LEAD_MS = 400.0
        const val BASE_LOOKAHEAD_MS = 1750.0
        const val MIN_NOTE_SPEED = 0.5f
        const val MAX_NOTE_SPEED = 2.5f
        private const val CUSTOM_COUNT_IN_MS = 1800L
        private const val AUDIO_SCHEDULE_HORIZON_MS = 140.0
        private const val POST_JUDGMENT_BLINK_NS = 35_000_000L
        private const val HIT_BLINK_DURATION_MS = 75L
        private const val PERFECT_LED_FLASH_MS = 85L
        private const val MISS_LED_DIM_MS = 80L
    }
}
