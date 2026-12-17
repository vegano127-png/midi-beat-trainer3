package com.example.rhythm

import androidx.compose.ui.graphics.ImageBitmap
import com.example.audio.AudioClockStatus
import com.example.audio.CustomAudioLoadStatus
import com.example.learning.MidiLearningUiState
import com.example.midi.MidiLedMode
import com.example.midi.MidiStatus
import com.example.midi.PadLedColor
import com.example.songs.BuiltInPracticeSongs
import com.example.songs.SongPracticeUiState

enum class AppPracticeMode(val label: String) {
    DRUM_PRACTICE("드럼 연습 모드"),
    MIDI_LEARNING("MIDI 학습 모드"),
    SONG_PRACTICE("일반 연습곡 모드")
}

enum class JudgmentType(val label: String, val points: Int) {
    PERFECT("퍼펙트", 100),
    GOOD("굿", 50),
    MISS("미스", 0)
}

data class JudgmentWindows(
    val perfectMs: Int = 110,
    val goodMs: Int = 170,
    val missMs: Int = 240
) {
    fun withPerfect(ms: Int): JudgmentWindows {
        val p = ms.coerceIn(15, 200)
        val g = maxOf(goodMs, p + 10).coerceAtMost(280)
        val m = maxOf(missMs, g + 10).coerceAtMost(380)
        return JudgmentWindows(perfectMs = p, goodMs = g, missMs = m)
    }

    fun withGood(ms: Int): JudgmentWindows {
        val g = ms.coerceIn(25, 280)
        val p = minOf(perfectMs, g - 10).coerceAtLeast(15)
        val m = maxOf(missMs, g + 10).coerceAtMost(380)
        return JudgmentWindows(perfectMs = p, goodMs = g, missMs = m)
    }

    fun withMiss(ms: Int): JudgmentWindows {
        val m = ms.coerceIn(35, 380)
        val g = minOf(goodMs, m - 10).coerceAtLeast(25)
        val p = minOf(perfectMs, g - 10).coerceAtLeast(15)
        return JudgmentWindows(perfectMs = p, goodMs = g, missMs = m)
    }
}

enum class JudgmentPreset(val label: String, val windows: JudgmentWindows) {
    STRICT("엄격", JudgmentWindows(perfectMs = 70, goodMs = 125, missMs = 185)),
    STANDARD("표준", JudgmentWindows(perfectMs = 110, goodMs = 170, missMs = 240)),
    RELAXED("여유", JudgmentWindows(perfectMs = 150, goodMs = 220, missMs = 300))
}

data class JudgmentFeedback(
    val id: Long,
    val type: JudgmentType,
    val deltaMs: Int?, // negative = early, positive = late, null = missed unhit
    val padIndex: Int,
    val soundName: String? = null,
    val combo: Int = 0,
    val perfectStreak: Int = 0
)

data class PatternNote(
    val beatOffset: Double,
    val padIndex: Int
)

data class DrumPattern(
    val id: String,
    val name: String,
    val subtitle: String,
    val totalBeats: Int,
    val notes: List<PatternNote>
)

data class ActiveFallingNote(
    val id: Long,
    val padIndex: Int,
    val targetBeat: Double,
    val progress: Float, // 0f = top of highway, 1f = hit line
    val timeUntilHitMs: Double,
    val soundName: String? = null
)

data class ScoreStats(
    val score: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val perfectCount: Int = 0,
    val goodCount: Int = 0,
    val missCount: Int = 0
) {
    val totalJudged: Int get() = perfectCount + goodCount + missCount
    val accuracyPercent: Int
        get() {
            if (totalJudged == 0) return 100
            val weighted = (perfectCount * 100) + (goodCount * 60)
            return (weighted / totalJudged).coerceIn(0, 100)
        }
}

data class PadVisualState(
    val isLit: Boolean = false,
    val intensity: Float = 0f,
    val isUpcomingCue: Boolean = false,
    val assignedMidiNote: Int = 36,
    val lastJudgmentType: JudgmentType? = null,
    val flashCombo: Int = 0,
    val flashBurstId: Long = 0L
)

enum class PlayDisplayMode(val label: String) {
    PHONE("휴대폰"),
    JP1("JP-1")
}

data class ChartImportFeedback(
    val isSuccess: Boolean,
    val message: String,
    val fileName: String,
    val formatLabel: String,
    val title: String = "",
    val bpm: Double = 0.0,
    val noteCount: Int = 0,
    val bgmCount: Int = 0,
    val bgaCount: Int = 0,
    val previewNotes: List<ChartNoteEntry> = emptyList()
)

data class DrumTrainerUiState(
    val appMode: AppPracticeMode = AppPracticeMode.DRUM_PRACTICE,
    val displayMode: PlayDisplayMode = PlayDisplayMode.PHONE,
    val isPlaying: Boolean = false,
    val bpm: Int = 100,
    val noteSpeed: Float = 1.0f,
    val lookaheadMs: Int = 1750,
    val judgmentWindows: JudgmentWindows = JudgmentWindows(),
    val judgmentOffsetMs: Int = 0,
    val isMetronomeEnabled: Boolean = true,
    val currentBeatInBar: Int = 0,
    val isCountIn: Boolean = false,
    val selectedPattern: DrumPattern = StarterPatterns.all.first(),
    val availablePatterns: List<DrumPattern> = StarterPatterns.all,
    val isCustomChartMode: Boolean = false,
    val customChart: CustomChart? = null,
    val customFolderName: String? = null,
    val savedChartFolderUri: String? = null,
    val scannedCharts: List<ScannedChartEntry> = emptyList(),
    val selectedScannedChartUri: String? = null,
    val isScanningFolder: Boolean = false,
    val folderScanMessage: String? = null,
    val customAudioStatus: CustomAudioLoadStatus = CustomAudioLoadStatus(),
    val customChartError: String? = null,
    val chartImportFeedback: ChartImportFeedback? = null,
    val isAutoPlayEnabled: Boolean = false,
    val chartElapsedMs: Long = 0L,
    val chartDurationMs: Long = 0L,
    val isBgaEnabled: Boolean = true,
    val bgaBrightness: Float = 0.5f,
    val activeBgaImages: List<ImageBitmap> = emptyList(),
    val activeBgaVideoPath: String? = null,
    val hasActiveBgaMedia: Boolean = false,
    val fallingNotes: List<ActiveFallingNote> = emptyList(),
    val padStates: Map<Int, PadVisualState> = emptyMap(),
    val lastJudgment: JudgmentFeedback? = null,
    val stats: ScoreStats = ScoreStats(),
    val midiStatus: MidiStatus = MidiStatus(),
    val selectedPreset: MidiMapPreset = MidiMapPreset.MPC_STANDARD,
    val learningPadIndex: Int? = null,
    val isHardwareLedEnabled: Boolean = true,
    val ledMode: MidiLedMode = MidiLedMode.NOTE_VELOCITY,
    val ledChannel: Int = 0,
    val testLedPadIndex: Int = 0,
    val testLedColor: PadLedColor = PadLedColor.PAD_RED,
    val isAudioReady: Boolean = false,
    val audioClockStatus: AudioClockStatus = AudioClockStatus(),
    val midiLearning: MidiLearningUiState = MidiLearningUiState(),
    val songPractice: SongPracticeUiState = SongPracticeUiState(
        songs = BuiltInPracticeSongs.all,
        selectedSong = BuiltInPracticeSongs.all.firstOrNull()
    )
)
