package com.example.songs

import com.example.rhythm.ChartJsonParser
import com.example.rhythm.ChartNoteEntry
import com.example.rhythm.CustomChart
import kotlin.math.roundToLong

/**
 * 35 built-in copyright-free practice songs:
 * - 10 original finger-drumming tracks (Hip-Hop, Funk, Rock, R&B, BPM 85..115, 37s~46s)
 * - 3 original classical-style piano/cello pieces (BPM 80..100)
 * - 20 public-domain classical arrangements (30s~1min each, piano/cello synth)
 * - 2 original synthesized hip-hop drum & bass beats (BPM 90..100)
 *
 * Each song embeds a JSON chart parsed through ChartJsonParser so the app reuses
 * the exact same falling-note renderer, RhythmJudgeEngine, and JP-1 LED pipeline.
 */
object BuiltInPracticeSongs {

    private data class BeatEntry(
        val beat: Double,
        val lane: Int,
        val sound: String
    )

    val all: List<BuiltInPracticeSong> by lazy {
        FingerDrummingOriginalSongs.all() + listOf(
            buildDawnPrelude(),
            buildLakesideAdagio(),
            buildAutumnEtude()
        ) + PublicDomainClassicalSongs.all() + listOf(
            buildSeoulLofiBreak(),
            buildNeonBoomBap()
        )
    }

