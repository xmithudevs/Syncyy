package com.xmithu16.syncyy.domain

import com.xmithu16.syncyy.data.model.LineRole
import com.xmithu16.syncyy.data.model.LyricLine
import com.xmithu16.syncyy.data.model.LyricWord
import com.xmithu16.syncyy.data.model.Singer

data class LyricsParseResult(
    val lines: List<LyricLine>,
    val strippedTimestamps: Boolean,
    val detectedTitle: String? = null,
    val detectedArtist: String? = null
)

object LyricsParser {

    // Matches standard LRC line timestamps like [01:23.45], [01:23.456], [01:23]
    private val lineTimestampRegex = Regex("""\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?]""")

    // Matches inline enhanced LRC word timestamps like <01:23.45> or <01:23.456>
    private val inlineTimestampRegex = Regex("""<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")

    // Matches LRC metadata tags like [ti:Title], [ar:Artist], [al:Album], [by:Creator], [offset:0], [length:...]
    private val metadataTagRegex = Regex("""^\[([a-zA-Z]{2,8}):(.*)]$""")

    // Matches instrumental break markers
    private val instrumentalRegex = Regex(
        """^(?:\[?\s*(?:instrumental|inst\.?|interlude|break|music|solo)\s*]?|♪+|🎵+|---+|\.\.\.)$""",
        RegexOption.IGNORE_CASE
    )

    private val singerRegex = Regex(
        """^(?:\[(v1|v2|both)]|(v1|v2|both):)\s*""",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawInput: String): LyricsParseResult {
        if (rawInput.isBlank()) {
            return LyricsParseResult(lines = emptyList(), strippedTimestamps = false)
        }

        var strippedTimestamps = false
        var detectedTitle: String? = null
        var detectedArtist: String? = null
        val parsedLines = mutableListOf<LyricLine>()

        rawInput.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEach

            val metaMatch = metadataTagRegex.matchEntire(trimmed)
            if (metaMatch != null) {
                val key = metaMatch.groupValues[1].lowercase()
                val value = metaMatch.groupValues[2].trim()
                when (key) {
                    "ti", "title" -> if (value.isNotEmpty()) detectedTitle = value
                    "ar", "artist" -> if (value.isNotEmpty()) detectedArtist = value
                }
                strippedTimestamps = true
                return@forEach
            }

            var cleaned = trimmed
            if (lineTimestampRegex.containsMatchIn(cleaned)) {
                strippedTimestamps = true
                cleaned = lineTimestampRegex.replace(cleaned, " ")
            }
            if (inlineTimestampRegex.containsMatchIn(cleaned)) {
                strippedTimestamps = true
                cleaned = inlineTimestampRegex.replace(cleaned, " ")
            }

            cleaned = cleaned.replace(Regex("""\s+"""), " ").trim()
            if (cleaned.isEmpty()) return@forEach

            // Duet markers: "v1:", "v2:", "both:" or "[v2]" at the start of a line
            var singer = Singer.ONE
            singerRegex.find(cleaned)?.let { match ->
                val tag = (match.groupValues[1] + match.groupValues[2]).lowercase()
                singer = when (tag) {
                    "v2" -> Singer.TWO
                    "both" -> Singer.BOTH
                    else -> Singer.ONE
                }
                cleaned = cleaned.substring(match.range.last + 1).trim()
            }
            if (cleaned.isEmpty()) return@forEach

            if (instrumentalRegex.matches(cleaned)) {
                parsedLines.add(
                    LyricLine(
                        words = listOf(LyricWord(text = "Instrumental")),
                        role = LineRole.INSTRUMENTAL
                    )
                )
                return@forEach
            }

            // Detect backing vocal lines wrapped in parentheses e.g. "(ooh, yeah)"
            val isBacking = cleaned.startsWith("(") && cleaned.endsWith(")") && cleaned.length > 2
            val textForTokens = if (isBacking) {
                cleaned.removePrefix("(").removeSuffix(")").trim()
            } else {
                cleaned
            }

            val words = tokenizeLine(textForTokens)
            if (words.isNotEmpty()) {
                parsedLines.add(
                    LyricLine(
                        words = words,
                        role = if (isBacking) LineRole.BACKING else LineRole.MAIN,
                        singer = singer
                    )
                )
            }
        }

        return LyricsParseResult(
            lines = parsedLines,
            strippedTimestamps = strippedTimestamps,
            detectedTitle = detectedTitle,
            detectedArtist = detectedArtist
        )
    }

    /** Joins each line into a single block so it is stamped with one tap. */
    fun asWholeLines(lines: List<LyricLine>): List<LyricLine> = lines.map { line ->
        if (line.isInstrumental) line
        else line.copy(words = listOf(LyricWord(text = line.words.joinToString(" ") { it.text })), wholeLine = true)
    }

    fun tokenizeLine(lineText: String): List<LyricWord> {
        return lineText
            .trim()
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .map { token -> LyricWord(text = token) }
    }
}
