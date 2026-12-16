package com.example.songs

import com.example.rhythm.ChartJsonParser
import com.example.rhythm.ChartNoteEntry
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal data class SongBeatNote(
    val beat: Double,
    val lane: Int,
    val sound: String
)

/**
 * 20 public-domain classical arrangements (each ~35s-46s long), rendered via
 * built-in synthesized piano & cello voices and reused ChartJsonParser/RhythmHighway/RhythmJudgeEngine.
 */
internal object PublicDomainClassicalSongs {

    fun all(): List<BuiltInPracticeSong> = listOf(
        buildChopsticks(),
        buildFurElise(),
        buildCanonInD(),
        buildBeethovenTurkishMarch(),
        buildBachMinuetInG(),
        buildBeethovenOdeToJoy(),
        buildTwinkleVariations(),
        buildSchubertAveMaria(),
        buildMendelssohnSpringSong(),
        buildSchumannTraumerei(),
        buildLisztLiebestraum(),
        buildMoonlightSonata(),
        buildSchubertSerenade(),
        buildBrahmsHungarianDance5(),
        buildBizetCarmenOverture(),
        buildRossiniWilliamTell(),
        buildVivaldiSpring(),
        buildBachToccataAndFugue(),
        buildMozartTurkishMarch(),
        buildJoyToTheWorld()
    )

