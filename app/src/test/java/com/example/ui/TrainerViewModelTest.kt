package com.example.ui

import com.example.audio.AudioClockStatus
import com.example.audio.CustomAudioLoadStatus
import com.example.audio.SoundEngine
import com.example.learning.CcTargetParam
import com.example.midi.MidiControlChangeEvent
import com.example.midi.MidiInputSource
import com.example.midi.MidiNoteEvent
import com.example.midi.MidiStatus
import com.example.midi.PadLedColor
import com.example.rhythm.AppPracticeMode
import com.example.rhythm.ChartLibraryStorage
import com.example.rhythm.ChartNoteEntry
import com.example.rhythm.CustomChart
import com.example.rhythm.JudgmentPreset
import com.example.rhythm.JudgmentType
import com.example.rhythm.PlayDisplayMode
import com.example.rhythm.ScannedChartEntry
import com.example.rhythm.ScannedLibraryData
import com.example.songs.BuiltInPracticeSongs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class TrainerViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeMidiSource : MidiInputSource {
        override val status = MutableStateFlow(MidiStatus())
        override val noteEvents = MutableSharedFlow<MidiNoteEvent>(extraBufferCapacity = 16)
        override val ccEvents = MutableSharedFlow<MidiControlChangeEvent>(extraBufferCapacity = 16)
        val sentPackets = mutableListOf<Pair<ByteArray, String>>()
        override fun start() {}
        override fun refreshDevices() {}
        override fun sendMidi(bytes: ByteArray, description: String): Boolean {
            sentPackets.add(bytes to description)
            return true
        }
        override fun stop() {}
    }

    private class FakeSoundEngine(
        var audioOffsetNs: Long = 0L
    ) : SoundEngine {
        override val isReady = MutableStateFlow(true)
        override val customAudioStatus = MutableStateFlow(CustomAudioLoadStatus())
        override val audioClockStatus = MutableStateFlow(AudioClockStatus())
        val playedPads = mutableListOf<Pair<Int, Int>>()
        val playedCustomSounds = mutableListOf<Pair<String, Int>>()
        val scheduledBgmSounds = mutableListOf<Triple<String, Long, Int>>()
        val scheduledMetronomeNs = mutableListOf<Pair<Long, Boolean>>()
        var metronomeClicks = 0
        var lastMasterVolume = 1f
        var lastPitchRatio = 1f
        var lastFilterBrightness = 1f
        var preloadedSounds = setOf<String>()

        override fun currentAudioTimeNanos(systemNanoTime: Long): Long {
            return systemNanoTime + audioOffsetNs
        }

        override fun playPad(padIndex: Int, velocity: Int) {
            playedPads.add(padIndex to velocity)
        }

        override fun playCustomSound(soundName: String, velocity: Int): Boolean {
            playedCustomSounds.add(soundName to velocity)
            return true
        }

        override fun playMetronome(accent: Boolean) {
            metronomeClicks++
        }

        override fun scheduleMetronomeAtAudioTimeNs(targetAudioTimeNs: Long, accent: Boolean) {
            scheduledMetronomeNs.add(targetAudioTimeNs to accent)
            metronomeClicks++
        }

        override fun scheduleCustomSoundAtAudioTimeNs(
            soundName: String,
            padIndex: Int,
            targetAudioTimeNs: Long,
            velocity: Int
        ) {
            playedCustomSounds.add(soundName to velocity)
        }

        override fun scheduleBgmSoundAtAudioTimeNs(
            soundName: String,
            targetAudioTimeNs: Long,
            velocity: Int
        ) {
            scheduledBgmSounds.add(Triple(soundName, targetAudioTimeNs, velocity))
        }

        override fun clearScheduledAudio() {}

        override suspend fun loadCustomSamples(stagedFiles: Map<String, File>) {}

        override fun clearCustomSamples() {}

        override fun preloadBuiltInSounds(soundNames: Set<String>) {
            preloadedSounds = soundNames
        }

        override fun setMasterVolume(normalized: Float) {
            lastMasterVolume = normalized
        }

        override fun setDrumPitchRatio(pitchRatio: Float) {
            lastPitchRatio = pitchRatio
        }

        override fun setFilterBrightness(normalized: Float) {
            lastFilterBrightness = normalized
        }

        override fun release() {}
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `midi note highlights mapped pad and plays sound`() = runTest(testDispatcher) {
        val midi = FakeMidiSource()
        val sound = FakeSoundEngine()
        val fakeNano = 1_000_000_000L

        val vm = TrainerViewModel(
            midiInput = midi,
            soundEngine = sound,
            nanoTimeProvider = { fakeNano }
        )

        midi.noteEvents.emit(
            MidiNoteEvent(
                channel = 9,
                note = 36,
                velocity = 120,
                isNoteOn = true,
                timestampNanos = fakeNano,
                deviceName = "JP-1"
            )
        )

        val pad0State = vm.uiState.value.padStates[0]
        assertTrue(pad0State?.isLit == true)
        assertEquals(listOf(0 to 120), sound.playedPads)

        // Test MIDI Learn for Pad 2
        vm.startMidiLearn(2)
        assertEquals(2, vm.uiState.value.learningPadIndex)

        midi.noteEvents.emit(
            MidiNoteEvent(
                channel = 0,
                note = 64,
                velocity = 95,
                isNoteOn = true,
                timestampNanos = fakeNano,
                deviceName = "JP-1"
            )
        )

        assertEquals(null, vm.uiState.value.learningPadIndex)
        assertEquals(64, vm.uiState.value.padStates[2]?.assignedMidiNote)
        assertTrue(sound.playedPads.contains(2 to 95))
    }

    @Test
    fun `single pad LED color sends MIDI output packet and clears`() = runTest(testDispatcher) {
        val midi = FakeMidiSource()
        val vm = TrainerViewModel(midiInput = midi, soundEngine = FakeSoundEngine())

        vm.setPadColor(padIndex = 0, color = PadLedColor.CYAN)
        assertEquals(1, midi.sentPackets.size)
        assertArrayEquals(
            byteArrayOf(0x90.toByte(), 36, PadLedColor.CYAN.velocityValue.toByte()),
            midi.sentPackets[0].first
        )

        vm.clearAllHardwareLeds()
        assertEquals(2, midi.sentPackets.size)
        assertArrayEquals(
            byteArrayOf(0x90.toByte(), 36, 0),
            midi.sentPackets[1].first
        )

        val sound = FakeSoundEngine()
        val vmWithSound = TrainerViewModel(midiInput = midi, soundEngine = sound)
        vmWithSound.selectTestLedPad(2)
        vmWithSound.selectTestLedColor(PadLedColor.AMBER)
        vmWithSound.sendTestPadColor()
        assertTrue(sound.playedPads.contains(2 to 110))
    }

    @Test
    fun `custom chart plays note custom sound and syncs judgment to audio clock`() = runTest(testDispatcher) {
        val midi = FakeMidiSource()
        val sound = FakeSoundEngine(audioOffsetNs = -20_000_000L) // simulated 20ms audio latency offset
        var fakeNano = 10_000_000_000L

        val vm = TrainerViewModel(
            midiInput = midi,
            soundEngine = sound,
            nanoTimeProvider = { fakeNano }
        )

        val chart = CustomChart(
            name = "Custom Test",
            notes = listOf(
                ChartNoteEntry(1000L, lane = 0, sound = "kick_custom.wav"),
                ChartNoteEntry(1500L, lane = 2, sound = "snare_custom.wav")
            ),
            durationMs = 1500L
        )
        vm.loadCustomChart(chart)
        assertTrue(vm.uiState.value.isCustomChartMode)

        vm.startPlayback()
        // Count-in is 1800ms, note 0 is at 1000ms -> 2800ms after start
        fakeNano += 2_810_000_000L // +10ms past target on audio clock -> PERFECT
        vm.onPadPressed(padIndex = 0, velocity = 110, eventTimestampNanos = fakeNano)

        assertEquals(JudgmentType.PERFECT, vm.uiState.value.lastJudgment?.type)
        assertEquals(10, vm.uiState.value.lastJudgment?.deltaMs)
        assertEquals(listOf("kick_custom.wav" to 110), sound.playedCustomSounds)
        vm.stopPlayback()
    }

    @Test
    fun `note speed and judgment window settings update state accurately`() = runTest(testDispatcher) {
        val vm = TrainerViewModel(FakeMidiSource(), FakeSoundEngine())

        vm.setNoteSpeed(2.0f)
        assertEquals(2.0f, vm.uiState.value.noteSpeed, 0.001f)
        assertEquals(875, vm.uiState.value.lookaheadMs)

        vm.adjustNoteSpeed(-0.5f)
        assertEquals(1.5f, vm.uiState.value.noteSpeed, 0.001f)

        vm.applyJudgmentPreset(JudgmentPreset.STRICT)
        assertEquals(35, vm.uiState.value.judgmentWindows.perfectMs)
        assertEquals(85, vm.uiState.value.judgmentWindows.goodMs)
        assertEquals(145, vm.uiState.value.judgmentWindows.missMs)

        vm.adjustPerfectWindow(10)
        assertEquals(45, vm.uiState.value.judgmentWindows.perfectMs)
        vm.adjustMissWindow(-70) // lowers miss from 145 to 75, clamping good & perfect safely
        assertTrue(vm.uiState.value.judgmentWindows.perfectMs < vm.uiState.value.judgmentWindows.goodMs)
        assertTrue(vm.uiState.value.judgmentWindows.goodMs < vm.uiState.value.judgmentWindows.missMs)
    }

    @Test
    fun `bpm clamp, metronome toggle, and display mode work`() = runTest(testDispatcher) {
        val vm = TrainerViewModel(FakeMidiSource(), FakeSoundEngine())
        vm.adjustBpm(250)
        assertEquals(200, vm.uiState.value.bpm)
        vm.adjustBpm(-300)
        assertEquals(50, vm.uiState.value.bpm)

        val initialMetro = vm.uiState.value.isMetronomeEnabled
        vm.toggleMetronome()
        assertEquals(!initialMetro, vm.uiState.value.isMetronomeEnabled)

        assertEquals(PlayDisplayMode.PHONE, vm.uiState.value.displayMode)
        vm.toggleDisplayMode()
        assertEquals(PlayDisplayMode.JP1, vm.uiState.value.displayMode)
        vm.setDisplayMode(PlayDisplayMode.PHONE)
        assertEquals(PlayDisplayMode.PHONE, vm.uiState.value.displayMode)
    }

    @Test
    fun `bms and dtx import updates chartImportFeedback on success and failure`() = runTest(testDispatcher) {
        val vm = TrainerViewModel(FakeMidiSource(), FakeSoundEngine())

        val dtx = """
            #TITLE: Drum Exercise
            #BPM: 140
            #WAV01: kick.wav
            #WAV02: snare.wav
            #00013:010101010101
            #00012:020202020202
        """.trimIndent()

        vm.importChartContent(dtx, "exercise.dtx")
        val ok = vm.uiState.value.chartImportFeedback
        assertTrue(ok?.isSuccess == true)
        assertEquals("DTX", ok?.formatLabel)
        assertEquals("Drum Exercise", ok?.title)
        assertEquals(140.0, ok?.bpm ?: 0.0, 0.001)
        assertEquals(12, ok?.noteCount)
        assertEquals(10, ok?.previewNotes?.size)
        assertEquals(140, vm.uiState.value.bpm)

        vm.importChartContent("#TITLE Bad", "invalid.dtx")
        val fail = vm.uiState.value.chartImportFeedback
        assertTrue(fail?.isSuccess == false)
        assertEquals("DTX", fail?.formatLabel)
    }

    @Test
    fun `cc knob events learn custom controller numbers and modulate dsp parameters`() = runTest(testDispatcher) {
        val midi = FakeMidiSource()
        val sound = FakeSoundEngine()
        val vm = TrainerViewModel(midiInput = midi, soundEngine = sound)

        // Default CC 7 -> Master Volume
        midi.ccEvents.emit(MidiControlChangeEvent(channel = 0, controller = 7, value = 64, timestampNanos = 100L))
        assertEquals(64, vm.uiState.value.midiLearning.lastCcEvent?.value)
        assertEquals(64 / 127f, sound.lastMasterVolume, 0.01f)

        // Learn CC 21 for Drum Pitch
        vm.startCcLearn(CcTargetParam.DRUM_PITCH)
        midi.ccEvents.emit(MidiControlChangeEvent(channel = 1, controller = 21, value = 127, timestampNanos = 200L))
        assertEquals(21, vm.uiState.value.midiLearning.ccBindings[CcTargetParam.DRUM_PITCH]?.ccNumber)
        assertEquals(2.0f, sound.lastPitchRatio, 0.05f)

        // Direct slider adjustment for Filter Brightness
        vm.setCcParamValue(CcTargetParam.FILTER_BRIGHTNESS, 30)
        assertEquals(30 / 127f, sound.lastFilterBrightness, 0.01f)
    }

    @Test
    fun `mode switching preserves drum practice state and loads built-in practice songs`() = runTest(testDispatcher) {
        val sound = FakeSoundEngine()
        val vm = TrainerViewModel(FakeMidiSource(), sound)

        // Load user chart in Drum Practice Mode
        val userChart = CustomChart(
            name = "User Rock Beat",
            notes = listOf(ChartNoteEntry(500L, lane = 0, sound = "kick.wav")),
            durationMs = 500L
        )
        vm.loadCustomChart(userChart)

        // Switch to Song Practice Mode and select a built-in song
        vm.setAppMode(AppPracticeMode.SONG_PRACTICE)
        assertEquals(AppPracticeMode.SONG_PRACTICE, vm.uiState.value.appMode)
        val bach = BuiltInPracticeSongs.all.first { it.id == "pd_bach_minuet_g" }
        vm.selectPracticeSong(bach)
        assertEquals("바흐 - 미뉴에트 G장조", vm.uiState.value.customChart?.name)
        assertEquals(bach.bpm, vm.uiState.value.bpm)
        assertTrue(sound.preloadedSounds.isNotEmpty())

        // Switch back to Drum Practice Mode and verify user chart is preserved
        vm.setAppMode(AppPracticeMode.DRUM_PRACTICE)
        assertEquals(AppPracticeMode.DRUM_PRACTICE, vm.uiState.value.appMode)
        assertEquals("User Rock Beat", vm.uiState.value.customChart?.name)
    }

    @Test
    fun `bga settings toggle brightness and saved chart library restores cleanly on init`() = runTest(testDispatcher) {
        val fakeStorage = object : ChartLibraryStorage {
            private var stored = ScannedLibraryData(
                folderUriString = "content://com.android.externalstorage.documents/tree/primary%3ABMS",
                folderName = "MySongs",
                charts = listOf(
                    ScannedChartEntry(
                        chartUriString = "content://song1.dtx",
                        folderPath = "song1",
                        folderName = "Song1",
                        fileName = "master.dtx",
                        title = "Neon DTX",
                        bpm = 148.0,
                        formatLabel = "DTX",
                        difficultyLabel = "고급",
                        noteCount = 420,
                        bgmCount = 1,
                        bgaCount = 2
                    )
                )
            )
            override fun load() = stored
            override fun save(data: ScannedLibraryData) { stored = data }
            override fun clear() { stored = ScannedLibraryData() }
        }

        val vm = TrainerViewModel(
            midiInput = FakeMidiSource(),
            soundEngine = FakeSoundEngine(),
            chartLibraryStorage = fakeStorage
        )

        assertEquals("MySongs", vm.uiState.value.customFolderName)
        assertEquals(1, vm.uiState.value.scannedCharts.size)
        assertEquals("Neon DTX", vm.uiState.value.scannedCharts[0].title)
        assertEquals("DTX", vm.uiState.value.scannedCharts[0].formatLabel)
        assertEquals("고급", vm.uiState.value.scannedCharts[0].difficultyLabel)
        assertEquals("총 1곡을 불러왔습니다", vm.uiState.value.folderScanMessage)

        assertTrue(vm.uiState.value.isBgaEnabled)
        vm.setBgaEnabled(false)
        assertTrue(!vm.uiState.value.isBgaEnabled)

        vm.setBgaBrightness(0.8f)
        assertEquals(0.8f, vm.uiState.value.bgaBrightness, 0.001f)
        vm.adjustBgaBrightness(0.5f)
        assertEquals(1.0f, vm.uiState.value.bgaBrightness, 0.001f)
    }
}