    // 1. 클래식 스타일 자작곡 1 (초급, BPM 84, C major piano arpeggio + cello bass)
    private fun buildDawnPrelude(): BuiltInPracticeSong {
        val bpm = 84
        val lead = mutableListOf<BeatEntry>()
        val backing = mutableListOf<BeatEntry>()
        // C - Am - F - G progression (4 bars x 4 beats = 16 beats)
        val chords = listOf(
            Pair(48, listOf(60, 64, 67, 72)), // C
            Pair(45, listOf(57, 60, 64, 69)), // Am
            Pair(41, listOf(53, 57, 60, 65)), // F
            Pair(43, listOf(55, 59, 62, 67))  // G
        )
        chords.forEachIndexed { barIdx, (celloMidi, arpeggio) ->
            val barBeat = barIdx * 4.0
            backing.add(BeatEntry(barBeat, 0, "cello_$celloMidi"))
            backing.add(BeatEntry(barBeat + 2.0, 0, "cello_$celloMidi"))
            // 4 quarter-note playable melody steps mapped comfortably across bottom/middle pads
            arpeggio.forEachIndexed { step, midi ->
                lead.add(BeatEntry(barBeat + step.toDouble(), lane = step, sound = "piano_$midi"))
            }
        }
        // Final cadence C chord
        backing.add(BeatEntry(16.0, 0, "cello_48"))
        lead.add(BeatEntry(16.0, lane = 0, sound = "piano_60"))
        lead.add(BeatEntry(16.0, lane = 2, sound = "piano_64"))
        lead.add(BeatEntry(16.0, lane = 3, sound = "piano_67"))

        return createSong(
            id = "orig_dawn_prelude",
            title = "새벽의 프렐류드 (자작곡)",
            subtitle = "따뜻한 피아노 아르페지오 & 첼로 저음 반주",
            category = SongCategory.ORIGINAL_CLASSICAL,
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 2. 클래식 스타일 자작곡 2 (중급, BPM 90, A minor cello lead + piano chords)
    private fun buildLakesideAdagio(): BuiltInPracticeSong {
        val bpm = 90
        val lead = mutableListOf<BeatEntry>()
        val backing = mutableListOf<BeatEntry>()
        val melody = listOf(
            // Bar 1 (Am)
            BeatEntry(0.0, 2, "cello_57"), BeatEntry(1.0, 4, "cello_60"),
            BeatEntry(2.0, 6, "cello_64"), BeatEntry(3.0, 4, "cello_60"),
            // Bar 2 (F)
            BeatEntry(4.0, 1, "cello_53"), BeatEntry(5.0, 3, "cello_57"),
            BeatEntry(6.0, 5, "cello_60"), BeatEntry(6.5, 4, "cello_57"),
            BeatEntry(7.0, 3, "cello_55"),
            // Bar 3 (Dm)
            BeatEntry(8.0, 0, "cello_50"), BeatEntry(9.0, 2, "cello_53"),
            BeatEntry(10.0, 4, "cello_57"), BeatEntry(11.0, 5, "cello_60"),
            // Bar 4 (E -> Am)
            BeatEntry(12.0, 3, "cello_56"), BeatEntry(13.0, 5, "cello_59"),
            BeatEntry(14.0, 6, "cello_64"), BeatEntry(15.0, 4, "cello_57")
        )
        lead.addAll(melody)

        val roots = listOf(45, 41, 38, 40)
        val pianoTops = listOf(listOf(64, 69), listOf(60, 65), listOf(62, 65), listOf(64, 68))
        roots.forEachIndexed { barIdx, root ->
            val b = barIdx * 4.0
            backing.add(BeatEntry(b, 0, "cello_$root"))
            pianoTops[barIdx].forEach { note ->
                backing.add(BeatEntry(b + 1.0, 1, "piano_$note"))
                backing.add(BeatEntry(b + 3.0, 1, "piano_$note"))
            }
        }

        return createSong(
            id = "orig_lakeside_adagio",
            title = "호숫가의 아다지오 (자작곡)",
            subtitle = "서정적인 첼로 주선율 & 피아노 화음",
            category = SongCategory.ORIGINAL_CLASSICAL,
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 3. 클래식 스타일 자작곡 3 (중급, BPM 96, G major lyrical waltz-feel etude)
    private fun buildAutumnEtude(): BuiltInPracticeSong {
        val bpm = 96
        val lead = mutableListOf<BeatEntry>()
        val backing = mutableListOf<BeatEntry>()
        val phrases = listOf(
            // G -> Em -> C -> D (12 beats)
            Triple(43, listOf(67, 71), listOf(0.0 to (2 to 67), 1.0 to (4 to 71), 2.0 to (6 to 74))),
            Triple(40, listOf(64, 67), listOf(3.0 to (4 to 71), 4.0 to (3 to 67), 5.0 to (2 to 64))),
            Triple(48, listOf(60, 64), listOf(6.0 to (1 to 60), 7.0 to (3 to 64), 8.0 to (5 to 67))),
            Triple(50, listOf(62, 66), listOf(9.0 to (4 to 66), 10.0 to (5 to 69), 11.0 to (6 to 74)))
        )
        phrases.forEachIndexed { barIdx, (celloBass, chord, notes) ->
            val b = barIdx * 3.0
            backing.add(BeatEntry(b, 0, "cello_$celloBass"))
            chord.forEach { c ->
                backing.add(BeatEntry(b + 1.0, 1, "piano_$c"))
                backing.add(BeatEntry(b + 2.0, 1, "piano_$c"))
            }
            notes.forEach { (beat, laneAndMidi) ->
                lead.add(BeatEntry(beat, lane = laneAndMidi.first, sound = "piano_${laneAndMidi.second}"))
            }
        }
        backing.add(BeatEntry(12.0, 0, "cello_43"))
        lead.add(BeatEntry(12.0, lane = 2, sound = "piano_67"))
        lead.add(BeatEntry(12.0, lane = 6, sound = "piano_74"))

        return createSong(
            id = "orig_autumn_etude",
            title = "가을 서정 에튀드 (자작곡)",
            subtitle = "3박자 왈츠풍 피아노 연습곡 & 첼로 반주",
            category = SongCategory.ORIGINAL_CLASSICAL,
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 4. 퍼블릭 도메인 클래식 1: 바흐 - 미뉴에트 G장조 (BWV Anh. 114, BPM 92, 중급)
    private fun buildBachMinuetInG(): BuiltInPracticeSong {
        val bpm = 92
        val lead = listOf(
            // Phrase 1: D5 | G4 A4 B4 C5 | D5 | G4 | G4
            BeatEntry(0.0, 6, "piano_74"),
            BeatEntry(1.0, 1, "piano_67"), BeatEntry(1.5, 2, "piano_69"),
            BeatEntry(2.0, 3, "piano_71"), BeatEntry(2.5, 4, "piano_72"),
            BeatEntry(3.0, 6, "piano_74"),
            BeatEntry(4.0, 1, "piano_67"), BeatEntry(5.0, 1, "piano_67"),
            // Phrase 2: E5 | C5 D5 E5 F#5 | G5 | G4 | G4
            BeatEntry(6.0, 7, "piano_76"),
            BeatEntry(7.0, 4, "piano_72"), BeatEntry(7.5, 5, "piano_74"),
            BeatEntry(8.0, 7, "piano_76"), BeatEntry(8.5, 8, "piano_78"),
            BeatEntry(9.0, 9, "piano_79"),
            BeatEntry(10.0, 1, "piano_67"), BeatEntry(11.0, 1, "piano_67"),
            // Phrase 3: C5 | D5 C5 B4 A4 | B4 | C5 B4 A4 G4 | A4
            BeatEntry(12.0, 4, "piano_72"),
            BeatEntry(13.0, 5, "piano_74"), BeatEntry(13.5, 4, "piano_72"),
            BeatEntry(14.0, 3, "piano_71"), BeatEntry(14.5, 2, "piano_69"),
            BeatEntry(15.0, 3, "piano_71"),
            BeatEntry(16.0, 4, "piano_72"), BeatEntry(16.5, 3, "piano_71"),
            BeatEntry(17.0, 2, "piano_69"), BeatEntry(17.5, 1, "piano_67"),
            BeatEntry(18.0, 2, "piano_69")
        )
        val backing = listOf(
            BeatEntry(0.0, 0, "cello_43"), BeatEntry(3.0, 0, "cello_43"),
            BeatEntry(6.0, 0, "cello_48"), BeatEntry(9.0, 0, "cello_47"),
            BeatEntry(12.0, 0, "cello_48"), BeatEntry(15.0, 0, "cello_43"),
            BeatEntry(18.0, 0, "cello_50")
        )
        return createSong(
            id = "pd_bach_minuet_g",
            title = "바흐 - 미뉴에트 G장조",
            subtitle = "BWV Anh. 114 · 피아노 주선율 & 첼로 베이스",
            category = SongCategory.PUBLIC_DOMAIN_CLASSICAL,
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 5. 퍼블릭 도메인 클래식 2: 베토벤 - 환희의 송가 (교향곡 9번, BPM 96, 초급)
    private fun buildBeethovenOdeToJoy(): BuiltInPracticeSong {
        val bpm = 96
        // D major: F#4(66), G4(67), A4(69), E4(64), D4(62)
        val notesMidi = listOf(
            66, 66, 67, 69,
            69, 67, 66, 64,
            62, 62, 64, 66,
            66, 64, 64,
            66, 66, 67, 69,
            69, 67, 66, 64,
            62, 62, 64, 66,
            64, 62, 62
        )
        val beats = listOf(
            0.0, 1.0, 2.0, 3.0,
            4.0, 5.0, 6.0, 7.0,
            8.0, 9.0, 10.0, 11.0,
            12.0, 13.5, 14.0,
            16.0, 17.0, 18.0, 19.0,
            20.0, 21.0, 22.0, 23.0,
            24.0, 25.0, 26.0, 27.0,
            28.0, 29.5, 30.0
        )
        fun laneForMidi(midi: Int): Int = when (midi) {
            62 -> 0
            64 -> 1
            66 -> 2
            67 -> 4
            69 -> 5
            else -> 2
        }
        val lead = beats.zip(notesMidi).map { (beat, midi) ->
            BeatEntry(beat = beat, lane = laneForMidi(midi), sound = "piano_$midi")
        }
        val backing = listOf(
            BeatEntry(0.0, 0, "cello_50"), BeatEntry(4.0, 0, "cello_45"),
            BeatEntry(8.0, 0, "cello_50"), BeatEntry(12.0, 0, "cello_45"),
            BeatEntry(16.0, 0, "cello_50"), BeatEntry(20.0, 0, "cello_45"),
            BeatEntry(24.0, 0, "cello_50"), BeatEntry(28.0, 0, "cello_45"),
            BeatEntry(30.0, 0, "cello_50")
        )
        return createSong(
            id = "pd_beethoven_ode_to_joy",
            title = "베토벤 - 환희의 송가",
            subtitle = "교향곡 9번 주선율 · 초급 4비트 리듬 편곡",
            category = SongCategory.PUBLIC_DOMAIN_CLASSICAL,
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 6. 저작권 없는 힙합 비트 1 (초급, BPM 90, 로파이 드럼 & 서브 베이스)
    private fun buildSeoulLofiBreak(): BuiltInPracticeSong {
        val bpm = 90
        val lead = mutableListOf<BeatEntry>()
        val backing = mutableListOf<BeatEntry>()
        for (bar in 0 until 4) {
            val b = bar * 4.0
            // Playable main drum + bass hits
            lead.add(BeatEntry(b + 0.0, 0, "drum_kick"))
            lead.add(BeatEntry(b + 1.0, 2, "drum_snare"))
            lead.add(BeatEntry(b + 2.0, 0, "drum_kick"))
            lead.add(BeatEntry(b + 2.5, 0, "drum_kick"))
            lead.add(BeatEntry(b + 3.0, 2, "drum_snare"))
            lead.add(BeatEntry(b + 3.5, 4, "drum_chh"))

            // Backing hi-hats & synthesized sub bass
            for (h in 0 until 8) {
                backing.add(BeatEntry(b + h * 0.5, 4, "drum_chh"))
            }
            val bassNote = if (bar % 2 == 0) 40 else 43 // E2 / G2
            backing.add(BeatEntry(b + 0.0, 13, "bass_$bassNote"))
            backing.add(BeatEntry(b + 2.0, 13, "bass_${bassNote + 2}"))
        }
        return createSong(
            id = "hiphop_seoul_lofi",
            title = "서울 로파이 브레이크 (자작 비트)",
            subtitle = "직접 합성한 킥·스네어·로파이 서브 베이스",
            category = SongCategory.HIP_HOP_BEAT,
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 7. 저작권 없는 힙합 비트 2 (고급, BPM 98, 붐뱁 16비트 + 808 베이스라인)
    private fun buildNeonBoomBap(): BuiltInPracticeSong {
        val bpm = 98
        val lead = mutableListOf<BeatEntry>()
        val backing = mutableListOf<BeatEntry>()
        for (bar in 0 until 4) {
            val b = bar * 4.0
            lead.add(BeatEntry(b + 0.0, 0, "drum_kick"))
            lead.add(BeatEntry(b + 0.0, 4, "drum_chh"))
            lead.add(BeatEntry(b + 0.75, 0, "drum_kick"))
            lead.add(BeatEntry(b + 1.0, 2, "drum_snare"))
            lead.add(BeatEntry(b + 1.5, 4, "drum_chh"))
            lead.add(BeatEntry(b + 2.25, 0, "drum_kick"))
            lead.add(BeatEntry(b + 2.75, 5, "drum_ohh"))
            lead.add(BeatEntry(b + 3.0, 2, "drum_snare"))
            lead.add(BeatEntry(b + 3.0, 3, "drum_clap"))
            lead.add(BeatEntry(b + 3.5, 1, "drum_rim"))

            val root = if (bar < 2) 36 else 39 // C2 / Eb2
            backing.add(BeatEntry(b + 0.0, 13, "bass_$root"))
            backing.add(BeatEntry(b + 0.75, 13, "bass_$root"))
            backing.add(BeatEntry(b + 2.25, 13, "bass_${root + 5}"))
        }
        return createSong(
            id = "hiphop_neon_boombap",
            title = "네온 붐뱁 그루브 (자작 비트)",
            subtitle = "16비트 킥 바운스 & 808 베이스라인",
            category = SongCategory.HIP_HOP_BEAT,
            difficulty = SongDifficulty.ADVANCED,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    private fun createSong(
        id: String,
        title: String,
        subtitle: String,
        category: SongCategory,
        difficulty: SongDifficulty,
        bpm: Int,
        lead: List<BeatEntry>,
        backing: List<BeatEntry>
    ): BuiltInPracticeSong {
        val msPerBeat = 60_000.0 / bpm.toDouble()
        val jsonBuilder = StringBuilder("[\n")
        val sortedLead = lead.sortedWith(compareBy<BeatEntry> { it.beat }.thenBy { it.lane })
        sortedLead.forEachIndexed { idx, entry ->
            val timeMs = (entry.beat * msPerBeat).roundToLong()
            val comma = if (idx < sortedLead.lastIndex) "," else ""
            jsonBuilder.append("""  {"time_ms": $timeMs, "lane": ${entry.lane}, "sound": "${entry.sound}"}$comma""")
            jsonBuilder.append('\n')
        }
        jsonBuilder.append("]")
        val jsonText = jsonBuilder.toString()

        val parsedChart = ChartJsonParser.parse(jsonText, title).getOrThrow().copy(
            bpm = bpm.toDouble(),
            formatLabel = "내장 곡"
        )
        val backingEntries = backing
            .map { entry ->
                ChartNoteEntry(
                    timeMs = (entry.beat * msPerBeat).roundToLong(),
                    lane = entry.lane,
                    sound = entry.sound
                )
            }
            .sortedBy { it.timeMs }

        return BuiltInPracticeSong(
            id = id,
            title = title,
            subtitle = subtitle,
            category = category,
            difficulty = difficulty,
            bpm = bpm,
            chartJson = jsonText,
            chart = parsedChart,
            backingNotes = backingEntries
        )
    }
}
