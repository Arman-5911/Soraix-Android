package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.SoraiXDatabase
import com.example.data.preferences.UserPreferencesStore
import com.example.data.remote.AniListApi
import com.example.data.remote.BackgroundWorkQueue
import com.example.data.remote.HostCircuitBreaker
import com.example.data.remote.HostRateLimiter
import com.example.data.remote.PerEndpointTimeoutInterceptor
import com.example.data.remote.SORAIX_BASE_URL
import com.example.data.remote.SoraiXApi
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaRepository
import com.example.notifications.EpisodeReminderScheduler
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val circuitBreaker = HostCircuitBreaker()
    val rateLimiter = HostRateLimiter()
    val workQueue = BackgroundWorkQueue(maxConcurrent = 2)

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cache(Cache(File(appContext.cacheDir, "http_cache"), 24L * 1024L * 1024L))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .callTimeout(22, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val original = chain.request()
            val builder = original.newBuilder()
            if (original.header("Accept") == null) {
                builder.header("Accept", "application/json")
            }
            if (original.header("User-Agent") == null) {
                builder.header("User-Agent", "SoraiX-Android/1.0")
            }
            chain.proceed(builder.build())
        }
        .addInterceptor(PerEndpointTimeoutInterceptor())
        .addInterceptor(rateLimiter)
        .addInterceptor(circuitBreaker)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            },
        )
        .build()

    val imageOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(rateLimiter)
        .build()

    val soraiXApi: SoraiXApi = Retrofit.Builder()
        .baseUrl("$SORAIX_BASE_URL/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(SoraiXApi::class.java)

    val aniListApi: AniListApi = Retrofit.Builder()
        .baseUrl("https://graphql.anilist.co/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AniListApi::class.java)

    val database: SoraiXDatabase = Room.databaseBuilder(
        appContext,
        SoraiXDatabase::class.java,
        "soraix_database",
    ).addMigrations(SoraiXDatabase.MIGRATION_3_4)
        .fallbackToDestructiveMigration(true)
        .build()

    val preferencesStore: UserPreferencesStore = UserPreferencesStore(appContext)
    val episodeReminderScheduler: EpisodeReminderScheduler = EpisodeReminderScheduler(appContext)

    val mediaRepository: MediaRepository = MediaRepository(
        soraiXApi = soraiXApi,
        aniListApi = aniListApi,
        cacheDao = database.cacheDao(),
        moshi = moshi,
        okHttpClient = okHttpClient,
        workQueue = workQueue,
    )

    val libraryRepository: LibraryRepository = LibraryRepository(
        libraryDao = database.libraryDao(),
        searchHistoryDao = database.searchHistoryDao(),
        browseHistoryDao = database.browseHistoryDao(),
        progressDao = database.progressDao(),
        bookmarkDao = database.bookmarkDao(),
        reminderDao = database.reminderDao(),
        reminderScheduler = episodeReminderScheduler,
        moshi = moshi,
    )
}
