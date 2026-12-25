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

@Serializable
data class LyricWord(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val beginMs: Long? = null,
    val endMs: Long? = null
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
    val instrumentalEndMs: Long? = null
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
    val language: String = "en"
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
