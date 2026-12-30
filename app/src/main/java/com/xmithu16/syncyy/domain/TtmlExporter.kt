package com.xmithu16.syncyy.domain

import com.xmithu16.syncyy.data.model.LineRole
import com.xmithu16.syncyy.data.model.LyricProject
import com.xmithu16.syncyy.data.model.Singer
import com.xmithu16.syncyy.data.model.isDuet
import java.util.Locale

object TtmlExporter {

    fun export(project: LyricProject, instrumentalTags: Boolean = true): String {
        val balanced = TimingBalancer.balance(
            lines = project.lines,
            mode = project.timingMode,
            audioDurationMs = project.audioDurationMs
        )

        val timedLines = project.lines.mapNotNull { line ->
            // Without a tag, players see a gap and show their own interlude dots
            if (line.isInstrumental && !instrumentalTags) return@mapNotNull null
            val timing = balanced[line.id] ?: return@mapNotNull null
            line to timing
        }

        // Overlapping duet lines are written in time order
        val ordered = if (project.isDuet) timedLines.sortedBy { it.second.beginMs } else timedLines

        val divBegin = timedLines.minOfOrNull { it.second.beginMs } ?: 0L
        val divEnd = timedLines.maxOfOrNull { it.second.endMs } ?: project.audioDurationMs.coerceAtLeast(0L)

        val sung = timedLines.map { it.first }.filterNot { it.isInstrumental }
        val lineTimed = sung.isNotEmpty() && sung.all { it.wholeLine }

        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine(
            """<tt xmlns="http://www.w3.org/ns/ttml" """ +
                """xmlns:ttm="http://www.w3.org/ns/ttml#metadata" """ +
                """xmlns:itunes="http://music.apple.com/lyric-ttml-internal" """ +
                """itunes:timing="${if (lineTimed) "Line" else "Word"}" """ +
                """xml:lang="${escapeXml(project.metadata.language.ifBlank { "en" })}">"""
        )
        sb.appendLine("  <head>")
        sb.appendLine("    <metadata>")
        sb.appendLine("      <ttm:title>${escapeXml(project.metadata.title.ifBlank { "Untitled Track" })}</ttm:title>")
        val duet = project.isDuet
        if (duet) {
            // Apple Music convention: v1 and v2 are the singers, v1000 is the group
            listOf(
                Triple("v1", "person", project.metadata.singerOne.ifBlank { "Singer 1" }),
                Triple("v2", "person", project.metadata.singerTwo.ifBlank { "Singer 2" }),
                Triple("v1000", "group", "Both")
            ).forEach { (id, type, name) ->
                sb.appendLine("""      <ttm:agent type="$type" xml:id="$id">""")
                sb.appendLine("""        <ttm:name type="full">${escapeXml(name)}</ttm:name>""")
                sb.appendLine("      </ttm:agent>")
            }
        }
        if (project.metadata.artist.isNotBlank()) {
            sb.appendLine("""      <ttm:agent type="person" xml:id="artist">""")
            sb.appendLine("""        <ttm:name type="full">${escapeXml(project.metadata.artist)}</ttm:name>""")
            sb.appendLine("      </ttm:agent>")
        }
        sb.appendLine("      <ttm:desc>Generated with Syncyy by xMithu16</ttm:desc>")
        sb.appendLine("    </metadata>")
        sb.appendLine("  </head>")
        sb.appendLine("  <body>")
        sb.appendLine("""    <div begin="${formatTtmlTime(divBegin)}" end="${formatTtmlTime(divEnd)}">""")

        var lineCounter = 1
        ordered.forEach { (line, lineTiming) ->
            val key = "L$lineCounter"
            lineCounter++

            if (line.role == LineRole.INSTRUMENTAL) {
                sb.appendLine(
                    """      <p begin="${formatTtmlTime(lineTiming.beginMs)}" end="${formatTtmlTime(lineTiming.endMs)}" itunes:key="$key" ttm:role="x-instrumental" />"""
                )
                return@forEach
            }

            val roleAttr = if (line.role == LineRole.BACKING) """ ttm:role="x-bg"""" else ""
            val agentAttr = if (!duet) "" else when (line.singer) {
                Singer.ONE -> """ ttm:agent="v1""""
                Singer.TWO -> """ ttm:agent="v2""""
                Singer.BOTH -> """ ttm:agent="v1000""""
            }
            sb.append(
                """      <p begin="${formatTtmlTime(lineTiming.beginMs)}" end="${formatTtmlTime(lineTiming.endMs)}" itunes:key="$key"$roleAttr$agentAttr>"""
            )

            val timedWords = line.words.mapNotNull { w ->
                val wt = lineTiming.words[w.id] ?: return@mapNotNull null
                w to wt
            }

            if (line.wholeLine && lineTimed) {
                val text = escapeXml(line.words.joinToString(" ") { it.text })
                sb.append(if (line.role == LineRole.BACKING) """<span ttm:role="x-bg">$text</span>""" else text)
                sb.appendLine("</p>")
                return@forEach
            }

            if (line.role == LineRole.BACKING) {
                sb.append("""<span ttm:role="x-bg">""")
            }

            timedWords.forEachIndexed { idx, (word, wt) ->
                if (idx > 0) sb.append(" ")
                sb.append(
                    """<span begin="${formatTtmlTime(wt.beginMs)}" end="${formatTtmlTime(wt.endMs)}">${escapeXml(word.text)}</span>"""
                )
            }

            if (line.role == LineRole.BACKING) {
                sb.append("</span>")
            }

            sb.appendLine("</p>")
        }

        sb.appendLine("    </div>")
        sb.appendLine("  </body>")
        sb.append("</tt>")
        return sb.toString()
    }

    fun formatTtmlTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val millis = safe % 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d.%03d", hours, minutes, seconds, millis)
        } else {
            String.format(Locale.US, "%02d:%02d.%03d", minutes, seconds, millis)
        }
    }

    fun formatDisplayTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val millis = safe % 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d.%03d", minutes, seconds, millis)
    }

    private fun escapeXml(input: String): String {
        return buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> append(ch)
                }
            }
        }
    }
}
