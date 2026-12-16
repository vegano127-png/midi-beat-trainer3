package com.example.songs

import com.example.rhythm.ChartJsonParser
import com.example.rhythm.ChartNoteEntry
import kotlin.math.roundToLong

/**
 * 10 original copyright-free finger drumming practice tracks ("Playing Finger Drums Like a Real Drummer")
 * spanning Hip-Hop, Funk, Rock, and R&B across BPM 85..115 and Beginner/Intermediate/Advanced tiers.
 *
 * Each track is 37s..48s long, uses built-in synthesized drums & bass, includes 2-pad and 3-pad
 * simultaneous hits for finger independence, and features realistic drummer tom fills & cymbal lifts.
 */
internal object FingerDrummingOriginalSongs {

    private const val LANE_KICK = 0
    private const val LANE_RIM = 1
    private const val LANE_SNARE = 2
    private const val LANE_CLAP = 3
    private const val LANE_CHH = 4
    private const val LANE_OHH = 5
    private const val LANE_LOW_TOM = 6
    private const val LANE_MID_TOM = 7
    private const val LANE_HIGH_TOM = 8
    private const val LANE_CRASH = 9
    private const val LANE_RIDE = 10
    private const val LANE_COWBELL = 11
    private const val LANE_SHAKER = 12

    private const val SND_KICK = "drum_kick"
    private const val SND_RIM = "drum_rim"
    private const val SND_SNARE = "drum_snare"
    private const val SND_CLAP = "drum_clap"
    private const val SND_CHH = "drum_chh"
    private const val SND_OHH = "drum_ohh"
    private const val SND_LOW_TOM = "drum_low_tom"
    private const val SND_MID_TOM = "drum_mid_tom"
    private const val SND_HIGH_TOM = "drum_high_tom"
    private const val SND_CRASH = "drum_crash"
    private const val SND_RIDE = "drum_ride"
    private const val SND_COWBELL = "drum_cowbell"
    private const val SND_SHAKER = "drum_shaker"

    fun all(): List<BuiltInPracticeSong> = listOf(
        buildHiphopGroove1(),
        buildRnbLaidback1(),
        buildRockDrive1(),
        buildFunkBeatA(),
        buildHiphopBounce2(),
        buildRnbNeosoul(),
        buildRockArena2(),
        buildFunkPocketB(),
        buildRnbHiphopFusion(),
        buildLiveFingerDrumSolo()
    )

