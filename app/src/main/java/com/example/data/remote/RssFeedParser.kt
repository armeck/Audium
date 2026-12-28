package com.example.data.remote

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class ParsedPodcastFeed(
    val title: String,
    val author: String,
    val description: String,
    val feedUrl: String,
    val artworkUrl: String,
    val episodes: List<ParsedEpisode>,
)

data class ParsedEpisode(
    val guid: String,
    val title: String,
    val description: String,
    val audioUrl: String,
    val artworkUrl: String,
    val publishedAtMs: Long,
    val durationMs: Long,
    val fileSizeBytes: Long,
)

class RssFeedParser(private val httpClient: OkHttpClient) {

    suspend fun fetchAndParse(feedUrl: String): ParsedPodcastFeed = withContext(Dispatchers.IO) {
        val normalizedUrl = feedUrl.trim()
        require(normalizedUrl.startsWith("http://") || normalizedUrl.startsWith("https://")) {
            "Feed URL must start with http:// or https://"
        }

        val request = Request.Builder()
            .url(normalizedUrl)
            .header("User-Agent", "AudiumPodcastPlayer/1.0")
            .header("Accept", "application/rss+xml, application/xml, text/xml;q=0.9, */*;q=0.8")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Feed returned HTTP ${response.code}")
            }
            val xmlContent = response.body?.string()
                ?: throw IllegalStateException("Feed response was empty")
            parseXml(normalizedUrl, xmlContent)
        }
    }

    internal fun parseXml(feedUrl: String, xmlContent: String): ParsedPodcastFeed {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xmlContent.trimStart('\uFEFF', ' ', '\n', '\r', '\t')))

        var channelTitle = ""
        var channelAuthor = ""
        var channelDescription = ""
        var channelArtwork = ""
        val episodes = mutableListOf<ParsedEpisode>()

        var inChannel = false
        var inItem = false
        var inImage = false

        var itemTitle = ""
        var itemDescription = ""
        var itemGuid = ""
        var itemAudioUrl = ""
        var itemArtwork = ""
        var itemPubDate = ""
        var itemDuration = ""
        var itemLength = 0L

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.orEmpty().lowercase(Locale.ROOT)
                    when {
                        tag == "channel" -> inChannel = true
                        tag == "item" && inChannel -> {
                            inItem = true
                            itemTitle = ""
                            itemDescription = ""
                            itemGuid = ""
                            itemAudioUrl = ""
                            itemArtwork = ""
                            itemPubDate = ""
                            itemDuration = ""
                            itemLength = 0L
                        }
                        tag == "image" && inChannel && !inItem -> inImage = true
                        inItem -> {
                            when (tag) {
                                "title" -> itemTitle = readText(parser)
                                "description", "itunes:summary", "content:encoded" -> {
                                    val text = cleanHtml(readText(parser))
                                    if (itemDescription.isBlank() || tag == "itunes:summary") {
                                        if (text.isNotBlank()) itemDescription = text
                                    }
                                }
                                "guid" -> itemGuid = readText(parser)
                                "pubdate", "published" -> itemPubDate = readText(parser)
                                "itunes:duration" -> itemDuration = readText(parser)
                                "enclosure" -> {
                                    val url = parser.getAttributeValue(null, "url").orEmpty().trim()
                                    val type = parser.getAttributeValue(null, "type").orEmpty().lowercase(Locale.ROOT)
                                    val len = parser.getAttributeValue(null, "length")?.toLongOrNull() ?: 0L
                                    if (url.isNotBlank() && (itemAudioUrl.isBlank() || type.startsWith("audio"))) {
                                        itemAudioUrl = url
                                        itemLength = len
                                    }
                                }
                                "itunes:image" -> {
                                    val href = parser.getAttributeValue(null, "href").orEmpty().trim()
                                    if (href.isNotBlank()) itemArtwork = href
                                }
                                "media:content" -> {
                                    val url = parser.getAttributeValue(null, "url").orEmpty().trim()
                                    val type = parser.getAttributeValue(null, "type").orEmpty().lowercase(Locale.ROOT)
                                    if (itemAudioUrl.isBlank() && url.isNotBlank() && type.startsWith("audio")) {
                                        itemAudioUrl = url
                                        itemLength = parser.getAttributeValue(null, "fileSize")?.toLongOrNull() ?: 0L
                                    }
                                }
                            }
                        }
                        inChannel && inImage -> {
                            if (tag == "url" && channelArtwork.isBlank()) {
                                channelArtwork = readText(parser).trim()
                            }
                        }
                        inChannel -> {
                            when (tag) {
                                "title" -> if (channelTitle.isBlank()) channelTitle = readText(parser).trim()
                                "itunes:author", "author", "managingeditor" -> {
                                    val text = readText(parser).trim()
                                    if (channelAuthor.isBlank() || tag == "itunes:author") {
                                        if (text.isNotBlank()) channelAuthor = text
                                    }
                                }
                                "description", "itunes:summary" -> {
                                    val text = cleanHtml(readText(parser))
                                    if (channelDescription.isBlank() || tag == "itunes:summary") {
                                        if (text.isNotBlank()) channelDescription = text
                                    }
                                }
                                "itunes:image" -> {
                                    val href = parser.getAttributeValue(null, "href").orEmpty().trim()
                                    if (href.isNotBlank()) channelArtwork = href
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.orEmpty().lowercase(Locale.ROOT)
                    when {
                        tag == "item" && inItem -> {
                            if (itemAudioUrl.isNotBlank() && itemTitle.isNotBlank()) {
                                val resolvedGuid = itemGuid.ifBlank { itemAudioUrl }
                                episodes.add(
                                    ParsedEpisode(
                                        guid = resolvedGuid,
                                        title = cleanHtml(itemTitle).ifBlank { "Untitled Episode" }.take(240),
                                        description = itemDescription.take(2000),
                                        audioUrl = itemAudioUrl,
                                        artworkUrl = itemArtwork.ifBlank { channelArtwork },
                                        publishedAtMs = parseDateMs(itemPubDate),
                                        durationMs = parseDurationMs(itemDuration),
                                        fileSizeBytes = itemLength,
                                    ),
                                )
                            }
                            inItem = false
                        }
                        tag == "image" && inImage -> inImage = false
                        tag == "channel" && inChannel -> inChannel = false
                    }
                }
            }
            eventType = parser.next()
        }

        if (channelTitle.isBlank()) {
            throw IllegalStateException("This URL does not look like a valid podcast RSS feed.")
        }

        return ParsedPodcastFeed(
            title = cleanHtml(channelTitle).take(200),
            author = cleanHtml(channelAuthor).ifBlank { "Independent" }.take(160),
            description = channelDescription.take(2000),
            feedUrl = feedUrl,
            artworkUrl = channelArtwork,
            episodes = episodes
                .sortedByDescending { it.publishedAtMs }
                .take(100),
        )
    }

    private fun readText(parser: XmlPullParser): String {
        val sb = StringBuilder()
        var event = parser.next()
        while (event == XmlPullParser.TEXT || event == XmlPullParser.CDSECT) {
            sb.append(parser.text.orEmpty())
            event = parser.next()
        }
        return sb.toString().trim()
    }

    private fun cleanHtml(input: String): String {
        return input
            .replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseDurationMs(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0L
        if (!trimmed.contains(":")) {
            return (trimmed.toLongOrNull() ?: 0L) * 1000L
        }
        val parts = trimmed.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            3 -> ((parts[0] * 3600L) + (parts[1] * 60L) + parts[2]) * 1000L
            2 -> ((parts[0] * 60L) + parts[1]) * 1000L
            1 -> parts[0] * 1000L
            else -> 0L
        }
    }

    private fun parseDateMs(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0L
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, d MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "EEE, d MMM yyyy HH:mm:ss zzz",
            "dd MMM yyyy HH:mm:ss Z",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss",
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = true
                }
                val parsed = sdf.parse(trimmed)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next format
            }
        }
        return 0L
    }
}
