package com.example.ui.navigation

object Routes {
    const val HOME = "home"
    const val FOLDERS = "folders"
    const val FOLDER_DETAIL = "folder/{folderId}"
    const val DISCOVER = "discover"
    const val SHOWS = "shows"
    const val SHOW_DETAIL = "show/{podcastId}"
    const val DOWNLOADS = "downloads"
    const val SETTINGS = "settings"
    const val SETTINGS_SECTION = "settings/{section}"

    fun folderDetail(folderId: Long): String = "folder/$folderId"
    fun showDetail(podcastId: Long): String = "show/$podcastId"
    fun settingsSection(sectionKey: String): String = "settings/$sectionKey"
}
