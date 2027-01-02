package com.xmithu16.syncyy.domain

import com.xmithu16.syncyy.data.model.LyricLine
import com.xmithu16.syncyy.data.model.WordPointer

data class ExportProblem(val pointer: WordPointer, val message: String)

/** Things worth fixing before sharing: missed words and words tapped out of order. */
object ExportCheck {
    fun problems(lines: List<LyricLine>): List<ExportProblem> = lines.flatMapIndexed { l, line ->
        if (line.isInstrumental) return@flatMapIndexed emptyList()
        val found = mutableListOf<ExportProblem>()
        val missed = line.words.indices.filter { !line.words[it].isStamped }
        if (missed.isNotEmpty()) {
            val what = if (missed.size == 1) "“${line.words[missed[0]].text}” isn't tapped"
            else "${missed.size} words aren't tapped"
            found += ExportProblem(WordPointer(l, missed[0]), "Line ${l + 1}: $what")
        }
        var last = -1L
        line.words.forEachIndexed { w, word ->
            val begin = word.beginMs ?: return@forEachIndexed
            if (begin < last) {
                found += ExportProblem(WordPointer(l, w), "Line ${l + 1}: “${word.text}” starts before the word before it")
            }
            last = begin
        }
        found
    }
}
