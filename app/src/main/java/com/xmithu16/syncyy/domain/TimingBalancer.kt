package com.xmithu16.syncyy.domain

import com.xmithu16.syncyy.data.model.BalancedLineTiming
import com.xmithu16.syncyy.data.model.BalancedWordTiming
import com.xmithu16.syncyy.data.model.LyricLine
import com.xmithu16.syncyy.data.model.Singer
import com.xmithu16.syncyy.data.model.TimingMode
import kotlin.math.max
import kotlin.math.min

/**
 * Anti-jump timing balancer for word-level TTML lyrics.
 *
 * In BALANCED mode:
 * - Clamps out-of-order or overlapping timestamps so time is monotonically non-decreasing.
 * - Auto-fills missing end times using the next word's start time or sensible defaults.
 * - Enforces a minimum word duration (120ms) when space permits.
 * - Smooths tiny inter-word gaps (< 85ms) within the same line to prevent highlight flicker.
 *
 * In STRICT mode:
 * - Preserves raw user-stamped timestamps with only minimal validity clamping (end >= begin).
 */
object TimingBalancer {

    const val MIN_WORD_DURATION_MS = 120L
    const val DEFAULT_LAST_WORD_DURATION_MS = 550L
    const val TINY_GAP_THRESHOLD_MS = 85L
    const val DEFAULT_INSTRUMENTAL_DURATION_MS = 3000L

    fun balance(
        lines: List<LyricLine>,
        mode: TimingMode,
        audioDurationMs: Long = 0L
    ): Map<String, BalancedLineTiming> {
        @Suppress("NAME_SHADOWING")
        val lines = closeBreaks(lines)
        if (lines.none { it.singer == Singer.TWO }) return balanceTrack(lines, mode, audioDurationMs)
        val (second, first) = lines.partition { it.singer == Singer.TWO && !it.isInstrumental }
        val merged = balanceTrack(first, mode, audioDurationMs) + balanceTrack(second, mode, audioDurationMs)
        return LinkedHashMap<String, BalancedLineTiming>().apply {
            lines.forEach { line -> merged[line.id]?.let { put(line.id, it) } }
        }
    }

    /** A break with no held end lasts until whatever is stamped next. */
    private fun closeBreaks(lines: List<LyricLine>): List<LyricLine> = lines.mapIndexed { index, line ->
        val begin = line.instrumentalBeginMs
        val end = line.instrumentalEndMs
        // Older projects saved a fixed 3 second end, treat that as automatic too
        if (!line.isInstrumental || begin == null ||
            (end != null && end != begin + DEFAULT_INSTRUMENTAL_DURATION_MS)
        ) {
            line
        } else {
            val next = lines.drop(index + 1).firstNotNullOfOrNull { later ->
                val start = if (later.isInstrumental) {
                    later.instrumentalBeginMs
                } else {
                    later.words.firstNotNullOfOrNull { it.beginMs }
                }
                start?.takeIf { it > begin }
            }
            if (next == null) line else line.copy(instrumentalEndMs = next)
        }
    }

