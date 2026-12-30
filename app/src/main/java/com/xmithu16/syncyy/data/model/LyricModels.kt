package com.xmithu16.syncyy.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class TimingMode {
    BALANCED,
    STRICT
}

@Serializable
enum class LineRole {
    MAIN,
    BACKING,
    INSTRUMENTAL
}

/** Who sings a line in a duet. */
@Serializable
enum class Singer {
    ONE,
    TWO,
    BOTH
}

@Serializable
data class LyricWord(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val beginMs: Long? = null,
    val endMs: Long? = null,
    /** The end was set by hand, so it is kept exactly. */
    val customEnd: Boolean = false
) {
    val isStamped: Boolean
        get() = beginMs != null
}

@Serializable
data class LyricLine(
    val id: String = UUID.randomUUID().toString(),
    val words: List<LyricWord> = emptyList(),
    val role: LineRole = LineRole.MAIN,
    val instrumentalBeginMs: Long? = null,
    val instrumentalEndMs: Long? = null,
    val singer: Singer = Singer.ONE,
    /** Timed as one whole line instead of word by word. */
    val wholeLine: Boolean = false
) {
    val isInstrumental: Boolean
        get() = role == LineRole.INSTRUMENTAL

    val displayText: String
        get() = if (isInstrumental) "Instrumental" else words.joinToString(" ") { it.text }
}

@Serializable
data class ProjectMetadata(
    val title: String = "Untitled Track",
    val artist: String = "",
    val language: String = "en",
    val singerOne: String = "",
    val singerTwo: String = ""
)

@Serializable
data class LyricProject(
    val id: String = UUID.randomUUID().toString(),
    val metadata: ProjectMetadata = ProjectMetadata(),
    val audioUri: String? = null,
    val audioFileName: String? = null,
    val audioDurationMs: Long = 0L,
    val lines: List<LyricLine> = emptyList(),
    val timingMode: TimingMode = TimingMode.BALANCED,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

val LyricProject.isDuet: Boolean
    get() = lines.any { !it.isInstrumental && it.singer != Singer.ONE }

data class WordPointer(
    val lineIndex: Int,
    val wordIndex: Int
)

data class BalancedWordTiming(
    val wordId: String,
    val beginMs: Long,
    val endMs: Long
)

data class BalancedLineTiming(
    val lineId: String,
    val beginMs: Long,
    val endMs: Long,
    val words: Map<String, BalancedWordTiming>
)

@Serializable
data class SavedSession(
    val id: String,
    val name: String,
    val isDraft: Boolean,
    val lastEditedEpochMs: Long,
    val lineCount: Int,
    val stampedPercent: Int,
    val project: LyricProject
)
