package com.xmithu16.syncyy.domain

import com.xmithu16.syncyy.data.model.LyricProject
import com.xmithu16.syncyy.data.model.Singer
import com.xmithu16.syncyy.data.model.isDuet
import java.util.Locale

/** Enhanced LRC: a line timestamp plus one timestamp per word. */
object LrcExporter {

    fun export(project: LyricProject): String {
        val timings = TimingBalancer.balance(project.lines, project.timingMode, project.audioDurationMs)
        return buildString {
            appendLine("[ti:${project.metadata.title}]")
            if (project.metadata.artist.isNotBlank()) appendLine("[ar:${project.metadata.artist}]")
            project.lines.forEach { line ->
                val timing = timings[line.id] ?: return@forEach
                append("[${time(timing.beginMs)}]")
                if (line.isInstrumental) {
                    appendLine("\u266a")
                    return@forEach
                }
                if (project.isDuet) {
                    append(
                        when (line.singer) {
                            Singer.ONE -> "v1: "
                            Singer.TWO -> "v2: "
                            Singer.BOTH -> "both: "
                        }
                    )
                }
                if (line.wholeLine) {
                    appendLine(line.words.joinToString(" ") { it.text })
                    return@forEach
                }
                appendLine(
                    line.words.mapNotNull { word ->
                        timing.words[word.id]?.let { "<${time(it.beginMs)}>${word.text}" }
                    }.joinToString(" ")
                )
            }
        }
    }

    private fun time(ms: Long): String =
        String.format(Locale.US, "%02d:%02d.%02d", ms / 60000, ms % 60000 / 1000, ms % 1000 / 10)
}
