package com.xmithu16.syncyy.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class LyricsProvider(val label: String, val note: String) {
    LRCLIB("LRCLIB", "lrclib.net"),
    UNISON("Unison", "Lyrics from Unison (unison.boidu.dev)"),
    LYRICSPLUS("LyricsPlus (YouLy+)", "Collects from several services")
}

data class OnlineLyric(
    val title: String,
    val artist: String,
    val syncLabel: String,
    /** Words only, no timestamps. */
    val text: String
)

/** Searches the public lyric APIs and hands back plain text. */
object OnlineLyrics {

    private const val AGENT = "Syncyy/1.2.0 (https://github.com/xmithudevs/Syncyy)"
    private val stamp = Regex("""\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?]|<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")
    private val tag = Regex("""^\[[a-zA-Z]{2,8}:.*]$""")

    suspend fun search(provider: LyricsProvider, song: String, artist: String): List<OnlineLyric> =
        withContext(Dispatchers.IO) {
            when (provider) {
                LyricsProvider.LRCLIB -> lrclib(song, artist)
                LyricsProvider.UNISON -> unison(song, artist)
                LyricsProvider.LYRICSPLUS -> lyricsPlus(song, artist)
            }
        }

    private fun enc(value: String) = URLEncoder.encode(value.trim(), "UTF-8")

    /** Null when the service has nothing for this song. */
    private fun get(url: String): JsonElement? {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("User-Agent", AGENT)
            when (val code = connection.responseCode) {
                200 -> Json.parseToJsonElement(connection.inputStream.bufferedReader().use { it.readText() })
                404 -> null
                else -> error("HTTP $code")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun JsonObject.text(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    private fun lrclib(song: String, artist: String): List<OnlineLyric> {
        var url = "https://lrclib.net/api/search?track_name=${enc(song)}"
        if (artist.isNotBlank()) url += "&artist_name=${enc(artist)}"
        return parseLrclib(get(url))
    }

    fun parseLrclib(json: JsonElement?): List<OnlineLyric> =
        (json as? JsonArray).orEmpty().filterIsInstance<JsonObject>().mapNotNull { item ->
            val synced = item.text("syncedLyrics")
            val body = item.text("plainLyrics") ?: synced ?: return@mapNotNull null
            OnlineLyric(
                title = item.text("trackName").orEmpty(),
                artist = item.text("artistName").orEmpty(),
                syncLabel = when {
                    item.text("hasWordSync") == "true" -> "Word synced"
                    synced != null -> "Line synced"
                    else -> "Plain"
                },
                text = plain(body)
            )
        }.distinctBy { it.text }.take(3)

    private fun unison(song: String, artist: String): List<OnlineLyric> {
        var url = "https://unison.boidu.dev/lyrics/search?song=${enc(song)}"
        // The structured search wants an artist, otherwise search everything
        url = if (artist.isBlank()) "https://unison.boidu.dev/lyrics/search?q=${enc(song)}" else "$url&artist=${enc(artist)}"
        val data = (get(url) as? JsonObject)?.get("data")
        val items = (data as? JsonArray) ?: ((data as? JsonObject)?.get("results") as? JsonArray) ?: return emptyList()
        return items.filterIsInstance<JsonObject>().take(3).mapNotNull { item ->
            // Search results may leave the lyrics out, then fetch the entry
            val full = if (item.text("lyrics") != null) item else {
                val id = item.text("id") ?: return@mapNotNull null
                (get("https://unison.boidu.dev/lyrics/$id") as? JsonObject)?.get("data") as? JsonObject
            } ?: return@mapNotNull null
            parseUnisonEntry(full)
        }
    }

    fun parseUnisonEntry(item: JsonObject): OnlineLyric? {
        val body = item.text("lyrics") ?: return null
        val format = item.text("format").orEmpty()
        val sync = item.text("syncType").orEmpty()
        val words = if (format == "ttml" || body.trimStart().startsWith("<")) {
            SyncedImporter.parse(body).joinToString("\n") { line ->
                val text = line.words.joinToString(" ") { it.text }
                if (line.role == com.xmithu16.syncyy.data.model.LineRole.BACKING) "($text)" else text
            }
        } else {
            plain(body)
        }
        if (words.isBlank()) return null
        val kind = when (sync) {
            "richsync" -> "Word synced"
            "linesync" -> "Line synced"
            else -> "Plain"
        }
        return OnlineLyric(
            title = item.text("song").orEmpty(),
            artist = item.text("artist").orEmpty(),
            syncLabel = if (format == "ttml") "TTML, $kind" else kind,
            text = words
        )
    }

    private fun lyricsPlus(song: String, artist: String): List<OnlineLyric> {
        require(artist.isNotBlank()) { "Type the artist too" }
        val path = "/v2/lyrics/get?title=${enc(song)}&artist=${enc(artist)}"
        // Community mirrors, try the next one when a server is down
        var failure: Throwable? = null
        for (host in listOf("https://lyricsplus.binimum.org", "https://lyricsplus.prjktla.workers.dev")) {
            val result = runCatching { get(host + path) }
            result.onSuccess { return listOfNotNull(parseLyricsPlus(it, song, artist)) }
            failure = result.exceptionOrNull()
        }
        throw failure ?: IllegalStateException("No server")
    }

    fun parseLyricsPlus(json: JsonElement?, song: String, artist: String): OnlineLyric? {
        val root = json as? JsonObject ?: return null
        val lines = (root["lyrics"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>().mapNotNull { line ->
            line.text("text") ?: (line["syllabus"] as? JsonArray)?.filterIsInstance<JsonObject>()
                ?.joinToString("") { (it["text"] as? JsonPrimitive)?.contentOrNull.orEmpty() }
                ?.takeIf { it.isNotBlank() }
        }
        if (lines.isEmpty()) return null
        val kind = when (root.text("type")?.lowercase()) {
            "word", "syllable" -> "Word synced"
            "line" -> "Line synced"
            else -> "Plain"
        }
        return OnlineLyric(song, artist, kind, lines.joinToString("\n") { it.trim() })
    }

    /** Drops timestamps and tags but keeps the blank lines between verses. */
    fun plain(body: String): String = body.lines()
        .filterNot { tag.matches(it.trim()) }
        .joinToString("\n") { it.replace(stamp, "").replace(Regex("""\s+"""), " ").trim() }
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}
