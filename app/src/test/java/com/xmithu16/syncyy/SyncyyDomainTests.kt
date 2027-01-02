package com.xmithu16.syncyy

import com.xmithu16.syncyy.domain.ExportCheck
import com.xmithu16.syncyy.domain.LinkFetch
import com.xmithu16.syncyy.domain.LinkPlatform
import com.xmithu16.syncyy.domain.OnlineLyrics
import com.xmithu16.syncyy.data.model.LineRole
import com.xmithu16.syncyy.data.model.LyricLine
import com.xmithu16.syncyy.data.model.LyricProject
import com.xmithu16.syncyy.data.model.LyricWord
import com.xmithu16.syncyy.data.model.ProjectMetadata
import com.xmithu16.syncyy.data.model.Singer
import com.xmithu16.syncyy.data.model.TimingMode
import com.xmithu16.syncyy.domain.LrcExporter
import com.xmithu16.syncyy.domain.LyricsParser
import com.xmithu16.syncyy.domain.SyncedImporter
import com.xmithu16.syncyy.domain.TimingTools
import com.xmithu16.syncyy.domain.TimingBalancer
import com.xmithu16.syncyy.domain.TtmlExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncyyDomainTests {

    @Test
    fun `parser strips lrc timestamps, extracts metadata, preserves instrumental, and detects backing`() {
        val raw = """
            [ti:Midnight Echo]
            [ar:Nova]
            [00:12.34]Hello <00:12.80>world
            [00:15.00][Instrumental]
            [00:22.10](ooh yeah)
        """.trimIndent()

        val result = LyricsParser.parse(raw)
        assertTrue(result.strippedTimestamps)
        assertEquals("Midnight Echo", result.detectedTitle)
        assertEquals("Nova", result.detectedArtist)
        assertEquals(3, result.lines.size)

        assertEquals(listOf("Hello", "world"), result.lines[0].words.map { it.text })
        assertEquals(LineRole.MAIN, result.lines[0].role)

        assertEquals(LineRole.INSTRUMENTAL, result.lines[1].role)

        assertEquals(LineRole.BACKING, result.lines[2].role)
        assertEquals(listOf("ooh", "yeah"), result.lines[2].words.map { it.text })
    }

    @Test
    fun `parser reports strippedTimestamps false for plain lyrics`() {
        val result = LyricsParser.parse("First line here\nSecond line")
        assertFalse(result.strippedTimestamps)
        assertEquals(2, result.lines.size)
        assertEquals(3, result.lines[0].words.size)
    }

    @Test
    fun `timing balancer clamps overlaps, enforces min duration, and smooths tiny gaps`() {
        val w1 = LyricWord(id = "w1", text = "One", beginMs = 1000L, endMs = 1050L) // < 120ms min
        val w2 = LyricWord(id = "w2", text = "Two", beginMs = 1150L, endMs = 1400L)
        val w3 = LyricWord(id = "w3", text = "Three", beginMs = 1440L, endMs = null) // 40ms gap from w2 (<85ms)
        val line = LyricLine(id = "l1", words = listOf(w1, w2, w3))

        val balanced = TimingBalancer.balance(
            lines = listOf(line),
            mode = TimingMode.BALANCED,
            audioDurationMs = 5000L
        )

        val lTiming = balanced["l1"]!!
        val bw1 = lTiming.words["w1"]!!
        val bw2 = lTiming.words["w2"]!!
        val bw3 = lTiming.words["w3"]!!

        assertTrue(bw1.endMs - bw1.beginMs >= TimingBalancer.MIN_WORD_DURATION_MS)
        assertTrue(bw2.beginMs >= bw1.endMs)
        // Tiny 40ms gap between w2.end (1400) and w3.begin (1440) should be bridged
        assertEquals(bw3.beginMs, bw2.endMs)
        assertTrue(bw3.endMs > bw3.beginMs)
    }

    @Test
    fun `ttml exporter outputs valid word-level spans and metadata`() {
        val project = LyricProject(
            metadata = ProjectMetadata(title = "Test & Song", artist = "xMithu16", language = "en"),
            audioDurationMs = 10_000L,
            lines = listOf(
                LyricLine(
                    id = "l1",
                    words = listOf(
                        LyricWord(id = "w1", text = "Shine", beginMs = 1000L, endMs = 1500L),
                        LyricWord(id = "w2", text = "bright", beginMs = 1520L, endMs = 2100L)
                    )
                ),
                LyricLine(
                    id = "l2",
                    role = LineRole.BACKING,
                    words = listOf(
                        LyricWord(id = "w3", text = "oh", beginMs = 2200L, endMs = 2600L)
                    )
                )
            )
        )

        val xml = TtmlExporter.export(project)
        assertTrue(xml.contains("""itunes:timing="Word""""))
        assertTrue(xml.contains("""<ttm:title>Test &amp; Song</ttm:title>"""))
        assertTrue(xml.contains("""<ttm:name type="full">xMithu16</ttm:name>"""))
        assertTrue(xml.contains("""<span begin="00:01.000" end="00:01.520">Shine</span>"""))
        assertTrue(xml.contains("""<span ttm:role="x-bg"><span begin="00:02.200" end="00:02.600">oh</span></span>"""))
    }

    @Test
    fun `duet markers set the singer and export as TTML agents`() {
        val lines = LyricsParser.parse("v1: hello\nv2: there\n[both] friend").lines
        assertEquals(listOf(Singer.ONE, Singer.TWO, Singer.BOTH), lines.map { it.singer })
        assertEquals(listOf("there"), lines[1].words.map { it.text })

        val stamped = TimingTools.shift(
            lines.mapIndexed { i, line ->
                line.copy(words = line.words.map { it.copy(beginMs = 1000L * (i + 1)) })
            },
            500L
        )
        val project = LyricProject(lines = stamped)
        val ttml = TtmlExporter.export(project)
        assertTrue(ttml.contains("ttm:agent=\"v2\""))
        assertTrue(ttml.contains("ttm:agent=\"v1000\""))
        assertTrue(LrcExporter.export(project).contains("[00:01.50]v1: <00:01.50>hello"))
    }

    @Test
    fun `solo ttml has no agent attributes`() {
        val line = LyricLine(words = listOf(LyricWord(text = "solo", beginMs = 0L)))
        assertFalse(TtmlExporter.export(LyricProject(lines = listOf(line))).contains("ttm:agent="))
    }

    @Test
    fun `duet singers keep overlapping timings`() {
        val a = LyricLine(id = "a", words = listOf(LyricWord(id = "a1", text = "hi", beginMs = 1000L, endMs = 2000L)))
        val b = LyricLine(
            id = "b",
            singer = Singer.TWO,
            words = listOf(LyricWord(id = "b1", text = "yo", beginMs = 1200L, endMs = 1800L))
        )
        val result = TimingBalancer.balance(listOf(a, b), TimingMode.BALANCED, 5000L)
        assertEquals(1200L, result["b"]!!.beginMs)
        assertEquals(2000L, result["a"]!!.endMs)
    }

    @Test
    fun `exported ttml and lrc can be opened again`() {
        val line = LyricLine(
            singer = Singer.TWO,
            words = listOf(
                LyricWord(text = "back", beginMs = 1000L, endMs = 1500L),
                LyricWord(text = "again", beginMs = 1500L, endMs = 2000L)
            )
        )
        val project = LyricProject(lines = listOf(line))
        listOf(TtmlExporter.export(project), LrcExporter.export(project)).forEach { text ->
            val opened = SyncedImporter.parse(text).single()
            assertEquals(Singer.TWO, opened.singer)
            assertEquals(listOf("back", "again"), opened.words.map { it.text })
            assertEquals(listOf<Long?>(1000L, 1500L), opened.words.map { it.beginMs })
        }
    }

    @Test
    fun `hand set word end is exported exactly and words stay whole`() {
        val line = LyricLine(
            words = listOf(
                LyricWord(text = "known", beginMs = 1000L, endMs = 1950L, customEnd = true),
                LyricWord(text = "now", beginMs = 2000L)
            )
        )
        val ttml = TtmlExporter.export(LyricProject(lines = listOf(line)))
        assertTrue(ttml.contains("""end="00:01.950">known</span>"""))
    }

    @Test
    fun `instrumental break lasts until the next lyric`() {
        val pause = LyricLine(id = "i", role = LineRole.INSTRUMENTAL, instrumentalBeginMs = 1000L)
        val next = LyricLine(words = listOf(LyricWord(text = "go", beginMs = 9000L)))
        val result = TimingBalancer.balance(listOf(pause, next), TimingMode.BALANCED, 20000L)
        assertEquals(9000L, result["i"]!!.endMs)
    }

    @Test
    fun `whole lines export as line timing and reopen`() {
        val lines = LyricsParser.asWholeLines(LyricsParser.parse("hello there\ngood bye").lines)
        val stamped = lines.mapIndexed { i, line ->
            line.copy(words = line.words.map { it.copy(beginMs = 1000L + i * 4000L) })
        }
        val ttml = TtmlExporter.export(LyricProject(lines = stamped))
        assertTrue(ttml.contains("""itunes:timing="Line""""))
        assertTrue(ttml.contains(">hello there</p>"))
        val back = SyncedImporter.parse(ttml)
        assertEquals("hello there", back.first().words.single().text)
        assertEquals(5000L, back.first().words.single().endMs)
    }

    @Test
    fun `online results become plain lyrics`() {
        val json = kotlinx.serialization.json.Json.parseToJsonElement(
            """[{"trackName":"A","artistName":"B","plainLyrics":null,"syncedLyrics":"[00:01.00] one\n[00:02.00] two"}]"""
        )
        val result = OnlineLyrics.parseLrclib(json).single()
        assertEquals("one\ntwo", result.text)
        assertEquals("Line synced", result.syncLabel)
    }

    @Test
    fun `links are matched to their platform`() {
        assertEquals(LinkPlatform.YOUTUBE, LinkFetch.platformOf("https://youtu.be/abc"))
        assertEquals(LinkPlatform.YT_MUSIC, LinkFetch.platformOf("music.youtube.com/watch?v=abc"))
        assertEquals(LinkPlatform.SOUNDCLOUD, LinkFetch.platformOf("https://soundcloud.com/a/b"))
        assertEquals(null, LinkFetch.platformOf("https://notyoutube.com/x"))
        assertEquals(null, LinkFetch.platformOf("never gonna"))
    }

    @Test
    fun `cobalt replies become a file or a plain message`() {
        val file = LinkFetch.parseCobalt("""{"status":"tunnel","url":"https://x/y","filename":"a.mp3"}""")
        assertEquals("https://x/y", file.url)
        val failed = runCatching {
            LinkFetch.parseCobalt("""{"status":"error","error":{"code":"error.api.auth.key.missing"}}""")
        }.exceptionOrNull()
        assertTrue(failed!!.message!!.contains("server key"))
        assertEquals("3:05", LinkFetch.clock("PT3M5S"))
        assertEquals("My Song.mp3", LinkFetch.fileName("My / Song", "x.mp3"))
    }

    @Test
    fun `export checker finds missed and out of order words`() {
        val line = LyricLine(
            words = listOf(LyricWord(text = "a", beginMs = 2000L), LyricWord(text = "b", beginMs = 1000L), LyricWord(text = "c"))
        )
        val found = ExportCheck.problems(listOf(line))
        assertEquals(listOf(2, 1), found.map { it.pointer.wordIndex })
    }
}

