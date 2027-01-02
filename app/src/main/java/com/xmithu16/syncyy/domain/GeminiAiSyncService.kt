package com.xmithu16.syncyy.domain

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.xmithu16.syncyy.data.model.LyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object GeminiAiSyncService {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Serializable
    private data class AiWordTimestamp(
        val lineIndex: Int,
        val wordIndex: Int,
        val beginMs: Long,
        val endMs: Long? = null
    )

    @Serializable
    private data class AiSyncResponse(
        val words: List<AiWordTimestamp> = emptyList()
    )

    /**
     * Sends the audio file + tokenized lyric lines to the chosen Gemini model to generate
     * word-level millisecond timestamps.
     */
    suspend fun synchronize(
        context: Context,
        apiKey: String,
        audioUri: Uri,
        model: GeminiModel,
        lines: List<LyricLine>
    ): Result<List<LyricLine>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            require(cleanKey.isNotEmpty()) { "Gemini API key is required" }

            val mimeType = context.contentResolver.getType(audioUri) ?: "audio/mpeg"
            val audioBytes = context.contentResolver.openInputStream(audioUri)?.use { it.readBytes() }
                ?: error("Unable to read audio file")

            require(audioBytes.size <= 18 * 1024 * 1024) {
                "Audio file exceeds 18 MB inline limit for AI Sync (Beta). Try a compressed MP3/M4A."
            }

            val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)

            val indexedLinesText = buildString {
                lines.forEachIndexed { lIdx, line ->
                    if (line.isInstrumental) {
                        appendLine("Line $lIdx: [INSTRUMENTAL]")
                    } else {
                        val wordsFormatted = line.words.mapIndexed { wIdx, w -> "[$wIdx]${w.text}" }.joinToString(" ")
                        appendLine("Line $lIdx: $wordsFormatted")
                    }
                }
            }

            val prompt = """
                Listen carefully to the attached audio track and align every lyric word below to its exact spoken/sung timing in milliseconds.
                Return ONLY valid JSON matching this schema:
                {"words":[{"lineIndex":0,"wordIndex":0,"beginMs":1200,"endMs":1550}]}

                Rules:
                - Include an entry for every word (lineIndex, wordIndex) in order.
                - For [INSTRUMENTAL] lines, include wordIndex: 0 with the instrumental start/end ms.
                - Timestamps must be monotonically non-decreasing in milliseconds.
                - Be as accurate as possible to the vocal onset and offset.

                Lyrics:
                $indexedLinesText
            """.trimIndent()

            val requestBody = buildJsonObject {
                put("contents", buildJsonArray {
                    add(buildJsonObject {
                        put("parts", buildJsonArray {
                            add(buildJsonObject {
                                put("inline_data", buildJsonObject {
                                    put("mime_type", mimeType)
                                    put("data", base64Audio)
                                })
                            })
                            add(buildJsonObject {
                                put("text", prompt)
                            })
                        })
                    })
                })
                put("generationConfig", buildJsonObject {
                    put("responseMimeType", "application/json")
                })
            }.toString()

            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/${model.id}:generateContent?key=$cleanKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 25_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            conn.outputStream.use { os ->
                os.write(requestBody.toByteArray(Charsets.UTF_8))
                os.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }

            if (code !in 200..299) {
                val errMsg = runCatching {
                    json.parseToJsonElement(responseText).jsonObject["error"]
                        ?.jsonObject?.get("message")?.jsonPrimitive?.content
                }.getOrNull() ?: "Gemini API error ($code)"
                error(
                    when (code) {
                        429 -> "${model.name} hit its free limit. Hold AI Sync to pick another model."
                        404 -> "${model.name} isn't available for your key. Hold AI Sync to pick another model."
                        503 -> "${model.name} is busy right now. Try again, or hold AI Sync to switch."
                        else -> errMsg
                    }
                )
            }

            val root = json.parseToJsonElement(responseText).jsonObject
            val candidateText = root["candidates"]?.jsonArray
                ?.firstOrNull()?.jsonObject
                ?.get("content")?.jsonObject
                ?.get("parts")?.jsonArray
                ?.map { it.jsonObject }
                ?.filter { it["thought"]?.jsonPrimitive?.content != "true" }
                ?.mapNotNull { it["text"]?.jsonPrimitive?.content }
                ?.joinToString("")
                ?.takeIf { it.isNotBlank() }
                ?: error("Empty response from Gemini")

            val cleanedJson = candidateText
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val parsed = json.decodeFromString<AiSyncResponse>(cleanedJson)
            if (parsed.words.isEmpty()) {
                error("AI returned no word timestamps")
            }

            val timingMap = parsed.words.associateBy { it.lineIndex to it.wordIndex }
            lines.mapIndexed { lIdx, line ->
                if (line.isInstrumental) {
                    val t = timingMap[lIdx to 0]
                    if (t != null) {
                        line.copy(
                            instrumentalBeginMs = t.beginMs.coerceAtLeast(0L),
                            instrumentalEndMs = t.endMs?.coerceAtLeast(t.beginMs + 200L)
                        )
                    } else {
                        line
                    }
                } else {
                    val updatedWords = line.words.mapIndexed { wIdx, word ->
                        val t = timingMap[lIdx to wIdx]
                        if (t != null) {
                            word.copy(
                                beginMs = t.beginMs.coerceAtLeast(0L),
                                endMs = t.endMs?.coerceAtLeast(t.beginMs + 50L)
                            )
                        } else {
                            word
                        }
                    }
                    line.copy(words = updatedWords)
                }
            }
        }
    }
}
