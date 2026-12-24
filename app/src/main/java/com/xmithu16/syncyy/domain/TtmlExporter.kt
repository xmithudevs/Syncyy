package com.xmithu16.syncyy.domain

import com.xmithu16.syncyy.data.model.LineRole
import com.xmithu16.syncyy.data.model.LyricProject
import java.util.Locale

object TtmlExporter {

    fun export(project: LyricProject): String {
        val balanced = TimingBalancer.balance(
            lines = project.lines,
            mode = project.timingMode,
            audioDurationMs = project.audioDurationMs
        )

        val timedLines = project.lines.mapNotNull { line ->
            val timing = balanced[line.id] ?: return@mapNotNull null
            line to timing
        }

        val divBegin = timedLines.minOfOrNull { it.second.beginMs } ?: 0L
        val divEnd = timedLines.maxOfOrNull { it.second.endMs } ?: project.audioDurationMs.coerceAtLeast(0L)

        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine(
            """<tt xmlns="http://www.w3.org/ns/ttml" """ +
                """xmlns:ttm="http://www.w3.org/ns/ttml#metadata" """ +
                """xmlns:itunes="http://music.apple.com/lyric-ttml-internal" """ +
                """itunes:timing="Word" """ +
                """xml:lang="${escapeXml(project.metadata.language.ifBlank { "en" })}">"""
        )
        sb.appendLine("  <head>")
        sb.appendLine("    <metadata>")
        sb.appendLine("      <ttm:title>${escapeXml(project.metadata.title.ifBlank { "Untitled Track" })}</ttm:title>")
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
        timedLines.forEach { (line, lineTiming) ->
            val key = "L$lineCounter"
            lineCounter++

            if (line.role == LineRole.INSTRUMENTAL) {
                sb.appendLine(
                    """      <p begin="${formatTtmlTime(lineTiming.beginMs)}" end="${formatTtmlTime(lineTiming.endMs)}" itunes:key="$key" ttm:role="x-instrumental" />"""
                )
                return@forEach
            }

            val roleAttr = if (line.role == LineRole.BACKING) """ ttm:role="x-bg"""" else ""
            sb.append(
                """      <p begin="${formatTtmlTime(lineTiming.beginMs)}" end="${formatTtmlTime(lineTiming.endMs)}" itunes:key="$key"$roleAttr>"""
            )

            val timedWords = line.words.mapNotNull { w ->
                val wt = lineTiming.words[w.id] ?: return@mapNotNull null
                w to wt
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
