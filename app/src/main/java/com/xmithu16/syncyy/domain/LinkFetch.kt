package com.xmithu16.syncyy.domain

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder

enum class LinkPlatform(val label: String) {
    YOUTUBE("YouTube"),
    YT_MUSIC("YT Music"),
    SOUNDCLOUD("SoundCloud")
}

data class TrackHit(
    val url: String,
    val title: String,
    val artist: String,
    val duration: String,
    val thumbnail: String
)

/** A message that is safe to show to people as it is. */
class FetchError(message: String) : Exception(message)

data class CobaltFile(val url: String, val filename: String)

/** Hidden for now; flip to bring the button and its settings back. */
const val LINK_FETCH_ENABLED = false

/** Downloads a song's audio through the user's own cobalt server. */
object LinkFetch {

    fun isLink(input: String): Boolean {
        val text = input.trim()
        return !text.contains(' ') && (text.startsWith("http://") || text.startsWith("https://") ||
            Regex("""^(www\.|m\.|music\.)?(youtube\.com|youtu\.be|soundcloud\.com|open\.spotify\.com)/""").containsMatchIn(text))
    }

    fun fullLink(input: String): String = input.trim().let { if (it.startsWith("http")) it else "https://$it" }

    fun platformOf(input: String): LinkPlatform? {
        if (!isLink(input)) return null
        val host = runCatching { URI(fullLink(input)).host }.getOrNull()?.lowercase() ?: return null
        return when {
            host == "music.youtube.com" -> LinkPlatform.YT_MUSIC
            host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com") -> LinkPlatform.YOUTUBE
            host == "soundcloud.com" || host.endsWith(".soundcloud.com") -> LinkPlatform.SOUNDCLOUD
            else -> null
        }
    }

