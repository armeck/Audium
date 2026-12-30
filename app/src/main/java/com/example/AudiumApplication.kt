package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.AudiumDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.remote.ItunesApiService
import com.example.data.remote.RssFeedParser
import com.example.data.repository.PodcastRepository
import com.example.playback.PlaybackController
import com.example.workers.FeedRefreshWorker
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AudiumApplication : Application() {

    lateinit var database: AudiumDatabase
        private set

    lateinit var httpClient: OkHttpClient
        private set

    lateinit var repository: PodcastRepository
        private set

    lateinit var playbackController: PlaybackController
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = AudiumDatabase.getInstance(this)
        httpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        val moshi = Moshi.Builder().build()
        val itunesApi = Retrofit.Builder()
            .baseUrl(ItunesApiService.BASE_URL)
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ItunesApiService::class.java)

        val preferencesRepository = PreferencesRepository(this)
        val rssFeedParser = RssFeedParser(httpClient)

        repository = PodcastRepository(
            context = this,
            dao = database.audiumDao(),
            preferencesRepository = preferencesRepository,
            itunesApi = itunesApi,
            rssFeedParser = rssFeedParser,
        )

        playbackController = PlaybackController(this, repository)
        createNotificationChannels()
        schedulePeriodicFeedRefresh()
        appScope.launch {
            runCatching { repository.reconcileMissingDownloads() }
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val playbackChannel = NotificationChannel(
                CHANNEL_PLAYBACK,
                getString(R.string.notification_channel_playback),
                NotificationManager.IMPORTANCE_LOW,
            )
            val downloadChannel = NotificationChannel(
                CHANNEL_DOWNLOADS,
                getString(R.string.notification_channel_downloads),
                NotificationManager.IMPORTANCE_LOW,
            )
            manager.createNotificationChannel(playbackChannel)
            manager.createNotificationChannel(downloadChannel)
        }
    }

    private fun schedulePeriodicFeedRefresh() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val work = PeriodicWorkRequestBuilder<FeedRefreshWorker>(3, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            FeedRefreshWorker.UNIQUE_PERIODIC_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            work,
        )
    }

    companion object {
        const val CHANNEL_PLAYBACK = "audium_playback"
        const val CHANNEL_DOWNLOADS = "audium_downloads"
    }
}
