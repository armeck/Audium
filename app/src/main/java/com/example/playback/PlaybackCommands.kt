package com.example.playback

object MediaIds {
    const val ROOT = "audium_root"
    const val DOWNLOADS = "audium_downloads"
    const val SHOWS = "audium_shows"
    private const val FOLDER_PREFIX = "folder:"
    private const val SHOW_PREFIX = "show:"
    private const val EPISODE_PREFIX = "episode:"

    fun folder(folderId: Long): String = "$FOLDER_PREFIX$folderId"

    fun show(podcastId: Long, folderId: Long? = null): String {
        return if (folderId != null && folderId > 0L) {
            "$SHOW_PREFIX$podcastId:f:$folderId"
        } else {
            "$SHOW_PREFIX$podcastId"
        }
    }

    /**
     * Encodes episodeId and optional source folder context so Android Auto & phone
     * know which group to remove the episode from when marked listened.
     */
    fun episode(episodeId: Long, folderId: Long? = null): String {
        return if (folderId != null && folderId > 0L) {
            "$EPISODE_PREFIX$episodeId:f:$folderId"
        } else {
            "$EPISODE_PREFIX$episodeId"
        }
    }

    fun parseFolderId(mediaId: String): Long? =
        mediaId.removePrefix(FOLDER_PREFIX).takeIf { mediaId.startsWith(FOLDER_PREFIX) }?.toLongOrNull()

    fun parseShowId(mediaId: String): Long? {
        if (!mediaId.startsWith(SHOW_PREFIX)) return null
        val rest = mediaId.removePrefix(SHOW_PREFIX)
        return rest.substringBefore(":f:").toLongOrNull()
    }

    fun parseShowFolderId(mediaId: String): Long? {
        if (!mediaId.startsWith(SHOW_PREFIX) || !mediaId.contains(":f:")) return null
        return mediaId.substringAfter(":f:").toLongOrNull()
    }

    fun parseEpisodeId(mediaId: String): Long? {
        if (!mediaId.startsWith(EPISODE_PREFIX)) return null
        val rest = mediaId.removePrefix(EPISODE_PREFIX)
        return rest.substringBefore(":f:").toLongOrNull()
    }

    fun parseEpisodeFolderId(mediaId: String): Long? {
        if (!mediaId.contains(":f:")) return null
        return mediaId.substringAfter(":f:").toLongOrNull()
    }
}

object PlaybackCommands {
    const val ACTION_MARK_LISTENED_REMOVE = "com.example.audium.ACTION_MARK_LISTENED_REMOVE"
    const val ACTION_SKIP_BACK = "com.example.audium.ACTION_SKIP_BACK"
    const val ACTION_SKIP_FORWARD = "com.example.audium.ACTION_SKIP_FORWARD"
    const val EXTRA_EPISODE_ID = "extra_episode_id"
    const val EXTRA_FOLDER_ID = "extra_folder_id"
}
