package com.boardradar.app.core

import android.content.Context
import androidx.room.Room
import com.boardradar.app.BuildConfig
import com.boardradar.app.data.local.BoardRadarDatabase
import com.boardradar.app.data.prefs.UserPreferences
import com.boardradar.app.data.remote.BoardRadarApi
import com.boardradar.app.data.remote.SyncManager
import com.boardradar.app.data.repository.BackupManager
import com.boardradar.app.data.repository.TrackerRepository
import com.boardradar.app.data.seed.SeedLoader
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.MediaType.Companion.toMediaType
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Lightweight manual dependency injection container — zero reflection, instant cold start.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: BoardRadarDatabase by lazy {
        Room.databaseBuilder(appContext, BoardRadarDatabase::class.java, "boardradar.db")
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()
    }

    val userPreferences: UserPreferences by lazy { UserPreferences(appContext) }

    private val okHttpClient: OkHttpClient by lazy {
        val cacheDir = File(appContext.cacheDir, "http_cache")
        OkHttpClient.Builder()
            .cache(Cache(cacheDir, 10L * 1024 * 1024)) // 10 MB cache
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    val api: BoardRadarApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://example.github.io/boardradar/data/") // Overridden per request via @Url
            .client(okHttpClient)
            .addConverterFactory(JsonCodec.json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(BoardRadarApi::class.java)
    }

    val syncManager: SyncManager by lazy {
        SyncManager(
            api = api,
            opportunityDao = database.opportunityDao(),
            trackerDao = database.trackerDao(),
            announcementDao = database.announcementDao(),
            sourceStateDao = database.sourceStateDao(),
            userPreferences = userPreferences,
            defaultBaseUrl = BuildConfig.FEED_BASE_URL
        )
    }

    val seedLoader: SeedLoader by lazy {
        SeedLoader(
            context = appContext,
            opportunityDao = database.opportunityDao(),
            announcementDao = database.announcementDao(),
            sourceStateDao = database.sourceStateDao(),
            trackerDao = database.trackerDao(),
            userPreferences = userPreferences
        )
    }

    val trackerRepository: TrackerRepository by lazy {
        TrackerRepository(
            trackerDao = database.trackerDao(),
            opportunityDao = database.opportunityDao(),
            taskDao = database.taskDao(),
            announcementDao = database.announcementDao(),
            intelligenceDao = database.intelligenceDao()
        )
    }

    val backupManager: BackupManager by lazy {
        BackupManager(
            trackerDao = database.trackerDao(),
            taskDao = database.taskDao()
        )
    }
}
