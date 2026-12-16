package com.example.rhythm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BmsDtxParserTest {

    @Test
    fun `branches by extension and parses BMS and BME charts accurately`() {
        val bmsContent = """
            #TITLE Cyber Groove
            #BPM 120
            #WAV01 kick.wav
            #WAV02 snare.wav
            #WAV03 hihat.wav
            #00116:01000000
            #00111:00020003
            #00112:01010101
            #00211:01020301
            #00213:02000200
        """.trimIndent()

        val bmsResult = BmsDtxParser.parseByExtension(bmsContent, "cyber_groove.bms")
        assertTrue(bmsResult.isSuccess)
        val parsedBms = bmsResult.getOrThrow()
        assertEquals(ChartFileFormat.BMS, parsedBms.format)
        assertEquals("Cyber Groove", parsedBms.title)
        assertEquals(120.0, parsedBms.bpm, 0.001)
        // Measure 1: 1 (ch16) + 2 (ch11) + 4 (ch12) = 7; Measure 2: 4 (ch11) + 2 (ch13) = 6 -> 13 notes
        assertEquals(13, parsedBms.notes.size)
        assertEquals(10, parsedBms.firstTenNotes.size)
        // First note is at beat 4.0 -> at 120 BPM = 2000ms
        assertEquals(2000L, parsedBms.firstTenNotes[0].timeMs)
        assertEquals(0, parsedBms.firstTenNotes[0].lane)
        assertEquals("kick.wav", parsedBms.firstTenNotes[0].sound)

        // Check BME branching
        val bmeResult = BmsDtxParser.parseByExtension(bmsContent, "STAGE01.BME")
        assertTrue(bmeResult.isSuccess)
        assertEquals(ChartFileFormat.BME, bmeResult.getOrThrow().format)
    }

    @Test
    fun `branches to DTX parser and parses title BPM notes and comments`() {
        val dtxContent = """
            ; Sample DTXMania drum chart
            #TITLE: Neo Tokyo Drums
            #BPM: 150
            #WAV01: bass.wav
            #WAV02: snare.wav
            #WAV03: hh_close.wav
            #00113:01000100 ; Kick on 1 & 3
            #00112:00020002 ; Snare on 2 & 4
            #00111:0303030303030303 ; 8th note Hi-Hats
        """.trimIndent()

        val dtxResult = BmsDtxParser.parseByExtension(dtxContent, "neo_tokyo.dtx")
        assertTrue(dtxResult.isSuccess)
        val parsed = dtxResult.getOrThrow()
        assertEquals(ChartFileFormat.DTX, parsed.format)
        assertEquals("Neo Tokyo Drums", parsed.title)
        assertEquals(150.0, parsed.bpm, 0.001)
        assertEquals(12, parsed.notes.size)
        assertEquals(10, parsed.firstTenNotes.size)
        // At 150 BPM, 1 beat = 400ms, Measure 1 start = 1600ms
        // Simultaneous kick (lane 0) and closed hat (lane 4) at 1600ms
        assertEquals(1600L, parsed.firstTenNotes[0].timeMs)
        assertEquals(0, parsed.firstTenNotes[0].lane)
        assertEquals("bass.wav", parsed.firstTenNotes[0].sound)
    }

    @Test
    fun `handles BPM changes and measure scale in BMS`() {
        val bms = """
            #TITLE Tempo Shift
            #BPM 120
            #BPM0A 240
            #WAV01 kick.wav
            #00002:0.5
            #00008:0A00
            #00016:0100
            #00116:0100
        """.trimIndent()

        val parsed = BmsDtxParser.parseByExtension(bms, "tempo.bms").getOrThrow()
        assertEquals(2, parsed.notes.size)
        // Measure 0 beat 0 has BPM0A = 240 (250ms/beat) and scale 0.5 (2 beats total)
        // Note 0 at beat 0 = 0ms, Note 1 at measure 1 beat 0 (beat 2.0 at 240 BPM) = 500ms
        assertEquals(0L, parsed.notes[0].timeMs)
        assertEquals(500L, parsed.notes[1].timeMs)
    }

    @Test
    fun `returns clear failure on unsupported extension or empty chart`() {
        val unsupported = BmsDtxParser.parseByExtension("#TITLE Foo", "track.txt")
        assertTrue(unsupported.isFailure)

        val emptyDtx = BmsDtxParser.parseByExtension("#TITLE Empty Track\n#BPM: 120", "empty.dtx")
        assertTrue(emptyDtx.isFailure)
    }

    @Test
    fun `parses BMS BGM channel 01, BGA layers, video headers, and Korean difficulty`() {
        val bms = """
            #TITLE Starlight [ANOTHER]
            #BPM 120
            #DIFFICULTY 4
            #WAV01 bgm_main.ogg
            #WAV02 kick.wav
            #BMP01 bg_base.png
            #BMP02 bg_overlay.png
            #VIDEOFILE intro.mp4
            #00101:01000000
            #00104:01000000
            #00107:00020000
            #00116:02000200
        """.trimIndent()

        val parsed = BmsDtxParser.parseByExtension(bms, "starlight.bme").getOrThrow()
        assertEquals("고급", parsed.difficultyLabel)
        assertEquals(1, parsed.bgmNotes.size)
        assertEquals("bgm_main.ogg", parsed.bgmNotes[0].sound)
        assertEquals(2000L, parsed.bgmNotes[0].timeMs)
        assertEquals("intro.mp4", parsed.bgaVideoFile)
        assertEquals("bg_base.png", parsed.staticBgaImage)
        assertEquals(2, parsed.bgaEvents.size)
        assertEquals(0, parsed.bgaEvents[0].layer)
        assertEquals("bg_base.png", parsed.bgaEvents[0].mediaPath)
        assertEquals(1, parsed.bgaEvents[1].layer)
        assertEquals("bg_overlay.png", parsed.bgaEvents[1].mediaPath)
    }

    @Test
    fun `parses DTX BGM channel 01, multi-layer BGA 04 07 55-60, AVI VIDEO, and DLEVEL`() {
        val dtx = """
            #TITLE: DTX Neon Stage
            #BPM: 120
            #DLEVEL: 25
            #WAV01: backing.mp3
            #WAV02: snare.wav
            #BMP01: layer_base.bmp
            #BMP02: layer_top.png
            #BMP03: layer_55.png
            #BMP04: layer_60.png
            #AVI01: stage_mv.avi
            #00001:0100
            #00004:0100
            #00007:0200
            #00054:0100
            #00055:0300
            #00060:0400
            #00012:0200
        """.trimIndent()

        val parsed = BmsDtxParser.parseByExtension(dtx, "neon.dtx").getOrThrow()
        assertEquals("초급", parsed.difficultyLabel)
        assertEquals(1, parsed.bgmNotes.size)
        assertEquals("backing.mp3", parsed.bgmNotes[0].sound)
        assertEquals("stage_mv.avi", parsed.bgaVideoFile)
        assertEquals(5, parsed.bgaEvents.size)
        assertEquals(listOf(-1, 0, 1, 2, 7), parsed.bgaEvents.map { it.layer })
        assertEquals(BgaMediaType.VIDEO, parsed.bgaEvents.first { it.layer == -1 }.type)
        assertEquals("layer_55.png", parsed.bgaEvents.first { it.layer == 2 }.mediaPath)
        assertEquals("layer_60.png", parsed.bgaEvents.first { it.layer == 7 }.mediaPath)
    }
}
