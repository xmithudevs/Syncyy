package com.xmithu16.syncyy.domain

import com.xmithu16.syncyy.data.model.LineRole
import com.xmithu16.syncyy.data.model.LyricLine
import com.xmithu16.syncyy.data.model.LyricWord
import com.xmithu16.syncyy.data.model.Singer
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

/** Reads TTML or timed LRC, keeping the timestamps so they can be edited. */
object SyncedImporter {

    fun parse(text: String): List<LyricLine> {
        val clean = text.trim().removePrefix("\uFEFF")
        return if (clean.startsWith("<")) parseTtml(clean) else parseLrc(clean)
    }

    private fun parseTtml(xml: String): List<LyricLine> {
        require(!xml.contains("<!DOCTYPE", ignoreCase = true)) { "DOCTYPE is not supported" }
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(xml.byteInputStream(Charsets.UTF_8))
        val paragraphs = doc.getElementsByTagName("p")
        val result = mutableListOf<LyricLine>()
        for (i in 0 until paragraphs.length) {
            val p = paragraphs.item(i) as Element
            val singer = when (p.getAttribute("ttm:agent")) {
                "v2" -> Singer.TWO
                "v1000" -> Singer.BOTH
                else -> Singer.ONE
            }
            if (p.getAttribute("ttm:role") == "x-instrumental") {
                result += instrumental(time(p.getAttribute("begin")), time(p.getAttribute("end")))
                continue
            }
            val spans = p.getElementsByTagName("span")
            val main = mutableListOf<LyricWord>()
            val backing = mutableListOf<LyricWord>()
            var previous: Element? = null
            for (j in 0 until spans.length) {
                val span = spans.item(j) as Element
                val begin = time(span.getAttribute("begin"))
                // Wrapper spans only group words
                if (begin == null || span.getElementsByTagName("span").length > 0) continue
                val word = LyricWord(text = span.textContent.trim(), beginMs = begin, endMs = time(span.getAttribute("end")))
                if (word.text.isEmpty()) continue
                val inBacking = (span.parentNode as? Element)?.getAttribute("ttm:role") == "x-bg" ||
                    span.getAttribute("ttm:role") == "x-bg"
                val target = if (inBacking) backing else main
                // No space after the previous span means same word
                val before = previous
                if (before != null && span.previousSibling?.isSameNode(before) == true && target.isNotEmpty()) {
                    val last = target.removeAt(target.lastIndex)
                    target += last.copy(text = last.text + word.text, endMs = word.endMs)
                } else {
                    target += word
                }
                previous = span
            }
            // Line timed files have the text straight inside the paragraph
            val lineBegin = time(p.getAttribute("begin"))
            val lineText = p.textContent.trim()
            if (main.isEmpty() && backing.isEmpty() && lineBegin != null && lineText.isNotEmpty()) {
                var timedChild = false
                for (j in 0 until spans.length) {
                    if ((spans.item(j) as Element).getAttribute("begin").isNotEmpty()) timedChild = true
                }
                if (!timedChild) {
                    val wrapped = (0 until spans.length).any { (spans.item(it) as Element).getAttribute("ttm:role") == "x-bg" }
                    result += LyricLine(
                        words = listOf(LyricWord(text = lineText, beginMs = lineBegin, endMs = time(p.getAttribute("end")))),
                        role = if (wrapped) LineRole.BACKING else LineRole.MAIN,
                        singer = singer,
                        wholeLine = true
                    )
                }
            }
            if (main.isNotEmpty()) result += LyricLine(words = main, singer = singer)
            if (backing.isNotEmpty()) result += LyricLine(words = backing, role = LineRole.BACKING, singer = singer)
        }
        return result
    }

    private val lineStamp = Regex("""^\[(\d{1,3}:\d{2}(?:[.:]\d{1,3})?)]\s*""")
    private val wordStamp = Regex("""<(\d{1,3}:\d{2}(?:[.:]\d{1,3})?)>([^<]*)""")

    private fun parseLrc(text: String): List<LyricLine> = text.lineSequence().mapNotNull { raw ->
        val match = lineStamp.find(raw.trim()) ?: return@mapNotNull null
        val begin = time(match.groupValues[1])
        var rest = raw.trim().substring(match.range.last + 1)
        var singer = Singer.ONE
        listOf("v1:" to Singer.ONE, "v2:" to Singer.TWO, "both:" to Singer.BOTH)
            .firstOrNull { rest.startsWith(it.first, ignoreCase = true) }
            ?.let { (tag, value) -> singer = value; rest = rest.substring(tag.length).trim() }
        if (rest.isBlank()) return@mapNotNull null
        if (rest.trim() == "\u266a") return@mapNotNull instrumental(begin, null)
        val stamped = wordStamp.findAll(rest).toList()
        val words = if (stamped.isNotEmpty()) {
            stamped.flatMap { m ->
                LyricsParser.tokenizeLine(m.groupValues[2]).mapIndexed { i, w ->
                    if (i == 0) w.copy(beginMs = time(m.groupValues[1])) else w
                }
            }
        } else {
            LyricsParser.tokenizeLine(rest).mapIndexed { i, w -> if (i == 0) w.copy(beginMs = begin) else w }
        }
        if (words.isEmpty()) null else LyricLine(words = words, singer = singer)
    }.toList()

    private fun instrumental(begin: Long?, end: Long?) = LyricLine(
        words = listOf(LyricWord(text = "Instrumental")),
        role = LineRole.INSTRUMENTAL,
        instrumentalBeginMs = begin,
        instrumentalEndMs = end
    )

    /** Accepts 12.5s, mm:ss.fff, hh:mm:ss.fff and mm:ss:ff. */
    fun time(value: String): Long? {
        if (value.isBlank()) return null
        if (value.endsWith("s")) return value.dropLast(1).toDoubleOrNull()?.let { (it * 1000).toLong() }
        var parts = value.split(":")
        // LRC sometimes writes mm:ss:ff
        if (parts.size == 3 && !value.contains(".") && parts[2].length == 2) {
            parts = listOf(parts[0], parts[1] + "." + parts[2])
        }
        var seconds = 0.0
        for (part in parts) seconds = seconds * 60 + (part.toDoubleOrNull() ?: return null)
        return Math.round(seconds * 1000)
    }
}
