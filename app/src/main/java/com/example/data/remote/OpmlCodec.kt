package com.example.data.remote

import android.util.Xml
import com.example.data.local.FolderEntity
import com.example.data.local.FolderPodcastCrossRef
import com.example.data.local.PodcastEntity
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class OpmlFeedEntry(
    val title: String,
    val feedUrl: String,
    val folderNames: Set<String>,
)

data class OpmlDocument(
    val folderNames: List<String>,
    val feeds: List<OpmlFeedEntry>,
)

data class OpmlImportSummary(
    val importedCount: Int,
    val alreadySubscribedCount: Int,
    val foldersCreatedCount: Int,
    val failedCount: Int,
) {
    fun toUserMessage(): String {
        val parts = mutableListOf<String>()
        if (importedCount > 0) {
            parts.add(if (importedCount == 1) "1 added" else "$importedCount added")
        }
        if (alreadySubscribedCount > 0) {
            parts.add("$alreadySubscribedCount already subscribed")
        }
        if (foldersCreatedCount > 0) {
            parts.add(if (foldersCreatedCount == 1) "1 folder created" else "$foldersCreatedCount folders created")
        }
        if (failedCount > 0) {
            parts.add("$failedCount failed")
        }
        return if (parts.isEmpty()) "No valid podcast feeds found in OPML file."
        else "OPML import: ${parts.joinToString(", ")}"
    }
}

object OpmlCodec {

    fun parse(xmlContent: String): OpmlDocument {
        val cleaned = xmlContent.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        if (cleaned.isBlank()) {
            throw IllegalArgumentException("The selected OPML file is empty.")
        }

        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(cleaned))

        val folderOrder = linkedSetOf<String>()
        val feedsByUrl = linkedMapOf<String, Pair<String, MutableSet<String>>>()
        val folderStack = ArrayDeque<String?>()
        var inBody = false
        var sawOpmlOrOutline = false

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.orEmpty().lowercase(Locale.ROOT)
                    when (tag) {
                        "opml" -> sawOpmlOrOutline = true
                        "body" -> inBody = true
                        "outline" -> {
                            sawOpmlOrOutline = true
                            val xmlUrl = getAttributeIgnoreCase(parser, "xmlUrl")
                                .ifBlank { getAttributeIgnoreCase(parser, "url") }
                                .trim()
                            val label = getAttributeIgnoreCase(parser, "text")
                                .ifBlank { getAttributeIgnoreCase(parser, "title") }
                                .trim()
                            val isFeed = xmlUrl.startsWith("http://") || xmlUrl.startsWith("https://")

                            if (isFeed) {
                                val currentFolder = folderStack.lastOrNull { !it.isNullOrBlank() }
                                val entry = feedsByUrl.getOrPut(xmlUrl) {
                                    label.ifBlank { xmlUrl } to linkedSetOf()
                                }
                                if (!currentFolder.isNullOrBlank()) {
                                    entry.second.add(currentFolder)
                                    folderOrder.add(currentFolder)
                                }
                                // Push null so matching END_TAG pops cleanly
                                folderStack.addLast(null)
                            } else if (inBody || folderStack.isNotEmpty() || sawOpmlOrOutline) {
                                val folderName = label.ifBlank { null }
                                if (folderName != null) {
                                    folderOrder.add(folderName)
                                }
                                folderStack.addLast(folderName)
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.orEmpty().lowercase(Locale.ROOT)
                    when (tag) {
                        "body" -> inBody = false
                        "outline" -> if (folderStack.isNotEmpty()) folderStack.removeLast()
                    }
                }
            }
            eventType = parser.next()
        }

        if (!sawOpmlOrOutline) {
            throw IllegalArgumentException("This file does not appear to be valid OPML XML.")
        }

        val genericWrappers = setOf(
            "feeds",
            "feed",
            "subscriptions",
            "podcasts",
            "podcast",
            "all",
            "all podcasts",
            "opml",
            "root",
        )
        val shouldUnwrapSingleRoot = folderOrder.size == 1 &&
            folderOrder.first().trim().lowercase(Locale.ROOT) in genericWrappers