    private fun enc(value: String) = URLEncoder.encode(value.trim(), "UTF-8")

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 60_000
        setRequestProperty("User-Agent", "Syncyy (https://github.com/xmithudevs/Syncyy)")
    }

    private fun HttpURLConnection.body(): String =
        (if (responseCode < 400) inputStream else errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()

    private fun parse(text: String): JsonElement? = runCatching { Json.parseToJsonElement(text) }.getOrNull()

    private fun JsonElement?.obj(key: String): JsonElement? = (this as? JsonObject)?.get(key)

    private fun JsonElement?.text(key: String): String? =
        (obj(key) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    /** Title and artist of a link, or null if the site won't say. */
    suspend fun describe(link: String): TrackHit? = withContext(Dispatchers.IO) {
        val endpoint = if (platformOf(link) == LinkPlatform.SOUNDCLOUD) {
            "https://soundcloud.com/oembed"
        } else {
            "https://www.youtube.com/oembed"
        }
        runCatching {
            val connection = open("$endpoint?format=json&url=${enc(link)}")
            val json = try {
                parse(connection.body())
            } finally {
                connection.disconnect()
            }
            json.text("title")?.let {
                TrackHit(link, it, json.text("author_name").orEmpty().removeSuffix(" - Topic"), "", "")
            }
        }.getOrNull()
    }

    /** Name search with the official YouTube Data API and the user's own key. */
    suspend fun search(query: String, musicOnly: Boolean, apiKey: String): List<TrackHit> = withContext(Dispatchers.IO) {
        fun call(url: String): JsonElement? {
            val connection = open(url)
            try {
                val code = connection.responseCode
                if (code == 400 || code == 403) {
                    throw FetchError("YouTube didn't accept your API key, or today's free searches are used up.")
                }
                if (code != 200) throw FetchError("YouTube search isn't answering. Try again in a bit.")
                return parse(connection.body())
            } finally {
                connection.disconnect()
            }
        }
        val key = enc(apiKey)
        val category = if (musicOnly) "&videoCategoryId=10" else ""
        val found = call(
            "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=6$category" +
                "&q=${enc(query)}&key=$key"
        )
        val items = (found.obj("items") as? JsonArray).orEmpty().mapNotNull { item ->
            val id = item.obj("id").text("videoId") ?: return@mapNotNull null
            id to item.obj("snippet")
        }
        if (items.isEmpty()) return@withContext emptyList()
        val details = call(
            "https://www.googleapis.com/youtube/v3/videos?part=contentDetails&id=${items.joinToString(",") { it.first }}&key=$key"
        )
        val lengths = (details.obj("items") as? JsonArray).orEmpty().associate {
            it.text("id") to it.obj("contentDetails").text("duration")
        }
        val site = if (musicOnly) "https://music.youtube.com" else "https://www.youtube.com"
        items.map { (id, snippet) ->
            TrackHit(
                url = "$site/watch?v=$id",
                title = unescape(snippet.text("title").orEmpty()),
                artist = unescape(snippet.text("channelTitle").orEmpty()).removeSuffix(" - Topic"),
                duration = clock(lengths[id]),
                thumbnail = snippet.obj("thumbnails").obj("default").text("url").orEmpty()
            )
        }
    }

    suspend fun thumbnail(url: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { open(url).inputStream.use { BitmapFactory.decodeStream(it) } }.getOrNull()
    }

    /** Turns YouTube's "PT1H2M3S" into "1:02:03". */
    fun clock(iso: String?): String {
        val match = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""").matchEntire(iso.orEmpty()) ?: return ""
        val (h, m, s) = match.destructured
        val seconds = s.ifEmpty { "0" }.padStart(2, '0')
        return if (h.isEmpty()) "${m.ifEmpty { "0" }}:$seconds" else "$h:${m.ifEmpty { "0" }.padStart(2, '0')}:$seconds"
    }

    fun unescape(text: String): String = text.replace("&#39;", "'").replace("&quot;", "\"")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")

    fun serverUrl(input: String): String {
        var url = input.trim().trimEnd('/')
        if (url.isNotEmpty() && !url.contains("://")) url = "https://$url"
        return url
    }

    /** Asks cobalt where the audio file can be downloaded. */
    suspend fun resolve(server: String, key: String, link: String): CobaltFile = withContext(Dispatchers.IO) {
        val base = serverUrl(server)
        if (!base.startsWith("https://")) throw FetchError("Your server address needs to start with https://")
        val request = buildJsonObject {
            put("url", link)
            put("downloadMode", "audio")
            put("audioFormat", "mp3")
            put("filenameStyle", "basic")
        }.toString()
        val connection = open("$base/")
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            // Don't let the key follow a redirect to another site
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Content-Type", "application/json")
            if (key.isNotBlank()) connection.setRequestProperty("Authorization", "Api-Key ${key.trim()}")
            connection.outputStream.use { it.write(request.toByteArray()) }
            parseCobalt(connection.body())
        } finally {
            connection.disconnect()
        }
    }

    fun parseCobalt(body: String): CobaltFile {
        val json = parse(body)
        return when (json.text("status")) {
            "tunnel", "redirect" -> CobaltFile(
                json.text("url") ?: throw FetchError("Your server sent no file. Try again."),
                json.text("filename") ?: "song.mp3"
            )
            "picker" -> CobaltFile(
                json.text("audio") ?: throw FetchError("That link has no song in it."),
                json.text("audioFilename") ?: "song.mp3"
            )
            "error" -> throw FetchError(friendly(json.obj("error").text("code").orEmpty()))
            else -> throw FetchError("That address doesn't look like a cobalt server.")
        }
    }

    fun friendly(code: String): String = when {
        "auth" in code -> "Your server didn't let us in. Check the server key in Settings."
        "rate" in code || "capacity" in code -> "Too many downloads right now. Wait a minute and try again."
        "too_long" in code -> "That one is too long for your server."
        "link" in code || "service" in code -> "Your server can't use that link. Check it and try again."
        "youtube" in code -> "YouTube blocked your server this time. Try again later."
        "content" in code -> "This song can't be downloaded. It may be private, age limited or blocked."
        else -> "Your server couldn't get this song. Try again or use another link."
    }

    /** Saves the file, reporting 0..1, or null while the size is unknown. */
    suspend fun download(url: String, target: File, onProgress: (Float?) -> Unit) = withContext(Dispatchers.IO) {
        val connection = open(url)
        var done = false
        try {
            if (connection.responseCode != 200) throw FetchError("The download didn't start. Try again.")
            val total = connection.contentLengthLong.takeIf { it > 0 }
                ?: connection.getHeaderField("Estimated-Content-Length")?.toLongOrNull()?.takeIf { it > 0 }
            var read = 0L
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        read += count
                        onProgress(total?.let { (read.toFloat() / it).coerceAtMost(0.99f) })
                    }
                }
            }
            if (read == 0L) throw FetchError("The file came back empty. Your server may be blocked by the site.")
            done = true
        } finally {
            if (!done) target.delete()
            connection.disconnect()
        }
    }

    /** A file name that is safe on the phone and still readable. */
    fun fileName(title: String, cobaltName: String): String {
        val extension = cobaltName.substringAfterLast('.', "mp3").take(4)
        val base = title.ifBlank { cobaltName.substringBeforeLast('.') }
            .replace(Regex("""[\\/:*?"<>|#%\p{Cntrl}]"""), " ").replace(Regex("""\s+"""), " ").trim().take(60)
        return "${base.ifBlank { "song" }}.$extension"
    }
}
