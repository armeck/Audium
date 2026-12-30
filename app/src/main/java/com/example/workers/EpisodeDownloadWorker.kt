package com.example.workers

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.AudiumApplication
import com.example.MainActivity
import com.example.R
import com.example.data.local.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class EpisodeDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val episodeId = inputData.getLong(KEY_EPISODE_ID, -1L)
        if (episodeId <= 0L) return@withContext Result.failure()

        val app = applicationContext as AudiumApplication
        val dao = app.database.audiumDao()
        val repository = app.repository
        val episode = dao.getEpisodeOnce(episodeId) ?: return@withContext Result.failure()
        val podcastTitle = dao.getPodcastOnce(episode.podcastId)?.title.orEmpty()

        val targetDir = repository.getEpisodesDirectory()
        val tempFile = File(targetDir, "ep_${episodeId}.tmp")
        val finalFile = File(targetDir, "ep_${episodeId}.audio")

        return@withContext try {
            dao.updateDownloadProgress(
                episodeId = episodeId,
                status = DownloadStatus.DOWNLOADING.name,
                progress = 1,
            )
            postProgressNotification(
                episodeId = episodeId,
                title = episode.title,
                podcastTitle = podcastTitle,
                progress = 0,
                indeterminate = true,
            )

            val request = Request.Builder()
                .url(episode.audioUrl)
                .header("User-Agent", "AudiumPodcastPlayer/1.0")
                .build()

            app.httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    dao.updateDownloadProgress(episodeId, DownloadStatus.FAILED.name, 0)
                    postFailedNotification(episodeId, episode.title, podcastTitle)
                    return@withContext Result.failure()
                }
                val body = response.body ?: run {
                    dao.updateDownloadProgress(episodeId, DownloadStatus.FAILED.name, 0)
                    postFailedNotification(episodeId, episode.title, podcastTitle)
                    return@withContext Result.failure()
                }
                val totalBytes = body.contentLength().takeIf { it > 0 } ?: episode.fileSizeBytes
                var downloadedBytes = 0L
                var lastReportedProgress = -1
                var lastNotifyMs = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (isStopped) {
                                if (tempFile.exists()) tempFile.delete()
                                dao.updateDownloadProgress(
                                    episodeId,
                                    DownloadStatus.NOT_DOWNLOADED.name,
                                    0,
                                )
                                cancelNotification(applicationContext, episodeId)
                                return@withContext Result.failure()
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0) {
                                val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(1, 99)
                                if (pct - lastReportedProgress >= 4) {
                                    lastReportedProgress = pct
                                    dao.updateDownloadProgress(
                                        episodeId,
                                        DownloadStatus.DOWNLOADING.name,
                                        pct,
                                    )
                                    postProgressNotification(
                                        episodeId = episodeId,
                                        title = episode.title,
                                        podcastTitle = podcastTitle,
                                        progress = pct,
                                        indeterminate = false,
                                    )
                                }
                            } else {
                                val now = System.currentTimeMillis()
                                if (now - lastNotifyMs >= 1_000L) {
                                    lastNotifyMs = now
                                    postProgressNotification(
                                        episodeId = episodeId,
                                        title = episode.title,
                                        podcastTitle = podcastTitle,
                                        progress = 0,
                                        indeterminate = true,
                                    )
                                }
                            }
                        }
                        output.flush()
                    }
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }

                dao.updateDownloadState(
                    episodeId = episodeId,
                    status = DownloadStatus.DOWNLOADED.name,
                    progress = 100,
                    localFilePath = finalFile.absolutePath,
                    fileSizeBytes = finalFile.length(),
                )
                repository.notifyDownloadsChanged(episodeId)
                postCompletedNotification(episodeId, episode.title, podcastTitle)
                Result.success()
            }
        } catch (cancel: CancellationException) {
            if (tempFile.exists()) tempFile.delete()
            dao.updateDownloadProgress(episodeId, DownloadStatus.NOT_DOWNLOADED.name, 0)
            cancelNotification(applicationContext, episodeId)
            throw cancel
        } catch (_: Exception) {
            if (tempFile.exists()) tempFile.delete()
            dao.updateDownloadProgress(episodeId, DownloadStatus.FAILED.name, 0)
            cancelNotification(applicationContext, episodeId)
            Result.retry()
        }
    }

    private fun canPostNotifications(): Boolean {
        val manager = NotificationManagerCompat.from(applicationContext)
        if (!manager.areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun contentIntent(episodeId: Long): PendingIntent {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            applicationContext,
            notificationId(episodeId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun postProgressNotification(
        episodeId: Long,
        title: String,
        podcastTitle: String,
        progress: Int,
        indeterminate: Boolean,
    ) {
        if (!canPostNotifications()) return
        val statusText = when {
            indeterminate && podcastTitle.isNotBlank() -> "$podcastTitle · Downloading…"
            indeterminate -> "Downloading…"
            podcastTitle.isNotBlank() -> "$podcastTitle · $progress%"
            else -> "Downloading · $progress%"
        }
        val cancelIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        val notification = NotificationCompat.Builder(applicationContext, AudiumApplication.CHANNEL_DOWNLOADS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(statusText)
            .setContentIntent(contentIntent(episodeId))
            .setProgress(100, progress, indeterminate)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                applicationContext.getString(R.string.action_cancel_download),
                cancelIntent,
            )
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext)
                .notify(notificationId(episodeId), notification)
        }
    }

    private fun postCompletedNotification(
        episodeId: Long,
        title: String,
        podcastTitle: String,
    ) {
        if (!canPostNotifications()) return
        val text = if (podcastTitle.isNotBlank()) {
            "$podcastTitle · Saved for offline listening"
        } else {
            "Saved for offline listening"
        }
        val notification = NotificationCompat.Builder(applicationContext, AudiumApplication.CHANNEL_DOWNLOADS)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent(episodeId))
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext)
                .notify(notificationId(episodeId), notification)
        }
    }

    private fun postFailedNotification(
        episodeId: Long,
        title: String,
        podcastTitle: String,
    ) {
        if (!canPostNotifications()) return
        val text = if (podcastTitle.isNotBlank()) {
            "$podcastTitle · Download failed"
        } else {
            "Download failed"
        }
        val notification = NotificationCompat.Builder(applicationContext, AudiumApplication.CHANNEL_DOWNLOADS)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent(episodeId))
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext)
                .notify(notificationId(episodeId), notification)
        }
    }

    companion object {
        const val KEY_EPISODE_ID = "episode_id"
        const val TAG_DOWNLOAD = "audium_episode_download"
        private const val NOTIFICATION_ID_BASE = 20_000

        fun notificationId(episodeId: Long): Int =
            NOTIFICATION_ID_BASE + ((episodeId and 0x7FFF).toInt())

        fun cancelNotification(context: Context, episodeId: Long) {
            runCatching {
                NotificationManagerCompat.from(context).cancel(notificationId(episodeId))
            }
        }
    }
}