        val finalFolders = if (shouldUnwrapSingleRoot) emptyList() else folderOrder.toList()
        val feeds = feedsByUrl.map { (url, pair) ->
            OpmlFeedEntry(
                title = pair.first,
                feedUrl = url,
                folderNames = if (shouldUnwrapSingleRoot) emptySet() else pair.second.toSet(),
            )
        }
        return OpmlDocument(
            folderNames = finalFolders,
            feeds = feeds,
        )
    }

    fun serialize(
        folders: List<FolderEntity>,
        podcasts: List<PodcastEntity>,
        refs: List<FolderPodcastCrossRef>,
    ): String {
        val now = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        val podcastsById = podcasts.associateBy { it.id }
        val refsByFolder = refs.groupBy({ it.folderId }, { it.podcastId })
        val assignedPodcastIds = refs.map { it.podcastId }.toSet()

        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<opml version="2.0">""")
        sb.appendLine("""  <head>""")
        sb.appendLine("""    <title>Audium Podcast Subscriptions</title>""")
        sb.appendLine("""    <dateCreated>${escapeXml(now)}</dateCreated>""")
        sb.appendLine("""  </head>""")
        sb.appendLine("""  <body>""")

        // Nested folders matching user's Android Auto / Home screen order
        for (folder in folders.sortedBy { it.sortOrder }) {
            val escapedName = escapeXml(folder.name)
            val folderPodcasts = refsByFolder[folder.id].orEmpty()
                .mapNotNull { podcastsById[it] }
                .sortedBy { it.title.lowercase(Locale.ROOT) }

            if (folderPodcasts.isEmpty()) {
                sb.appendLine("""    <outline text="$escapedName" title="$escapedName" />""")
            } else {
                sb.appendLine("""    <outline text="$escapedName" title="$escapedName">""")
                for (podcast in folderPodcasts) {
                    val title = escapeXml(podcast.title)
                    val feedUrl = escapeXml(podcast.feedUrl)
                    sb.appendLine("""      <outline type="rss" text="$title" title="$title" xmlUrl="$feedUrl" />""")
                }
                sb.appendLine("""    </outline>""")
            }
        }

        // Unfiled podcasts at root of <body>
        val unfiled = podcasts
            .filter { it.id !in assignedPodcastIds }
            .sortedBy { it.title.lowercase(Locale.ROOT) }
        for (podcast in unfiled) {
            val title = escapeXml(podcast.title)
            val feedUrl = escapeXml(podcast.feedUrl)
            sb.appendLine("""    <outline type="rss" text="$title" title="$title" xmlUrl="$feedUrl" />""")
        }

        sb.appendLine("""  </body>""")
        sb.appendLine("""</opml>""")
        return sb.toString()
    }

    fun inferFolderIconKey(folderName: String): String {
        val lower = folderName.lowercase(Locale.ROOT)
        return when {
            "news" in lower || "daily" in lower || "brief" in lower -> "news"
            "hist" in lower -> "history"
            "sport" in lower || "nba" in lower || "nfl" in lower || "soccer" in lower -> "sports"
            "tech" in lower || "code" in lower || "dev" in lower || "ai" in lower -> "tech"
            "sci" in lower -> "science"
            "comed" in lower || "humor" in lower || "fun" in lower -> "comedy"
            "music" in lower -> "music"
            "biz" in lower || "business" in lower || "econ" in lower || "finan" in lower -> "business"
            "drive" in lower || "car" in lower || "travel" in lower || "commut" in lower -> "travel"
            "book" in lower || "read" in lower || "lit" in lower -> "books"
            "health" in lower || "well" in lower || "fit" in lower -> "health"
            else -> "folder"
        }
    }

    fun inferFolderColorKey(folderName: String): String {
        val lower = folderName.lowercase(Locale.ROOT)
        return when {
            "news" in lower || "daily" in lower || "brief" in lower -> "red"
            "hist" in lower -> "orange"
            "sport" in lower || "nba" in lower || "nfl" in lower || "soccer" in lower -> "green"
            "tech" in lower || "code" in lower || "dev" in lower || "ai" in lower -> "blue"
            "sci" in lower -> "teal"
            "comed" in lower || "humor" in lower || "fun" in lower -> "yellow"
            "music" in lower -> "purple"
            "biz" in lower || "business" in lower || "econ" in lower || "finan" in lower -> "indigo"
            "drive" in lower || "car" in lower || "travel" in lower || "commut" in lower -> "teal"
            "book" in lower || "read" in lower || "lit" in lower -> "orange"
            "health" in lower || "well" in lower || "fit" in lower -> "pink"
            else -> "default"
        }
    }

    private fun getAttributeIgnoreCase(parser: XmlPullParser, name: String): String {
        for (i in 0 until parser.attributeCount) {
            if (parser.getAttributeName(i).equals(name, ignoreCase = true)) {
                return parser.getAttributeValue(i).orEmpty()
            }
        }
        return ""
    }

    private fun escapeXml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