    private fun balanceTrack(
        lines: List<LyricLine>,
        mode: TimingMode,
        audioDurationMs: Long = 0L
    ): Map<String, BalancedLineTiming> {
        val maxTime = if (audioDurationMs > 0L) audioDurationMs else Long.MAX_VALUE / 2

        // Flatten all stamped words across non-instrumental lines in order
        data class FlatWord(
            val lineIndex: Int,
            val wordIndex: Int,
            val wordId: String,
            val rawBegin: Long,
            val rawEnd: Long?,
            val customEnd: Boolean,
            val wholeLine: Boolean
        )

        val flatWords = mutableListOf<FlatWord>()
        lines.forEachIndexed { lineIdx, line ->
            if (!line.isInstrumental) {
                line.words.forEachIndexed { wordIdx, word ->
                    val b = word.beginMs
                    if (b != null) {
                        flatWords.add(
                            FlatWord(
                                lineIndex = lineIdx,
                                wordIndex = wordIdx,
                                wordId = word.id,
                                rawBegin = b.coerceIn(0L, maxTime),
                                rawEnd = word.endMs?.coerceIn(0L, maxTime),
                                customEnd = word.customEnd,
                                wholeLine = line.wholeLine
                            )
                        )
                    }
                }
            }
        }

        val resolvedWords = HashMap<String, BalancedWordTiming>(flatWords.size)

        if (mode == TimingMode.STRICT) {
            for (i in flatWords.indices) {
                val fw = flatWords[i]
                val begin = fw.rawBegin
                val nextBegin = flatWords.getOrNull(i + 1)?.rawBegin
                val fallbackEnd = if (nextBegin != null && nextBegin > begin) {
                    min(nextBegin, begin + DEFAULT_LAST_WORD_DURATION_MS)
                } else {
                    min(maxTime, begin + DEFAULT_LAST_WORD_DURATION_MS)
                }
                val end = max(begin + 1L, fw.rawEnd ?: fallbackEnd).coerceAtMost(maxTime)
                resolvedWords[fw.wordId] = BalancedWordTiming(
                    wordId = fw.wordId,
                    beginMs = begin,
                    endMs = max(begin, end)
                )
            }
        } else {
            // BALANCED anti-jump pass
            var cursorMs = 0L
            for (i in flatWords.indices) {
                val fw = flatWords[i]
                val nextFw = flatWords.getOrNull(i + 1)

                // 1. Clamp out-of-order begin against previous word's end
                val begin = max(fw.rawBegin, cursorMs).coerceAtMost(maxTime)

                // 2. Determine raw or auto-filled end
                val nextRawBegin = nextFw?.rawBegin
                val isSameLineAsNext = nextFw != null && nextFw.lineIndex == fw.lineIndex

                var end = when {
                    fw.rawEnd != null && fw.rawEnd > begin -> fw.rawEnd
                    nextRawBegin != null && nextRawBegin > begin -> {
                        if (isSameLineAsNext || fw.wholeLine) {
                            // A whole line stays up until the next one starts
                            nextRawBegin
                        } else {
                            // End of line: cap sustain so it doesn't stretch across a long instrumental gap
                            min(nextRawBegin, begin + 900L)
                        }
                    }
                    else -> min(maxTime, begin + if (fw.wholeLine) 5000L else DEFAULT_LAST_WORD_DURATION_MS)
                }

                // 3. Enforce minimum word duration (without overshooting maxTime)
                if (end - begin < MIN_WORD_DURATION_MS) {
                    end = min(maxTime, begin + MIN_WORD_DURATION_MS)
                }

                // 4. Prevent overlap with next word if next word starts after begin + min duration,
                //    or smooth tiny inter-word gaps within the same line
                if (nextRawBegin != null && isSameLineAsNext) {
                    val clampedNextBegin = max(nextRawBegin, begin + MIN_WORD_DURATION_MS)
                    if (end > clampedNextBegin) {
                        end = clampedNextBegin
                    } else {
                        val gap = clampedNextBegin - end
                        if (!fw.customEnd && gap in 1..TINY_GAP_THRESHOLD_MS) {
                            end = clampedNextBegin
                        }
                    }
                } else if (nextRawBegin != null && end > nextRawBegin && nextRawBegin > begin) {
                    end = nextRawBegin
                }

                end = max(begin, end).coerceAtMost(maxTime)
                cursorMs = end

                resolvedWords[fw.wordId] = BalancedWordTiming(
                    wordId = fw.wordId,
                    beginMs = begin,
                    endMs = end
                )
            }
        }

        // Words must not ring on into an instrumental break
        if (mode == TimingMode.BALANCED) {
            lines.filter { it.isInstrumental }.mapNotNull { it.instrumentalBeginMs }.forEach { breakAt ->
                resolvedWords.entries.forEach { entry ->
                    val word = entry.value
                    if (word.beginMs < breakAt && word.endMs > breakAt) entry.setValue(word.copy(endMs = breakAt))
                }
            }
        }

        // Build line-level timings from resolved words (or instrumental markers)
        val result = LinkedHashMap<String, BalancedLineTiming>(lines.size)
        lines.forEachIndexed { index, line ->
            if (line.isInstrumental) {
                val begin = line.instrumentalBeginMs
                if (begin != null) {
                    val end = (line.instrumentalEndMs ?: (begin + DEFAULT_INSTRUMENTAL_DURATION_MS))
                        .coerceAtLeast(begin + 200L)
                        .coerceAtMost(maxTime)
                    result[line.id] = BalancedLineTiming(
                        lineId = line.id,
                        beginMs = begin.coerceAtMost(maxTime),
                        endMs = end,
                        words = emptyMap()
                    )
                }
            } else {
                val lineWords = LinkedHashMap<String, BalancedWordTiming>()
                var minBegin = Long.MAX_VALUE
                var maxEnd = 0L
                line.words.forEach { w ->
                    val bw = resolvedWords[w.id]
                    if (bw != null) {
                        lineWords[w.id] = bw
                        if (bw.beginMs < minBegin) minBegin = bw.beginMs
                        if (bw.endMs > maxEnd) maxEnd = bw.endMs
                    }
                }
                if (lineWords.isNotEmpty()) {
                    result[line.id] = BalancedLineTiming(
                        lineId = line.id,
                        beginMs = minBegin,
                        endMs = max(minBegin, maxEnd),
                        words = lineWords
                    )
                }
            }
        }
        return result
    }
}
