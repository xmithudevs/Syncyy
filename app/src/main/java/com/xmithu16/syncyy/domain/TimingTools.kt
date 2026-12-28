package com.xmithu16.syncyy.domain

import com.xmithu16.syncyy.data.model.LyricLine

object TimingTools {

    /** Moves every stamp by [deltaMs], never below zero. */
    fun shift(lines: List<LyricLine>, deltaMs: Long): List<LyricLine> {
        fun Long.moved() = (this + deltaMs).coerceAtLeast(0L)
        return lines.map { line ->
            line.copy(
                words = line.words.map { it.copy(beginMs = it.beginMs?.moved(), endMs = it.endMs?.moved()) },
                instrumentalBeginMs = line.instrumentalBeginMs?.moved(),
                instrumentalEndMs = line.instrumentalEndMs?.moved()
            )
        }
    }

    fun clear(lines: List<LyricLine>): List<LyricLine> = lines.map { line ->
        line.copy(
            words = line.words.map { it.copy(beginMs = null, endMs = null) },
            instrumentalBeginMs = null,
            instrumentalEndMs = null
        )
    }
}
