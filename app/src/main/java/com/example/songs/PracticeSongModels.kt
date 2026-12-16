package com.example.songs

import com.example.rhythm.ChartNoteEntry
import com.example.rhythm.CustomChart

enum class SongCategory(val label: String) {
    FINGER_DRUMMING("핑거 드러밍 연습곡"),
    ORIGINAL_CLASSICAL("클래식 스타일 자작곡"),
    PUBLIC_DOMAIN_CLASSICAL("퍼블릭 도메인 클래식"),
    HIP_HOP_BEAT("힙합 비트")
}

enum class SongDifficulty(val label: String) {
    BEGINNER("초급"),
    INTERMEDIATE("중급"),
    ADVANCED("고급")
}

data class BuiltInPracticeSong(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: SongCategory,
    val difficulty: SongDifficulty,
    val bpm: Int,
    val chartJson: String,
    val chart: CustomChart,
    val backingNotes: List<ChartNoteEntry>
) {
    val allSoundKeys: Set<String>
        get() = chart.referencedSounds + backingNotes.mapNotNull { it.sound.takeIf(String::isNotBlank) }
}

data class SongPracticeUiState(
    val songs: List<BuiltInPracticeSong> = emptyList(),
    val selectedSong: BuiltInPracticeSong? = null,
    val isAccompanimentEnabled: Boolean = true
)
