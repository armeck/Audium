package com.example.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.AudiumApplication
import com.example.data.local.DownloadStatus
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

        val targetDir = repository.getEpisodesDirectory()
        val tempFile = File(targetDir, "ep_${episodeId}.tmp")
        val finalFile = File(targetDir, "ep_${episodeId}.audio")

        return@withContext try {
            dao.updateDownloadProgress(
                episodeId = episodeId,
                status = DownloadStatus.DOWNLOADING.name,
                progress = 1,
            )

            val request = Request.Builder()
                .url(episode.audioUrl)
                .header("User-Agent", "AudiumPodcastPlayer/1.0")
                .build()

            app.httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    dao.updateDownloadProgress(episodeId, DownloadStatus.FAILED.name, 0)
                    return@withContext Result.failure()
                }
                val body = response.body ?: run {
                    dao.updateDownloadProgress(episodeId, DownloadStatus.FAILED.name, 0)
                    return@withContext Result.failure()
                }
                val totalBytes = body.contentLength().takeIf { it > 0 } ?: episode.fileSizeBytes
                var downloadedBytes = 0L
                var lastReportedProgress = -1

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
                Result.success()
            }
        } catch (_: Exception) {
            if (tempFile.exists()) tempFile.delete()
            dao.updateDownloadProgress(episodeId, DownloadStatus.FAILED.name, 0)
            Result.retry()
        }
    }

    companion object {
        const val KEY_EPISODE_ID = "episode_id"
        const val TAG_DOWNLOAD = "audium_episode_download"
    }
}