    // 1. 힙합 그루브 1 (초급, BPM 86, 16마디 = 64박 ≈ 44.6초)
    private fun buildHiphopGroove1(): BuiltInPracticeSong {
        val bpm = 86
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        val bassRoots = listOf(36, 39, 41, 43) // C2, Eb2, F2, G2

        for (bar in 0 until 16) {
            val b = bar * 4.0
            val root = bassRoots[bar % bassRoots.size]

            // Warm sub-bass line
            backing.add(SongBeatNote(b + 0.0, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 1.5, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 2.0, 13, "bass_${root + 7}"))
            backing.add(SongBeatNote(b + 3.5, 13, "bass_${root + 5}"))

            // Downbeat 3-pad accent on section starts (bars 0, 8)
            if (bar == 0 || bar == 8) {
                lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
                lead.add(SongBeatNote(b + 0.0, LANE_CHH, SND_CHH))
                lead.add(SongBeatNote(b + 0.0, LANE_CRASH, SND_CRASH))
            } else {
                lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
                lead.add(SongBeatNote(b + 0.0, LANE_CHH, SND_CHH))
            }

            lead.add(SongBeatNote(b + 0.5, LANE_CHH, SND_CHH))
            // 2-pad simultaneous backbeat (Snare + Hi-Hat)
            lead.add(SongBeatNote(b + 1.0, LANE_SNARE, SND_SNARE))
            lead.add(SongBeatNote(b + 1.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 1.5, LANE_CHH, SND_CHH))

            // 2.0 & 2.5 kick pocket
            lead.add(SongBeatNote(b + 2.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 2.5, LANE_KICK, SND_KICK))

            if (bar % 4 == 3) {
                // Phrase-ending drummer fill: 3-pad accent -> High/Mid/Low tom descent
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_CLAP, SND_CLAP))
                lead.add(SongBeatNote(b + 3.0, LANE_OHH, SND_OHH))
                lead.add(SongBeatNote(b + 3.5, LANE_MID_TOM, SND_MID_TOM))
                lead.add(SongBeatNote(b + 3.75, LANE_LOW_TOM, SND_LOW_TOM))
            } else {
                // 3-pad accent on bar 6/14 or 2-pad snare + open hat lift
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_CHH, SND_CHH))
                lead.add(SongBeatNote(b + 3.5, LANE_OHH, SND_OHH))
            }
        }
        // Final 3-pad crash finish
        lead.add(SongBeatNote(64.0, LANE_KICK, SND_KICK))
        lead.add(SongBeatNote(64.0, LANE_SNARE, SND_SNARE))
        lead.add(SongBeatNote(64.0, LANE_CRASH, SND_CRASH))
        backing.add(SongBeatNote(64.0, 13, "bass_36"))

        return buildFingerSong(
            id = "fd_hiphop_groove_1",
            title = "힙합 그루브 1",
            subtitle = "묵직한 붐뱁 포켓 & 2·3패드 동시 백비트",
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 2. R&B 레이드백 1 (초급, BPM 85, 16마디 = 64박 ≈ 45.2초)
    private fun buildRnbLaidback1(): BuiltInPracticeSong {
        val bpm = 85
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        val bassRoots = listOf(41, 40, 38, 43) // F2, E2, D2, G2

        for (bar in 0 until 16) {
            val b = bar * 4.0
            val root = bassRoots[bar % bassRoots.size]

            backing.add(SongBeatNote(b + 0.0, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 2.0, 13, "bass_${root + 7}"))
            backing.add(SongBeatNote(b + 3.0, 13, "bass_${root + 5}"))

            // Soft shaker pocket in backing during B section
            if (bar >= 8) {
                for (s in 0 until 8) {
                    backing.add(SongBeatNote(b + s * 0.5, LANE_SHAKER, SND_SHAKER))
                }
            }

            // Beat 1: Kick + CHH (+ Crash on section openers)
            lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.0, LANE_CHH, SND_CHH))
            if (bar % 8 == 0) {
                lead.add(SongBeatNote(b + 0.0, LANE_CRASH, SND_CRASH))
            }
            lead.add(SongBeatNote(b + 0.5, LANE_CHH, SND_CHH))

            // Beat 2: Laid-back 2-pad Snare + Clap (or Rimshot + CHH)
            if (bar < 8) {
                lead.add(SongBeatNote(b + 1.0, LANE_RIM, SND_RIM))
                lead.add(SongBeatNote(b + 1.0, LANE_CHH, SND_CHH))
            } else {
                lead.add(SongBeatNote(b + 1.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 1.0, LANE_CLAP, SND_CLAP))
                lead.add(SongBeatNote(b + 1.0, LANE_CHH, SND_CHH))
            }
            lead.add(SongBeatNote(b + 1.5, LANE_CHH, SND_CHH))

            // Beat 3: Syncopated R&B kick
            lead.add(SongBeatNote(b + 2.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 2.5, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.5, LANE_CHH, SND_CHH))

            if (bar % 4 == 3) {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_CLAP, SND_CLAP))
                lead.add(SongBeatNote(b + 3.5, LANE_HIGH_TOM, SND_HIGH_TOM))
                lead.add(SongBeatNote(b + 3.75, LANE_LOW_TOM, SND_LOW_TOM))
            } else {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_OHH, SND_OHH))
                lead.add(SongBeatNote(b + 3.5, LANE_RIM, SND_RIM))
            }
        }
        lead.add(SongBeatNote(64.0, LANE_KICK, SND_KICK))
        lead.add(SongBeatNote(64.0, LANE_CLAP, SND_CLAP))
        lead.add(SongBeatNote(64.0, LANE_OHH, SND_OHH))
        backing.add(SongBeatNote(64.0, 13, "bass_41"))

        return buildFingerSong(
            id = "fd_rnb_laidback_1",
            title = "R&B 레이드백 1",
            subtitle = "부드러운 림샷·클랩 레이어 & 3패드 포인트",
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 3. 록 드라이브 1 (초급, BPM 106, 20마디 = 80박 ≈ 45.3초)
    private fun buildRockDrive1(): BuiltInPracticeSong {
        val bpm = 106
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        val bassRoots = listOf(40, 43, 45, 47) // E2, G2, A2, B2

        for (bar in 0 until 20) {
            val b = bar * 4.0
            val root = bassRoots[bar % bassRoots.size]
            val topCymbalLane = if (bar in 8..15) LANE_RIDE else LANE_CHH
            val topCymbalSound = if (bar in 8..15) SND_RIDE else SND_CHH

            // Driving 8th-note rock bass in backing
            for (step in 0 until 8) {
                backing.add(SongBeatNote(b + step * 0.5, 13, "bass_$root"))
            }

            // Section openers: 3-pad Kick + Snare/Cymbal punch
            lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.0, topCymbalLane, topCymbalSound))
            if (bar % 4 == 0) {
                lead.add(SongBeatNote(b + 0.0, LANE_CRASH, SND_CRASH))
            }

            lead.add(SongBeatNote(b + 0.5, topCymbalLane, topCymbalSound))
            // Beat 2: 2-pad Snare + Hat/Ride
            lead.add(SongBeatNote(b + 1.0, LANE_SNARE, SND_SNARE))
            lead.add(SongBeatNote(b + 1.0, topCymbalLane, topCymbalSound))
            lead.add(SongBeatNote(b + 1.5, LANE_KICK, SND_KICK))

            // Beat 3: Kick + Cymbal
            lead.add(SongBeatNote(b + 2.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.0, topCymbalLane, topCymbalSound))
            lead.add(SongBeatNote(b + 2.5, topCymbalLane, topCymbalSound))

            if (bar % 4 == 3) {
                // Classic rock tom run
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_HIGH_TOM, SND_HIGH_TOM))
                lead.add(SongBeatNote(b + 3.5, LANE_MID_TOM, SND_MID_TOM))
                lead.add(SongBeatNote(b + 3.75, LANE_LOW_TOM, SND_LOW_TOM))
            } else {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, topCymbalLane, topCymbalSound))
                lead.add(SongBeatNote(b + 3.5, topCymbalLane, topCymbalSound))
            }
        }
        // Big rock ending 3-pad hit
        lead.add(SongBeatNote(80.0, LANE_KICK, SND_KICK))
        lead.add(SongBeatNote(80.0, LANE_SNARE, SND_SNARE))
        lead.add(SongBeatNote(80.0, LANE_CRASH, SND_CRASH))
        backing.add(SongBeatNote(80.0, 13, "bass_40"))

        return buildFingerSong(
            id = "fd_rock_drive_1",
            title = "록 드라이브 1",
            subtitle = "스트레이트 8비트 록 드럼 & 크래시·탐 필인",
            difficulty = SongDifficulty.BEGINNER,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 4. 펑크 비트 A (중급, BPM 102, 16마디 = 64박 ≈ 37.6초)
    private fun buildFunkBeatA(): BuiltInPracticeSong {
        val bpm = 102
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        val bassRoots = listOf(36, 36, 41, 43)

        for (bar in 0 until 16) {
            val b = bar * 4.0
            val root = bassRoots[bar % bassRoots.size]

            // Syncopated octave-jumping funk bass
            backing.add(SongBeatNote(b + 0.0, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 0.75, 13, "bass_${root + 12}"))
            backing.add(SongBeatNote(b + 1.5, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 2.25, 13, "bass_${root + 12}"))
            backing.add(SongBeatNote(b + 3.25, 13, "bass_${root + 10}"))

            // Downbeat 3-pad funk punch
            lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.0, LANE_CHH, SND_CHH))
            if (bar % 4 == 0) {
                lead.add(SongBeatNote(b + 0.0, LANE_CRASH, SND_CRASH))
            } else {
                lead.add(SongBeatNote(b + 0.0, LANE_COWBELL, SND_COWBELL))
            }

            lead.add(SongBeatNote(b + 0.5, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 0.75, LANE_KICK, SND_KICK))

            // Beat 2: Snare + CHH
            lead.add(SongBeatNote(b + 1.0, LANE_SNARE, SND_SNARE))
            lead.add(SongBeatNote(b + 1.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 1.5, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 1.75, LANE_RIM, SND_RIM)) // ghost rimshot

            // Beat 3: Syncopated kick + open hat bark
            lead.add(SongBeatNote(b + 2.25, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.25, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 2.5, LANE_OHH, SND_OHH))

            if (bar % 4 == 3) {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_COWBELL, SND_COWBELL))
                lead.add(SongBeatNote(b + 3.25, LANE_HIGH_TOM, SND_HIGH_TOM))
                lead.add(SongBeatNote(b + 3.5, LANE_MID_TOM, SND_MID_TOM))
                lead.add(SongBeatNote(b + 3.75, LANE_LOW_TOM, SND_LOW_TOM))
            } else {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_CLAP, SND_CLAP))
                lead.add(SongBeatNote(b + 3.0, LANE_CHH, SND_CHH))
                lead.add(SongBeatNote(b + 3.5, LANE_CHH, SND_CHH))
                lead.add(SongBeatNote(b + 3.75, LANE_KICK, SND_KICK))
            }
        }
        lead.add(SongBeatNote(64.0, LANE_KICK, SND_KICK))
        lead.add(SongBeatNote(64.0, LANE_COWBELL, SND_COWBELL))
        lead.add(SongBeatNote(64.0, LANE_CRASH, SND_CRASH))
        backing.add(SongBeatNote(64.0, 13, "bass_36"))

        return buildFingerSong(
            id = "fd_funk_beat_a",
            title = "펑크 비트 A",
            subtitle = "16비트 당김음 킥·고스트 림샷·카우벨 그루브",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 5. 힙합 바운스 2 (중급, BPM 92, 16마디 = 64박 ≈ 41.7초)
    private fun buildHiphopBounce2(): BuiltInPracticeSong {
        val bpm = 92
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        val bassRoots = listOf(38, 41, 43, 45) // D2, F2, G2, A2

        for (bar in 0 until 16) {
            val b = bar * 4.0
            val root = bassRoots[bar % bassRoots.size]

            // 808-style bouncing bassline
            backing.add(SongBeatNote(b + 0.0, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 0.75, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 2.0, 13, "bass_${root + 7}"))
            backing.add(SongBeatNote(b + 2.75, 13, "bass_${root + 5}"))

            // Downbeat 3-pad (Kick + CHH + Crash/Shaker)
            lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 0.0, if (bar % 4 == 0) LANE_CRASH else LANE_SHAKER, if (bar % 4 == 0) SND_CRASH else SND_SHAKER))

            lead.add(SongBeatNote(b + 0.5, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 0.75, LANE_KICK, SND_KICK))

            // Snare + Clap + CHH 3-pad backbeat
            lead.add(SongBeatNote(b + 1.0, LANE_SNARE, SND_SNARE))
            lead.add(SongBeatNote(b + 1.0, LANE_CLAP, SND_CLAP))
            lead.add(SongBeatNote(b + 1.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 1.5, LANE_CHH, SND_CHH))

            // Double bounce kick & hat roll
            lead.add(SongBeatNote(b + 2.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 2.5, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 2.75, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.75, LANE_OHH, SND_OHH))

            if (bar % 4 == 3) {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_CLAP, SND_CLAP))
                lead.add(SongBeatNote(b + 3.25, LANE_HIGH_TOM, SND_HIGH_TOM))
                lead.add(SongBeatNote(b + 3.5, LANE_MID_TOM, SND_MID_TOM))
                lead.add(SongBeatNote(b + 3.75, LANE_LOW_TOM, SND_LOW_TOM))
            } else {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_CHH, SND_CHH))
                lead.add(SongBeatNote(b + 3.5, LANE_RIM, SND_RIM))
                lead.add(SongBeatNote(b + 3.75, LANE_CHH, SND_CHH))
            }
        }
        lead.add(SongBeatNote(64.0, LANE_KICK, SND_KICK))
        lead.add(SongBeatNote(64.0, LANE_CLAP, SND_CLAP))
        lead.add(SongBeatNote(64.0, LANE_CRASH, SND_CRASH))
        backing.add(SongBeatNote(64.0, 13, "bass_38"))

        return buildFingerSong(
            id = "fd_hiphop_bounce_2",
            title = "힙합 바운스 2",
            subtitle = "더블 킥 바운스·3패드 스네어 클랩·탐 롤",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 6. R&B 네오소울 그루브 (중급, BPM 88, 16마디 = 64박 ≈ 43.6초)
    private fun buildRnbNeosoul(): BuiltInPracticeSong {
        val bpm = 88
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        val bassRoots = listOf(45, 43, 41, 40) // A2, G2, F2, E2

        for (bar in 0 until 16) {
            val b = bar * 4.0
            val root = bassRoots[bar % bassRoots.size]

            backing.add(SongBeatNote(b + 0.0, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 1.5, 13, "bass_${root + 3}"))
            backing.add(SongBeatNote(b + 2.25, 13, "bass_${root + 7}"))
            backing.add(SongBeatNote(b + 3.5, 13, "bass_${root + 5}"))

            // Pocket beat 1 (Kick + Rim + Shaker or Crash)
            lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.0, LANE_CHH, SND_CHH))
            if (bar % 8 == 0) {
                lead.add(SongBeatNote(b + 0.0, LANE_CRASH, SND_CRASH))
            }

            lead.add(SongBeatNote(b + 0.5, LANE_SHAKER, SND_SHAKER))
            lead.add(SongBeatNote(b + 0.75, LANE_RIM, SND_RIM))

            // Beat 2: 3-pad backbeat (Snare + Clap + CHH)
            lead.add(SongBeatNote(b + 1.0, LANE_SNARE, SND_SNARE))
            lead.add(SongBeatNote(b + 1.0, LANE_CLAP, SND_CLAP))
            lead.add(SongBeatNote(b + 1.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 1.5, LANE_CHH, SND_CHH))

            // Broken-beat neo-soul kick displacement
            lead.add(SongBeatNote(b + 2.25, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.25, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 2.75, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.75, LANE_OHH, SND_OHH))

            if (bar % 4 == 3) {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_RIM, SND_RIM))
                lead.add(SongBeatNote(b + 3.5, LANE_MID_TOM, SND_MID_TOM))
                lead.add(SongBeatNote(b + 3.75, LANE_LOW_TOM, SND_LOW_TOM))
            } else {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_CHH, SND_CHH))
                lead.add(SongBeatNote(b + 3.5, LANE_SHAKER, SND_SHAKER))
                lead.add(SongBeatNote(b + 3.75, LANE_RIM, SND_RIM))
            }
        }
        lead.add(SongBeatNote(64.0, LANE_KICK, SND_KICK))
        lead.add(SongBeatNote(64.0, LANE_RIM, SND_RIM))
        lead.add(SongBeatNote(64.0, LANE_RIDE, SND_RIDE))
        backing.add(SongBeatNote(64.0, 13, "bass_45"))

        return buildFingerSong(
            id = "fd_rnb_neosoul",
            title = "R&B 네오소울 그루브",
            subtitle = "브로큰 비트 킥·셰이커·3패드 소울 백비트",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 7. 록 아레나 비트 2 (중급, BPM 112, 20마디 = 80박 ≈ 42.9초)
    private fun buildRockArena2(): BuiltInPracticeSong {
        val bpm = 112
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        val bassRoots = listOf(45, 41, 48, 43) // A2, F2, C3, G2

        for (bar in 0 until 20) {
            val b = bar * 4.0
            val root = bassRoots[bar % bassRoots.size]
            val useRide = bar in 8..15 || bar >= 18
            val rideOrHatLane = if (useRide) LANE_RIDE else LANE_CHH
            val rideOrHatSound = if (useRide) SND_RIDE else SND_CHH

            for (step in 0 until 8) {
                val note = if (step == 7) root + 7 else root
                backing.add(SongBeatNote(b + step * 0.5, 13, "bass_$note"))
            }

            // Section start 3-pad power hit
            lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.0, rideOrHatLane, rideOrHatSound))
            if (bar % 4 == 0) {
                lead.add(SongBeatNote(b + 0.0, LANE_CRASH, SND_CRASH))
            }
            lead.add(SongBeatNote(b + 0.5, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.5, rideOrHatLane, rideOrHatSound))

            // Beat 2: Snare + Cymbal
            lead.add(SongBeatNote(b + 1.0, LANE_SNARE, SND_SNARE))
            lead.add(SongBeatNote(b + 1.0, rideOrHatLane, rideOrHatSound))
            lead.add(SongBeatNote(b + 1.5, rideOrHatLane, rideOrHatSound))

            // Beat 3: Double-kick drive
            lead.add(SongBeatNote(b + 2.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.0, rideOrHatLane, rideOrHatSound))
            lead.add(SongBeatNote(b + 2.5, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.5, LANE_OHH, SND_OHH))

            if (bar % 4 == 3) {
                // Full-kit tom cascade + 3-pad fill entry
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_CRASH, SND_CRASH))
                lead.add(SongBeatNote(b + 3.25, LANE_HIGH_TOM, SND_HIGH_TOM))
                lead.add(SongBeatNote(b + 3.5, LANE_MID_TOM, SND_MID_TOM))
                lead.add(SongBeatNote(b + 3.75, LANE_LOW_TOM, SND_LOW_TOM))
            } else {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, rideOrHatLane, rideOrHatSound))
                lead.add(SongBeatNote(b + 3.5, rideOrHatLane, rideOrHatSound))
            }
        }
        lead.add(SongBeatNote(80.0, LANE_KICK, SND_KICK))
        lead.add(SongBeatNote(80.0, LANE_SNARE, SND_SNARE))
        lead.add(SongBeatNote(80.0, LANE_CRASH, SND_CRASH))
        backing.add(SongBeatNote(80.0, 13, "bass_45"))

        return buildFingerSong(
            id = "fd_rock_arena_2",
            title = "록 아레나 비트 2",
            subtitle = "파워풀 더블 킥·라이드 전환·3연 탐 필인",
            difficulty = SongDifficulty.INTERMEDIATE,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 8. 펑크 포켓 마스터 B (고급, BPM 108, 18마디 = 72박 ≈ 40.0초)
    private fun buildFunkPocketB(): BuiltInPracticeSong {
        val bpm = 108
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        val bassRoots = listOf(40, 43, 45, 47)

        for (bar in 0 until 18) {
            val b = bar * 4.0
            val root = bassRoots[bar % bassRoots.size]

            backing.add(SongBeatNote(b + 0.0, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 0.5, 13, "bass_${root + 12}"))
            backing.add(SongBeatNote(b + 1.25, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 2.0, 13, "bass_${root + 7}"))
            backing.add(SongBeatNote(b + 2.75, 13, "bass_${root + 12}"))
            backing.add(SongBeatNote(b + 3.5, 13, "bass_${root + 10}"))

            // Downbeat 3-pad (Kick + CHH + Crash/Cowbell)
            lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 0.0, if (bar % 4 == 0) LANE_CRASH else LANE_COWBELL, if (bar % 4 == 0) SND_CRASH else SND_COWBELL))

            lead.add(SongBeatNote(b + 0.25, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 0.5, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.5, LANE_OHH, SND_OHH))
            lead.add(SongBeatNote(b + 0.75, LANE_RIM, SND_RIM))

            // Beat 2: 3-pad accented backbeat + ghost
            lead.add(SongBeatNote(b + 1.0, LANE_SNARE, SND_SNARE))
            lead.add(SongBeatNote(b + 1.0, LANE_CLAP, SND_CLAP))
            lead.add(SongBeatNote(b + 1.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 1.25, LANE_RIM, SND_RIM))
            lead.add(SongBeatNote(b + 1.5, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 1.75, LANE_KICK, SND_KICK))

            // Beat 3: Linear independence + off-beat hat
            lead.add(SongBeatNote(b + 2.0, LANE_RIDE, SND_RIDE))
            lead.add(SongBeatNote(b + 2.25, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.5, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 2.75, LANE_RIM, SND_RIM))

            if (bar % 3 == 2) {
                // Fast 16th tom + snare fill
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_COWBELL, SND_COWBELL))
                lead.add(SongBeatNote(b + 3.25, LANE_HIGH_TOM, SND_HIGH_TOM))
                lead.add(SongBeatNote(b + 3.5, LANE_MID_TOM, SND_MID_TOM))
                lead.add(SongBeatNote(b + 3.75, LANE_LOW_TOM, SND_LOW_TOM))
            } else {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_CHH, SND_CHH))
                lead.add(SongBeatNote(b + 3.5, LANE_KICK, SND_KICK))
                lead.add(SongBeatNote(b + 3.5, LANE_OHH, SND_OHH))
            }
        }
        lead.add(SongBeatNote(72.0, LANE_KICK, SND_KICK))
        lead.add(SongBeatNote(72.0, LANE_SNARE, SND_SNARE))
        lead.add(SongBeatNote(72.0, LANE_CRASH, SND_CRASH))
        backing.add(SongBeatNote(72.0, 13, "bass_40"))

        return buildFingerSong(
            id = "fd_funk_pocket_b",
            title = "펑크 포켓 마스터 B",
            subtitle = "고난도 손가락 독립성·16비트 림샷 고스트 & 탐 필",
            difficulty = SongDifficulty.ADVANCED,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 9. R&B·힙합 퓨전 쇼케이스 (고급, BPM 96, 18마디 = 72박 ≈ 45.0초)
    private fun buildRnbHiphopFusion(): BuiltInPracticeSong {
        val bpm = 96
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        val bassRoots = listOf(37, 41, 44, 42) // C#2, F2, G#2, F#2

        for (bar in 0 until 18) {
            val b = bar * 4.0
            val root = bassRoots[bar % bassRoots.size]

            backing.add(SongBeatNote(b + 0.0, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 1.25, 13, "bass_${root + 7}"))
            backing.add(SongBeatNote(b + 2.0, 13, "bass_${root + 3}"))
            backing.add(SongBeatNote(b + 3.0, 13, "bass_${root + 5}"))

            // 3-pad chordal hit on 1
            lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.0, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 0.0, if (bar % 6 == 0) LANE_CRASH else LANE_SHAKER, if (bar % 6 == 0) SND_CRASH else SND_SHAKER))

            lead.add(SongBeatNote(b + 0.5, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 0.75, LANE_KICK, SND_KICK))

            // Beat 2: 3-pad Snare + Clap + Ride/CHH
            lead.add(SongBeatNote(b + 1.0, LANE_SNARE, SND_SNARE))
            lead.add(SongBeatNote(b + 1.0, LANE_CLAP, SND_CLAP))
            lead.add(SongBeatNote(b + 1.0, LANE_RIDE, SND_RIDE))
            lead.add(SongBeatNote(b + 1.5, LANE_RIM, SND_RIM))
            lead.add(SongBeatNote(b + 1.75, LANE_CHH, SND_CHH))

            // Linear finger-drummer flurry + open hat choke
            lead.add(SongBeatNote(b + 2.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.25, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 2.5, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.5, LANE_OHH, SND_OHH))
            lead.add(SongBeatNote(b + 2.75, LANE_CHH, SND_CHH))

            if (bar % 3 == 2) {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_RIM, SND_RIM))
                lead.add(SongBeatNote(b + 3.25, LANE_HIGH_TOM, SND_HIGH_TOM))
                lead.add(SongBeatNote(b + 3.5, LANE_MID_TOM, SND_MID_TOM))
                lead.add(SongBeatNote(b + 3.75, LANE_LOW_TOM, SND_LOW_TOM))
            } else {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_CHH, SND_CHH))
                lead.add(SongBeatNote(b + 3.5, LANE_RIM, SND_RIM))
                lead.add(SongBeatNote(b + 3.5, LANE_SHAKER, SND_SHAKER))
                lead.add(SongBeatNote(b + 3.75, LANE_KICK, SND_KICK))
            }
        }
        lead.add(SongBeatNote(72.0, LANE_KICK, SND_KICK))
        lead.add(SongBeatNote(72.0, LANE_CLAP, SND_CLAP))
        lead.add(SongBeatNote(72.0, LANE_CRASH, SND_CRASH))
        backing.add(SongBeatNote(72.0, 13, "bass_37"))

        return buildFingerSong(
            id = "fd_rnb_hiphop_fusion",
            title = "R&B·힙합 퓨전 쇼케이스",
            subtitle = "리니어 필인·오픈햇 초크·3패드 코드 타격",
            difficulty = SongDifficulty.ADVANCED,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    // 10. 라이브 핑거 드럼 솔로 (고급, BPM 115, 22마디 = 88박 ≈ 45.9초)
    private fun buildLiveFingerDrumSolo(): BuiltInPracticeSong {
        val bpm = 115
        val lead = mutableListOf<SongBeatNote>()
        val backing = mutableListOf<SongBeatNote>()
        val bassRoots = listOf(43, 46, 48, 50) // G2, Bb2, C3, D3

        for (bar in 0 until 22) {
            val b = bar * 4.0
            val root = bassRoots[bar % bassRoots.size]

            // Punchy live fusion bass
            backing.add(SongBeatNote(b + 0.0, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 0.75, 13, "bass_$root"))
            backing.add(SongBeatNote(b + 1.5, 13, "bass_${root + 7}"))
            backing.add(SongBeatNote(b + 2.5, 13, "bass_${root + 5}"))
            backing.add(SongBeatNote(b + 3.5, 13, "bass_${root + 10}"))

            // Full-kit 3-pad opener on every 2nd bar, 2-pad on others
            lead.add(SongBeatNote(b + 0.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 0.0, LANE_RIDE, SND_RIDE))
            if (bar % 2 == 0) {
                lead.add(SongBeatNote(b + 0.0, LANE_CRASH, SND_CRASH))
            }

            lead.add(SongBeatNote(b + 0.5, LANE_CHH, SND_CHH))
            lead.add(SongBeatNote(b + 0.75, LANE_KICK, SND_KICK))

            // Beat 2: 3-pad Snare + Clap + Cowbell/Ride
            lead.add(SongBeatNote(b + 1.0, LANE_SNARE, SND_SNARE))
            lead.add(SongBeatNote(b + 1.0, LANE_CLAP, SND_CLAP))
            lead.add(SongBeatNote(b + 1.0, LANE_RIDE, SND_RIDE))
            lead.add(SongBeatNote(b + 1.5, LANE_RIM, SND_RIM))
            lead.add(SongBeatNote(b + 1.75, LANE_CHH, SND_CHH))

            // Beat 3: Syncopated kick + open hat + cowbell accent
            lead.add(SongBeatNote(b + 2.0, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.0, LANE_COWBELL, SND_COWBELL))
            lead.add(SongBeatNote(b + 2.5, LANE_KICK, SND_KICK))
            lead.add(SongBeatNote(b + 2.5, LANE_OHH, SND_OHH))

            if (bar % 4 == 3 || bar == 21) {
                // Real-drummer climactic 16th-note around-the-toms fill
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_LOW_TOM, SND_LOW_TOM))
                lead.add(SongBeatNote(b + 3.25, LANE_HIGH_TOM, SND_HIGH_TOM))
                lead.add(SongBeatNote(b + 3.5, LANE_MID_TOM, SND_MID_TOM))
                lead.add(SongBeatNote(b + 3.75, LANE_LOW_TOM, SND_LOW_TOM))
            } else {
                lead.add(SongBeatNote(b + 3.0, LANE_SNARE, SND_SNARE))
                lead.add(SongBeatNote(b + 3.0, LANE_RIDE, SND_RIDE))
                lead.add(SongBeatNote(b + 3.5, LANE_KICK, SND_KICK))
                lead.add(SongBeatNote(b + 3.5, LANE_HIGH_TOM, SND_HIGH_TOM))
            }
        }
        // Finale 3-pad full-kit slam
        lead.add(SongBeatNote(88.0, LANE_KICK, SND_KICK))
        lead.add(SongBeatNote(88.0, LANE_SNARE, SND_SNARE))
        lead.add(SongBeatNote(88.0, LANE_CRASH, SND_CRASH))
        backing.add(SongBeatNote(88.0, 13, "bass_43"))

        return buildFingerSong(
            id = "fd_live_drum_solo",
            title = "라이브 핑거 드럼 솔로",
            subtitle = "풀 킷 다이나믹·라이드·카우벨·고속 탐 피날레",
            difficulty = SongDifficulty.ADVANCED,
            bpm = bpm,
            lead = lead,
            backing = backing
        )
    }

    private fun buildFingerSong(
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
            category = SongCategory.FINGER_DRUMMING,
            difficulty = difficulty,
            bpm = bpm,
            chartJson = jsonText,
            chart = parsedChart,
            backingNotes = backingEntries
        )
    }
}