    // 1. 젓가락 행진곡 (Chopsticks) - 초급
    private fun buildChopsticks(): BuiltInPracticeSong {
        val bpm = 96
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        // 20 x 3-beat waltz bars = 60 beats (~37.5s)
        val barPairs = listOf(
            65 to 67, 65 to 67, 65 to 67, 65 to 67, // F+G
            64 to 67, 64 to 67, 64 to 67, 64 to 67, // E+G
            62 to 71, 62 to 71, 62 to 71, 60 to 72, // D+B -> C+C
            65 to 67, 65 to 67, 64 to 67, 64 to 67,
            62 to 71, 62 to 71, 60 to 72, 60 to 72
        )
        val bassRoots = listOf(43, 43, 48, 48, 43, 48, 43, 43, 43, 48)
        barPairs.forEachIndexed { barIdx, (low, high) ->
            val b = barIdx * 3.0
            lead.add(SongBeatNote(b + 0.0, 1, "piano_$low"))
            lead.add(SongBeatNote(b + 1.0, 2, "piano_$high"))
            lead.add(SongBeatNote(b + 2.0, 2, "piano_$high"))

            val bass = bassRoots[barIdx % bassRoots.size]
            backing.add(SongBeatNote(b + 0.0, 0, "cello_$bass"))
            backing.add(SongBeatNote(b + 1.0, 4, "piano_${bass + 12}"))
            backing.add(SongBeatNote(b + 2.0, 4, "piano_${bass + 16}"))
        }
        lead.add(SongBeatNote(60.0, 0, "piano_60"))
        backing.add(SongBeatNote(60.0, 0, "cello_48"))

        return buildSong(
            id = "pd_chopsticks",
            title = "젓가락 행진곡 (Chopsticks)",
            subtitle = "경쾌한 3박자 피아노 멜로디 & 첼로 왈츠 반주",
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 2. 엘리제를 위하여 (Für Elise) - 초급
    private fun buildFurElise(): BuiltInPracticeSong {
        val bpm = 88
        val motif = listOf(
            // Phrase 1 (0..11)
            0.0 to 76, 0.5 to 75, 1.0 to 76, 1.5 to 75, 2.0 to 76, 2.5 to 71, 3.0 to 74, 3.5 to 72, 4.0 to 69,
            5.0 to 60, 5.5 to 64, 6.0 to 69, 6.5 to 71,
            7.5 to 64, 8.0 to 68, 8.5 to 71, 9.0 to 72,
            10.0 to 64,
            // Phrase 2 (11..21)
            11.0 to 76, 11.5 to 75, 12.0 to 76, 12.5 to 75, 13.0 to 76, 13.5 to 71, 14.0 to 74, 14.5 to 72, 15.0 to 69,
            16.0 to 60, 16.5 to 64, 17.0 to 69, 17.5 to 71,
            18.5 to 64, 19.0 to 72, 19.5 to 71, 20.0 to 69
        )
        val bridge = listOf(
            0.0 to 71, 0.5 to 72, 1.0 to 74, 1.5 to 76,
            2.5 to 67, 3.0 to 77, 3.5 to 76, 4.0 to 74,
            5.0 to 65, 5.5 to 76, 6.0 to 74, 6.5 to 72,
            7.5 to 64, 8.0 to 74, 8.5 to 72, 9.0 to 71
        )
        val lead = mutableListOf<SongBeatNote>()
        motif.forEach { (b, m) -> lead.add(SongBeatNote(b, laneByPitch(m, 60, 77), "piano_$m")) }
        bridge.forEach { (b, m) -> lead.add(SongBeatNote(22.0 + b, laneByPitch(m, 60, 77), "piano_$m")) }
        motif.forEach { (b, m) -> lead.add(SongBeatNote(33.0 + b, laneByPitch(m, 60, 77), "piano_$m")) }

        val backing = mutableListOf<SongBeatNote>()
        val celloLine = listOf(
            4.0 to 45, 7.5 to 40, 10.0 to 45,
            15.0 to 45, 18.5 to 40, 20.0 to 45,
            24.5 to 48, 27.0 to 43, 29.5 to 45, 31.0 to 40,
            37.0 to 45, 40.5 to 40, 44.0 to 45, 48.0 to 40, 53.0 to 45
        )
        celloLine.forEach { (b, m) ->
            backing.add(SongBeatNote(b, 0, "cello_$m"))
            backing.add(SongBeatNote(b + 1.0, 1, "piano_${m + 12}"))
            backing.add(SongBeatNote(b + 2.0, 2, "piano_${m + 19}"))
        }

        return buildSong(
            id = "pd_fur_elise",
            title = "엘리제를 위하여 (Für Elise)",
            subtitle = "베토벤 바가텔 주선율 피아노 & 첼로 편곡",
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 3. 캐논 변주곡 (Canon in D) 짧은 버전 - 중급
    private fun buildCanonInD(): BuiltInPracticeSong {
        val bpm = 84
        // Progression in D: D(50), A(45), Bm(47), F#m(42), G(43), D(38), G(43), A(45)
        val bassRoots = listOf(50, 45, 47, 42, 43, 38, 43, 45)
        val section1Melody = listOf(
            78, 76, 74, 73, 71, 69, 71, 73 // F#5 E5 D5 C#5 B4 A4 B4 C#5
        )
        val section2Var = listOf(
            74, 78, 81, 79, 78, 74, 78, 76,
            74, 71, 74, 69, 67, 71, 69, 67,
            66, 69, 74, 73, 74, 71, 69, 71,
            74, 78, 76, 74, 71, 69, 71, 73
        )
        val section3Runs = listOf(
            74, 73, 74, 62, 61, 69, 62, 66,
            62, 64, 66, 74, 73, 76, 74, 78,
            79, 78, 76, 74, 73, 71, 69, 67,
            66, 64, 67, 66, 64, 62, 61, 64
        )

        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()

        // Cycle 1 (0..16 beats, 2 beats per chord)
        section1Melody.forEachIndexed { i, midi ->
            lead.add(SongBeatNote(i * 2.0, laneByPitch(midi, 61, 81), "piano_$midi"))
        }
        // Cycle 2 (16..32 beats, 0.5 beat 8ths)
        section2Var.forEachIndexed { i, midi ->
            lead.add(SongBeatNote(16.0 + i * 0.5, laneByPitch(midi, 61, 81), "piano_$midi"))
        }
        // Cycle 3 (32..48 beats, flowing 8ths)
        section3Runs.forEachIndexed { i, midi ->
            lead.add(SongBeatNote(32.0 + i * 0.5, laneByPitch(midi, 61, 81), "cello_$midi"))
        }
        // Cycle 4 climax (48..64 beats)
        section2Var.forEachIndexed { i, midi ->
            lead.add(SongBeatNote(48.0 + i * 0.5, laneByPitch(midi, 61, 81), "piano_$midi"))
        }
        lead.add(SongBeatNote(64.0, 2, "piano_74"))

        for (cycle in 0 until 4) {
            val baseBeat = cycle * 16.0
            bassRoots.forEachIndexed { idx, root ->
                val b = baseBeat + idx * 2.0
                backing.add(SongBeatNote(b, 0, "cello_$root"))
                backing.add(SongBeatNote(b + 0.5, 1, "piano_${root + 12}"))
                backing.add(SongBeatNote(b + 1.0, 2, "piano_${root + 16}"))
                backing.add(SongBeatNote(b + 1.5, 1, "piano_${root + 19}"))
            }
        }
        backing.add(SongBeatNote(64.0, 0, "cello_38"))

        return buildSong(
            id = "pd_canon_in_d",
            title = "캐논 변주곡 (Canon in D, 짧은 버전)",
            subtitle = "파헬벨 8마디 순환 화음 & 점진적 변주",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 4. 터키 행진곡 (베토벤 아테네의 폐허, 짧은 버전) - 중급
    private fun buildBeethovenTurkishMarch(): BuiltInPracticeSong {
        val bpm = 98
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        // Crisp Bb major march motif (transposed comfortably around C/F)
        val phraseA = listOf(
            0.0 to 67, 0.5 to 69, 1.0 to 70, 1.5 to 69, 2.0 to 67, 2.5 to 65, 3.0 to 64, 3.5 to 65,
            4.0 to 67, 5.0 to 60, 6.0 to 67, 6.5 to 69, 7.0 to 70, 7.5 to 69,
            8.0 to 67, 8.5 to 65, 9.0 to 64, 9.5 to 65, 10.0 to 67, 11.0 to 60,
            12.0 to 69, 12.5 to 70, 13.0 to 72, 13.5 to 74, 14.0 to 72, 14.5 to 70, 15.0 to 69, 15.5 to 67
        )
        for (rep in 0 until 4) {
            val offset = rep * 16.0
            val inst = if (rep % 2 == 0) "piano" else "cello"
            phraseA.forEach { (b, midi) ->
                val pitch = if (rep == 2) midi + 5 else midi
                lead.add(SongBeatNote(offset + b, laneByPitch(pitch, 60, 79), "${inst}_$pitch"))
            }
            for (beat in 0 until 16) {
                val root = if (beat % 4 < 2) 48 else 43
                backing.add(SongBeatNote(offset + beat, 0, if (beat % 2 == 0) "cello_$root" else "piano_${root + 12}"))
            }
        }
        lead.add(SongBeatNote(64.0, 2, "piano_72"))
        backing.add(SongBeatNote(64.0, 0, "cello_48"))

        return buildSong(
            id = "pd_beethoven_turkish_march",
            title = "터키 행진곡 (짧은 버전)",
            subtitle = "베토벤 경쾌한 행진곡 리듬 · 피아노 & 첼로",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 5. 미뉴에트 G장조 (Bach Minuet) - 초급
    private fun buildBachMinuetInG(): BuiltInPracticeSong {
        val bpm = 92
        val partA = listOf(
            0.0 to 74, 1.0 to 67, 1.5 to 69, 2.0 to 71, 2.5 to 72, 3.0 to 74, 4.0 to 67, 5.0 to 67,
            6.0 to 76, 7.0 to 72, 7.5 to 74, 8.0 to 76, 8.5 to 78, 9.0 to 79, 10.0 to 67, 11.0 to 67,
            12.0 to 72, 13.0 to 74, 13.5 to 72, 14.0 to 71, 14.5 to 69,
            15.0 to 71, 16.0 to 72, 16.5 to 71, 17.0 to 69, 17.5 to 67,
            18.0 to 66, 19.0 to 67, 19.5 to 69, 20.0 to 71, 20.5 to 67, 21.0 to 69
        )
        val partB = listOf(
            0.0 to 79, 1.0 to 74, 1.5 to 72, 2.0 to 71, 2.5 to 69, 3.0 to 67, 4.0 to 69, 5.0 to 71,
            6.0 to 72, 7.0 to 74, 7.5 to 72, 8.0 to 71, 8.5 to 69, 9.0 to 67, 10.0 to 66, 11.0 to 67,
            12.0 to 74, 13.0 to 67, 13.5 to 69, 14.0 to 71, 14.5 to 72, 15.0 to 74, 16.0 to 67, 17.0 to 67
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()

        partA.forEach { (b, m) -> lead.add(SongBeatNote(b, laneByPitch(m, 66, 79), "piano_$m")) }
        partA.forEach { (b, m) -> lead.add(SongBeatNote(22.0 + b, laneByPitch(m, 66, 79), "piano_$m")) }
        partB.forEach { (b, m) -> lead.add(SongBeatNote(44.0 + b, laneByPitch(m, 66, 79), "piano_$m")) }
        lead.add(SongBeatNote(62.0, 1, "piano_67"))

        val celloPattern = listOf(43, 47, 48, 43, 48, 43, 50, 43)
        for (bar in 0 until 21) {
            val root = celloPattern[bar % celloPattern.size]
            backing.add(SongBeatNote(bar * 3.0, 0, "cello_$root"))
            backing.add(SongBeatNote(bar * 3.0 + 1.5, 1, "cello_${root + 7}"))
        }

        return buildSong(
            id = "pd_bach_minuet_g",
            title = "바흐 - 미뉴에트 G장조",
            subtitle = "BWV Anh. 114 · 우아한 3박자 피아노 & 첼로 대위법",
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 6. 환희의 송가 (Ode to Joy) - 초급
    private fun buildBeethovenOdeToJoy(): BuiltInPracticeSong {
        val bpm = 96
        val line1 = listOf(
            0.0 to 66, 1.0 to 66, 2.0 to 67, 3.0 to 69,
            4.0 to 69, 5.0 to 67, 6.0 to 66, 7.0 to 64,
            8.0 to 62, 9.0 to 62, 10.0 to 64, 11.0 to 66,
            12.0 to 66, 13.5 to 64, 14.0 to 64,
            16.0 to 66, 17.0 to 66, 18.0 to 67, 19.0 to 69,
            20.0 to 69, 21.0 to 67, 22.0 to 66, 23.0 to 64,
            24.0 to 62, 25.0 to 62, 26.0 to 64, 27.0 to 66,
            28.0 to 64, 29.5 to 62, 30.0 to 62
        )
        val line2 = listOf(
            32.0 to 64, 33.0 to 64, 34.0 to 66, 35.0 to 62,
            36.0 to 64, 37.0 to 66, 37.5 to 67, 38.0 to 66, 39.0 to 62,
            40.0 to 64, 41.0 to 66, 41.5 to 67, 42.0 to 66, 43.0 to 64,
            44.0 to 62, 45.0 to 64, 46.0 to 57,
            48.0 to 66, 49.0 to 66, 50.0 to 67, 51.0 to 69,
            52.0 to 69, 53.0 to 67, 54.0 to 66, 55.0 to 64,
            56.0 to 62, 57.0 to 62, 58.0 to 64, 59.0 to 66,
            60.0 to 64, 61.5 to 62, 62.0 to 62
        )
        val lead = (line1 + line2).map { (b, m) ->
            SongBeatNote(b, laneByPitch(m, 57, 69), "piano_$m")
        }
        val backing = mutableListOf<SongBeatNote>()
        for (bar in 0 until 16) {
            val b = bar * 4.0
            val bass = if (bar % 2 == 0) 50 else 45
            backing.add(SongBeatNote(b, 0, "cello_$bass"))
            backing.add(SongBeatNote(b + 2.0, 0, "cello_${bass - 12}"))
            backing.add(SongBeatNote(b + 1.0, 2, "piano_${bass + 12}"))
            backing.add(SongBeatNote(b + 3.0, 2, "piano_${bass + 16}"))
        }
        return buildSong(
            id = "pd_beethoven_ode_to_joy",
            title = "베토벤 - 환희의 송가",
            subtitle = "교향곡 9번 전체 테마 · 초급 피아노 & 첼로 합주",
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 7. 작은 별 변주곡 (Twinkle Twinkle Variations) - 초급
    private fun buildTwinkleVariations(): BuiltInPracticeSong {
        val bpm = 92
        val theme = listOf(
            0.0 to 60, 1.0 to 60, 2.0 to 67, 3.0 to 67, 4.0 to 69, 5.0 to 69, 6.0 to 67,
            8.0 to 65, 9.0 to 65, 10.0 to 64, 11.0 to 64, 12.0 to 62, 13.0 to 62, 14.0 to 60,
            16.0 to 67, 17.0 to 67, 18.0 to 65, 19.0 to 65, 20.0 to 64, 21.0 to 64, 22.0 to 62,
            24.0 to 67, 25.0 to 67, 26.0 to 65, 27.0 to 65, 28.0 to 64, 29.0 to 64, 30.0 to 62
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        // Theme
        theme.forEach { (b, m) -> lead.add(SongBeatNote(b, laneByPitch(m, 60, 72), "piano_$m")) }
        // Variation 1 (8th-note ornamented repetition)
        theme.forEach { (b, m) ->
            lead.add(SongBeatNote(32.0 + b, laneByPitch(m, 60, 72), "piano_$m"))
            lead.add(SongBeatNote(32.5 + b, laneByPitch(m + 2, 60, 72), "piano_${m + 2}"))
        }
        lead.add(SongBeatNote(64.0, 0, "piano_60"))

        val bassCycle = listOf(48, 48, 41, 48, 43, 48, 43, 48)
        for (i in 0 until 16) {
            val root = bassCycle[i % bassCycle.size]
            backing.add(SongBeatNote(i * 4.0, 0, "cello_$root"))
            backing.add(SongBeatNote(i * 4.0 + 2.0, 1, "cello_${root + 7}"))
        }

        return buildSong(
            id = "pd_twinkle_variations",
            title = "작은 별 변주곡 (Twinkle Variations)",
            subtitle = "모차르트 원곡 테마 & 8분음표 변주",
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 8. 아베 마리아 (Ave Maria, Schubert) - 중급
    private fun buildSchubertAveMaria(): BuiltInPracticeSong {
        val bpm = 80
        val melody = listOf(
            0.0 to 72, 2.0 to 71, 2.5 to 72, 3.0 to 74, 4.0 to 72,
            6.0 to 69, 6.5 to 72, 7.0 to 76, 7.5 to 74, 8.0 to 72,
            10.0 to 74, 10.5 to 76, 11.0 to 77, 12.0 to 76, 13.0 to 74, 14.0 to 72,
            16.0 to 74, 17.0 to 72, 17.5 to 71, 18.0 to 69, 19.0 to 67,
            20.0 to 72, 22.0 to 74, 23.0 to 76, 24.0 to 77, 25.0 to 76, 26.0 to 74,
            28.0 to 72, 30.0 to 71, 32.0 to 72
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        melody.forEach { (b, m) -> lead.add(SongBeatNote(b, laneByPitch(m, 67, 77), "cello_$m")) }
        melody.forEach { (b, m) -> lead.add(SongBeatNote(28.0 + b, laneByPitch(m, 67, 77), "piano_$m")) }

        // Flowing harp-like triplet/eighth piano arpeggio underneath sustained cello bass
        val chords = listOf(
            listOf(48, 60, 64, 67),
            listOf(43, 59, 62, 67),
            listOf(45, 60, 64, 69),
            listOf(41, 60, 65, 69)
        )
        for (bar in 0 until 15) {
            val chord = chords[bar % chords.size]
            val b = bar * 4.0
            backing.add(SongBeatNote(b, 0, "cello_${chord[0]}"))
            for (step in 0 until 8) {
                val note = chord[1 + (step % 3)]
                backing.add(SongBeatNote(b + step * 0.5, 1, "piano_$note"))
            }
        }

        return buildSong(
            id = "pd_ave_maria_schubert",
            title = "아베 마리아 (Ave Maria, 슈베르트)",
            subtitle = "서정적인 첼로 선율과 부드러운 피아노 아르페지오",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 9. 봄의 노래 (Spring Song, Mendelssohn) - 초급
    private fun buildMendelssohnSpringSong(): BuiltInPracticeSong {
        val bpm = 90
        val motif = listOf(
            0.0 to 67, 1.0 to 72, 1.5 to 71, 2.0 to 69, 2.5 to 67, 3.0 to 64, 4.0 to 67,
            6.0 to 69, 7.0 to 71, 7.5 to 72, 8.0 to 74, 9.0 to 72, 10.0 to 69, 11.0 to 67,
            12.0 to 64, 13.0 to 67, 13.5 to 69, 14.0 to 72, 15.0 to 76, 16.0 to 74, 17.0 to 72, 18.0 to 71, 19.0 to 72
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        for (rep in 0 until 3) {
            val off = rep * 20.0
            motif.forEach { (b, m) ->
                lead.add(SongBeatNote(off + b, laneByPitch(m, 64, 76), "piano_$m"))
            }
        }
        for (bar in 0 until 15) {
            val b = bar * 4.0
            val bass = if (bar % 2 == 0) 48 else 43
            backing.add(SongBeatNote(b, 0, "cello_$bass"))
            backing.add(SongBeatNote(b + 1.0, 1, "piano_${bass + 12}"))
            backing.add(SongBeatNote(b + 2.0, 2, "piano_${bass + 16}"))
            backing.add(SongBeatNote(b + 3.0, 1, "piano_${bass + 19}"))
        }
        return buildSong(
            id = "pd_spring_song_mendelssohn",
            title = "봄의 노래 (Spring Song, 멘델스존)",
            subtitle = "무언가 Op.62-6 · 포근한 아르페지오와 맑은 선율",
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 10. 트로이메라이 (Träumerei, Schumann) - 중급
    private fun buildSchumannTraumerei(): BuiltInPracticeSong {
        val bpm = 80
        val phrase = listOf(
            0.0 to 60, 1.0 to 65, 2.5 to 64, 3.0 to 65, 3.5 to 69, 4.0 to 72, 4.5 to 77,
            6.0 to 77, 7.0 to 76, 7.5 to 74, 8.0 to 72, 8.5 to 74, 9.0 to 72, 9.5 to 67, 10.0 to 69,
            11.0 to 60, 12.0 to 65, 13.5 to 64, 14.0 to 65, 14.5 to 69, 15.0 to 72, 15.5 to 79,
            17.0 to 77, 18.0 to 76, 19.0 to 74, 20.0 to 72, 21.0 to 69, 22.0 to 65
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        phrase.forEach { (b, m) -> lead.add(SongBeatNote(b, laneByPitch(m, 60, 79), "piano_$m")) }
        phrase.forEach { (b, m) -> lead.add(SongBeatNote(26.0 + b, laneByPitch(m, 60, 79), "cello_$m")) }
        lead.add(SongBeatNote(52.0, 2, "piano_65"))

        val basses = listOf(41, 48, 46, 48, 41, 45, 43, 48)
        for (i in 0 until 13) {
            val root = basses[i % basses.size]
            val b = i * 4.0
            backing.add(SongBeatNote(b, 0, "cello_$root"))
            backing.add(SongBeatNote(b + 1.5, 1, "piano_${root + 12}"))
            backing.add(SongBeatNote(b + 3.0, 2, "piano_${root + 16}"))
        }
        return buildSong(
            id = "pd_traumerei_schumann",
            title = "트로이메라이 (Träumerei, 슈만)",
            subtitle = "어린이의 정경 · 꿈꾸는 듯한 피아노와 첼로 이중주",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 11. 사랑의 꿈 (Liebestraum, Liszt) - 중급
    private fun buildLisztLiebestraum(): BuiltInPracticeSong {
        val bpm = 82
        val melody = listOf(
            0.0 to 64, 1.5 to 67, 2.5 to 67, 3.5 to 67, 4.5 to 67,
            6.0 to 67, 7.5 to 69, 8.5 to 67, 9.5 to 65, 10.5 to 64,
            12.0 to 65, 13.5 to 69, 14.5 to 69, 15.5 to 69, 16.5 to 69,
            18.0 to 69, 19.5 to 71, 20.5 to 69, 21.5 to 67, 22.5 to 65, 24.0 to 64
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        melody.forEach { (b, m) -> lead.add(SongBeatNote(b, laneByPitch(m, 64, 76), "piano_$m")) }
        melody.forEach { (b, m) -> lead.add(SongBeatNote(28.0 + b, laneByPitch(m + 5, 64, 79), "piano_${m + 5}")) }

        val arpChords = listOf(listOf(48, 60, 64, 67), listOf(41, 57, 60, 65), listOf(43, 59, 62, 67))
        for (bar in 0 until 14) {
            val chord = arpChords[bar % arpChords.size]
            val b = bar * 4.0
            backing.add(SongBeatNote(b, 0, "cello_${chord[0]}"))
            for (s in 0 until 8) {
                backing.add(SongBeatNote(b + s * 0.5, 1, "piano_${chord[1 + s % 3]}"))
            }
        }
        return buildSong(
            id = "pd_liebestraum_liszt",
            title = "사랑의 꿈 (Liebestraum, 리스트)",
            subtitle = "감미로운 중음부 주선율 & 유려한 아르페지오",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 12. 월광 소나타 1악장 짧은 버전 (Moonlight Sonata) - 고급
    private fun buildMoonlightSonata(): BuiltInPracticeSong {
        val bpm = 84
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        // C#m -> C#m/B -> A -> D/F# -> C#m -> G#7 -> C#m style triplets + dotted upper melody
        val harmonyBars = listOf(
            Triple(37, listOf(56, 61, 64), 68),
            Triple(35, listOf(56, 61, 64), 68),
            Triple(33, listOf(57, 61, 64), 69),
            Triple(38, listOf(57, 62, 66), 69),
            Triple(37, listOf(56, 61, 64), 68),
            Triple(44, listOf(56, 60, 63), 67),
            Triple(37, listOf(56, 61, 64), 68),
            Triple(44, listOf(56, 60, 63), 71)
        )
        for (cycle in 0 until 2) {
            harmonyBars.forEachIndexed { idx, (bass, triplet, melodyMidi) ->
                val b = (cycle * 8 + idx) * 4.0
                backing.add(SongBeatNote(b, 0, "cello_$bass"))
                for (step in 0 until 8) {
                    val p = triplet[step % 3]
                    lead.add(SongBeatNote(b + step * 0.5, laneByPitch(p, 55, 72), "piano_$p"))
                }
                lead.add(SongBeatNote(b + 3.0, 3, "piano_$melodyMidi"))
                lead.add(SongBeatNote(b + 3.5, 3, "piano_$melodyMidi"))
            }
        }
        return buildSong(
            id = "pd_moonlight_sonata",
            title = "월광 소나타 1악장 (짧은 버전)",
            subtitle = "베토벤 C#단조 아르페지오와 묵직한 첼로 저음",
            difficulty = SongDifficulty.ADVANCED,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 13. 세레나데 (Serenade, Schubert) - 중급
    private fun buildSchubertSerenade(): BuiltInPracticeSong {
        val bpm = 84
        val phrase = listOf(
            0.0 to 69, 0.5 to 70, 1.0 to 69, 1.5 to 74, 2.5 to 69,
            3.0 to 67, 3.5 to 69, 4.0 to 67, 4.5 to 72, 5.5 to 69,
            6.0 to 65, 7.0 to 67, 8.0 to 69, 9.0 to 65,
            10.0 to 62, 11.0 to 64, 12.0 to 65, 13.0 to 67, 14.0 to 69
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        for (rep in 0 until 3) {
            val off = rep * 18.0
            val inst = if (rep == 1) "cello" else "piano"
            phrase.forEach { (b, m) -> lead.add(SongBeatNote(off + b, laneByPitch(m, 62, 74), "${inst}_$m")) }
        }
        for (bar in 0 until 18) {
            val b = bar * 3.0
            val bass = if (bar % 4 == 3) 45 else 38
            backing.add(SongBeatNote(b, 0, "cello_$bass"))
            backing.add(SongBeatNote(b + 1.0, 1, "piano_${bass + 12}"))
            backing.add(SongBeatNote(b + 2.0, 2, "piano_${bass + 15}"))
        }
        return buildSong(
            id = "pd_serenade_schubert",
            title = "세레나데 (Serenade, 슈베르트)",
            subtitle = "백조의 노래 · 밤을 적시는 D단조 서정 선율",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 14. 헝가리 무곡 5번 짧은 버전 (Hungarian Dance No.5) - 중급
    private fun buildBrahmsHungarianDance5(): BuiltInPracticeSong {
        val bpm = 96
        val motif = listOf(
            0.0 to 67, 1.5 to 70, 2.0 to 74, 3.0 to 70, 3.5 to 69,
            4.0 to 67, 4.5 to 66, 5.0 to 67, 6.0 to 69, 6.5 to 70, 7.0 to 67,
            8.0 to 66, 8.5 to 69, 9.0 to 74, 10.0 to 72, 10.5 to 70, 11.0 to 69,
            12.0 to 67, 12.5 to 69, 13.0 to 70, 13.5 to 72, 14.0 to 74, 15.0 to 67
        )
        val fastSection = listOf(
            0.0 to 74, 0.25 to 75, 0.5 to 74, 0.75 to 72, 1.0 to 70, 1.5 to 69, 2.0 to 67,
            3.0 to 74, 3.25 to 75, 3.5 to 74, 3.75 to 72, 4.0 to 70, 4.5 to 69, 5.0 to 67,
            6.0 to 66, 6.5 to 69, 7.0 to 74, 7.5 to 62, 8.0 to 67
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        motif.forEach { (b, m) -> lead.add(SongBeatNote(b, laneByPitch(m, 62, 75), "cello_$m")) }
        motif.forEach { (b, m) -> lead.add(SongBeatNote(16.0 + b, laneByPitch(m, 62, 75), "piano_$m")) }
        fastSection.forEach { (b, m) -> lead.add(SongBeatNote(32.0 + b, laneByPitch(m, 62, 75), "piano_$m")) }
        motif.forEach { (b, m) -> lead.add(SongBeatNote(44.0 + b, laneByPitch(m, 62, 75), "piano_$m")) }

        for (bar in 0 until 15) {
            val b = bar * 4.0
            val bass = if (bar % 2 == 0) 43 else 38
            backing.add(SongBeatNote(b, 0, "cello_$bass"))
            backing.add(SongBeatNote(b + 1.0, 1, "piano_${bass + 12}"))
            backing.add(SongBeatNote(b + 2.0, 0, "cello_${bass + 7}"))
            backing.add(SongBeatNote(b + 3.0, 1, "piano_${bass + 15}"))
        }
        return buildSong(
            id = "pd_hungarian_dance_5",
            title = "헝가리 무곡 5번 (짧은 버전)",
            subtitle = "브람스 열정적인 집시 리듬 · 첼로 & 피아노",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 15. 카르멘 서곡 짧은 버전 (Carmen Overture) - 중급
    private fun buildBizetCarmenOverture(): BuiltInPracticeSong {
        val bpm = 100
        val mainPhrase = listOf(
            0.0 to 67, 0.5 to 67, 1.0 to 69, 1.5 to 67, 2.0 to 64, 3.0 to 64,
            4.0 to 64, 4.5 to 64, 5.0 to 65, 5.5 to 64, 6.0 to 62, 7.0 to 67,
            8.0 to 69, 8.5 to 71, 9.0 to 72, 9.5 to 71, 10.0 to 69, 10.5 to 67, 11.0 to 65,
            12.0 to 64, 13.0 to 67, 14.0 to 72, 15.0 to 67
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        for (rep in 0 until 4) {
            val off = rep * 16.0
            mainPhrase.forEach { (b, m) ->
                lead.add(SongBeatNote(off + b, laneByPitch(m, 62, 72), "piano_$m"))
            }
            for (beat in 0 until 16) {
                val bass = if (beat % 4 < 2) 48 else 43
                backing.add(SongBeatNote(off + beat, 0, if (beat % 2 == 0) "cello_$bass" else "piano_${bass + 12}"))
            }
        }
        return buildSong(
            id = "pd_carmen_overture",
            title = "카르멘 서곡 (짧은 버전)",
            subtitle = "비제 투우사의 행진 · 박진감 넘치는 오페라 서곡",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 16. 윌리엄 텔 서곡 짧은 버전 (William Tell Overture) - 중급
    private fun buildRossiniWilliamTell(): BuiltInPracticeSong {
        val bpm = 100
        val gallop = listOf(
            0.0 to 64, 0.25 to 64, 0.5 to 64, 1.0 to 64, 1.25 to 64, 1.5 to 64,
            2.0 to 64, 2.5 to 69, 3.0 to 71, 3.5 to 72,
            4.0 to 64, 4.25 to 64, 4.5 to 64, 5.0 to 64, 5.5 to 69, 6.0 to 71, 6.5 to 72, 7.0 to 71, 7.5 to 67,
            8.0 to 64, 8.25 to 64, 8.5 to 64, 9.0 to 64, 9.25 to 64, 9.5 to 64,
            10.0 to 64, 10.5 to 69, 11.0 to 71, 11.5 to 72,
            12.0 to 76, 13.0 to 74, 13.5 to 72, 14.0 to 71, 14.5 to 69, 15.0 to 67
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        for (rep in 0 until 4) {
            val off = rep * 16.0
            gallop.forEach { (b, m) ->
                lead.add(SongBeatNote(off + b, laneByPitch(m, 64, 76), "piano_$m"))
            }
            for (beat in 0 until 16) {
                val root = if (beat % 8 < 4) 45 else 43
                backing.add(SongBeatNote(off + beat, 0, "cello_$root"))
                backing.add(SongBeatNote(off + beat + 0.5, 2, "piano_${root + 12}"))
            }
        }
        return buildSong(
            id = "pd_william_tell_overture",
            title = "윌리엄 텔 서곡 (짧은 버전)",
            subtitle = "로시니 질주하는 말발굽 16비트 갤럽 리듬",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 17. 사계 중 봄 짧은 버전 (Spring, Vivaldi) - 중급
    private fun buildVivaldiSpring(): BuiltInPracticeSong {
        val bpm = 96
        val motif = listOf(
            0.0 to 64, 0.5 to 68, 1.0 to 68, 1.5 to 68, 2.0 to 66, 2.5 to 64, 3.0 to 71,
            4.0 to 71, 4.5 to 69, 5.0 to 68, 5.5 to 68, 6.0 to 68, 6.5 to 66, 7.0 to 64, 7.5 to 71,
            8.0 to 71, 8.5 to 69, 9.0 to 68, 9.5 to 69, 10.0 to 71, 10.5 to 69, 11.0 to 68, 11.5 to 66,
            12.0 to 64, 13.0 to 68, 13.5 to 71, 14.0 to 68, 14.5 to 71, 15.0 to 76
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        for (rep in 0 until 4) {
            val off = rep * 16.0
            motif.forEach { (b, m) ->
                lead.add(SongBeatNote(off + b, laneByPitch(m, 64, 76), "cello_$m"))
            }
            for (beat in 0 until 16) {
                val root = if (beat % 4 < 2) 40 else 47
                backing.add(SongBeatNote(off + beat, 0, "cello_$root"))
                backing.add(SongBeatNote(off + beat + 0.5, 1, "piano_${root + 12}"))
            }
        }
        return buildSong(
            id = "pd_vivaldi_spring",
            title = "사계 중 봄 (Spring, 비발디, 짧은 버전)",
            subtitle = "화사한 바로크 현악 선율 · 첼로 리드 & 피아노 통주저음",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 18. 토카타와 푸가 D단조 짧은 버전 (Toccata and Fugue) - 고급
    private fun buildBachToccataAndFugue(): BuiltInPracticeSong {
        val bpm = 88
        val opening = listOf(
            0.0 to 69, 0.25 to 67, 0.5 to 69,
            2.0 to 67, 2.25 to 65, 2.5 to 64, 2.75 to 62, 3.0 to 61, 4.0 to 62,
            6.0 to 57, 6.25 to 55, 6.5 to 57,
            8.0 to 52, 8.25 to 53, 8.5 to 49, 9.5 to 50,
            // Diminished cascade
            12.0 to 62, 12.25 to 64, 12.5 to 65, 12.75 to 67, 13.0 to 69, 13.25 to 70, 13.5 to 73, 13.75 to 74,
            14.0 to 76, 14.5 to 73, 15.0 to 69, 15.5 to 67, 16.0 to 65, 16.5 to 64, 17.0 to 62
        )
        val fugueSubject = listOf(
            0.0 to 69, 0.5 to 67, 1.0 to 69, 1.5 to 65, 2.0 to 69, 2.5 to 64, 3.0 to 69, 3.5 to 62,
            4.0 to 69, 4.5 to 61, 5.0 to 62, 5.5 to 64, 6.0 to 65, 6.5 to 67, 7.0 to 69, 7.5 to 64,
            8.0 to 65, 8.5 to 67, 9.0 to 69, 9.5 to 70, 10.0 to 69, 10.5 to 67, 11.0 to 65, 11.5 to 64, 12.0 to 62
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        opening.forEach { (b, m) -> lead.add(SongBeatNote(b, laneByPitch(m, 49, 76), "piano_$m")) }
        fugueSubject.forEach { (b, m) -> lead.add(SongBeatNote(18.0 + b, laneByPitch(m, 49, 76), "piano_$m")) }
        fugueSubject.forEach { (b, m) -> lead.add(SongBeatNote(32.0 + b, laneByPitch(m + 5, 49, 76), "cello_${m + 5}")) }
        opening.forEach { (b, m) -> lead.add(SongBeatNote(46.0 + b, laneByPitch(m, 49, 76), "piano_$m")) }

        listOf(0.0, 6.0, 12.0, 18.0, 26.0, 32.0, 40.0, 46.0, 54.0, 62.0).forEachIndexed { idx, b ->
            val pedal = if (idx % 2 == 0) 38 else 45
            backing.add(SongBeatNote(b, 0, "cello_$pedal"))
            backing.add(SongBeatNote(b + 2.0, 1, "cello_${pedal + 12}"))
        }
        return buildSong(
            id = "pd_toccata_and_fugue",
            title = "토카타와 푸가 D단조 (짧은 버전)",
            subtitle = "바흐 BWV 565 · 극적인 16비트 모티브 & 푸가 주제",
            difficulty = SongDifficulty.ADVANCED,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 19. 피아노 소나타 11번 3악장 (Turkish March, Mozart) - 중급
    private fun buildMozartTurkishMarch(): BuiltInPracticeSong {
        val bpm = 100
        val themeA = listOf(
            0.0 to 71, 0.25 to 69, 0.5 to 68, 0.75 to 69, 1.0 to 72,
            2.0 to 74, 2.25 to 72, 2.5 to 71, 2.75 to 72, 3.0 to 76,
            4.0 to 77, 4.25 to 76, 4.5 to 75, 4.75 to 76,
            5.0 to 83, 5.25 to 81, 5.5 to 80, 5.75 to 81,
            6.0 to 83, 6.25 to 81, 6.5 to 80, 6.75 to 81, 7.0 to 84
        )
        val themeB = listOf(
            8.0 to 81, 8.5 to 83, 9.0 to 84, 9.5 to 83, 10.0 to 81, 10.5 to 79,
            11.0 to 81, 11.5 to 83, 12.0 to 81, 12.5 to 79, 13.0 to 78, 13.5 to 76, 14.0 to 76
        )
        val fullPhrase = themeA + themeB
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        for (rep in 0 until 4) {
            val off = rep * 16.0
            fullPhrase.forEach { (b, m) ->
                lead.add(SongBeatNote(off + b, laneByPitch(m, 68, 84), "piano_$m"))
            }
            for (beat in 0 until 16) {
                val root = if (beat < 8) 45 else 48
                backing.add(SongBeatNote(off + beat, 0, "cello_$root"))
                backing.add(SongBeatNote(off + beat + 0.5, 1, "piano_${root + 12}"))
            }
        }
        return buildSong(
            id = "pd_mozart_turkish_march",
            title = "피아노 소나타 11번 3악장 (터키 행진곡, 모차르트)",
            subtitle = "모차르트 K.331 론도 알라 투르카 · 경쾌한 16분음표 연주",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 20. 조이 투 더 월드 (Joy to the World) - 초급
    private fun buildJoyToTheWorld(): BuiltInPracticeSong {
        val bpm = 92
        val phrase = listOf(
            0.0 to 72, 1.0 to 71, 1.5 to 69, 2.0 to 67, 3.0 to 65, 3.5 to 64, 4.0 to 62, 5.0 to 60,
            6.5 to 67, 7.0 to 69, 8.5 to 69, 9.0 to 71, 10.5 to 71, 11.0 to 72,
            12.5 to 72, 13.0 to 72, 13.5 to 71, 14.0 to 69, 14.5 to 67, 15.0 to 67, 15.5 to 65, 16.0 to 64,
            16.5 to 72, 17.0 to 72, 17.5 to 71, 18.0 to 69, 18.5 to 67, 19.0 to 67, 19.5 to 65, 20.0 to 64,
            21.0 to 64, 21.5 to 64, 22.0 to 64, 22.5 to 64, 23.0 to 65, 23.5 to 67,
            24.5 to 65, 25.0 to 64, 25.5 to 62, 26.0 to 62, 26.5 to 62, 27.0 to 64, 27.5 to 65,
            28.5 to 64, 29.0 to 62, 29.5 to 60, 30.0 to 72, 30.5 to 69, 31.0 to 67, 31.5 to 65, 32.0 to 64, 32.5 to 65, 33.0 to 64, 34.0 to 62, 35.0 to 60
        )
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        phrase.forEach { (b, m) -> lead.add(SongBeatNote(b, laneByPitch(m, 60, 72), "piano_$m")) }
        // Repeat joyful descending refrain to reach ~39 seconds cleanly
        phrase.take(20).forEach { (b, m) -> lead.add(SongBeatNote(36.0 + b, laneByPitch(m, 60, 72), "piano_$m")) }
        lead.add(SongBeatNote(58.0, 0, "piano_60"))

        for (bar in 0 until 15) {
            val b = bar * 4.0
            val bass = when (bar % 4) {
                0 -> 48
                1 -> 41
                2 -> 43
                else -> 48
            }
            backing.add(SongBeatNote(b, 0, "cello_$bass"))
            backing.add(SongBeatNote(b + 1.0, 1, "piano_${bass + 12}"))
            backing.add(SongBeatNote(b + 2.0, 0, "cello_${bass + 7}"))
            backing.add(SongBeatNote(b + 3.0, 1, "piano_${bass + 16}"))
        }
        return buildSong(
            id = "pd_joy_to_the_world",
            title = "조이 투 더 월드 (Joy to the World)",
            subtitle = "찬란한 하행 음계 주선율 · 초급 피아노 & 첼로",
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    private fun laneByPitch(midi: Int, low: Int, high: Int): Int {
        val span = (high - low).coerceAtLeast(1)
        val norm = ((midi - low).toDouble() / span.toDouble()).coerceIn(0.0, 1.0)
        return (norm * 7.0).roundToInt().coerceIn(0, 7)
    }

    private fun buildSong(
        id: String,
        title: String,
        subtitle: String,
        difficulty: SongDifficulty,
        bpm: Int,
        lead: List<SongBeatNote>,
        backing: List<SongBeatNote>
    ): BuiltInPracticeSong {
        val msPerBeat = 60_000.0 / bpm.toDouble()
        val sortedLead = lead.sortedWith(compareBy<SongBeatNote> { it.beat }.thenBy { it.lane })
        val jsonBuilder = StringBuilder("[\n")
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
            category = SongCategory.PUBLIC_DOMAIN_CLASSICAL,
            difficulty = difficulty,
            bpm = bpm,
            chartJson = jsonText,
            chart = parsedChart,
            backingNotes = backingEntries
        )
    }
}
