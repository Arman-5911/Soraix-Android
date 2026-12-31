package com.example

import com.example.data.local.WatchProgressEntity
import com.example.data.model.BackupBookmarkItem
import com.example.data.model.BackupLibraryItem
import com.example.data.model.BackupPreferences
import com.example.data.model.BackupReadProgressItem
import com.example.data.model.BackupWatchProgressItem
import com.example.data.model.EpisodePlaybackPosition
import com.example.data.model.SoraiXBackupPayload
import com.example.ui.screens.watch.formatPlaybackTime
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerReaderUpgradeTest {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val backupAdapter = moshi.adapter(SoraiXBackupPayload::class.java)

    @Test
    fun episodePositions_encodeAndParseRoundTrip() {
        val original = mapOf(
            1 to EpisodePlaybackPosition(episode = 1, positionMs = 125_000L, durationMs = 1_440_000L),
            12 to EpisodePlaybackPosition(episode = 12, positionMs = 720_000L, durationMs = 1_440_000L),
        )
        val encoded = WatchProgressEntity.encodeEpisodePositions(original)
        val parsed = WatchProgressEntity.parseEpisodePositions(encoded)

        assertEquals(2, parsed.size)
        assertEquals(125_000L, parsed[1]?.positionMs)
        assertEquals(1_440_000L, parsed[1]?.durationMs)
        assertEquals(0.5f, parsed[12]?.progressFraction ?: 0f, 0.001f)
    }

    @Test
    fun episodePositions_legacySinglePositionFallback() {
        val entity = WatchProgressEntity(
            mediaKey = "anilist:1",
            lastEpisode = 3,
            positionMs = 45_000L,
            episodePositionsCsv = "",
        )
        val pos = entity.positionForEpisode(3)
        assertEquals(45_000L, pos?.positionMs)
        assertEquals(null, entity.positionForEpisode(2))
    }

    @Test
    fun backupPayload_v2RoundTripPreservesProgressBookmarksAndPrefs() {
        val payload = SoraiXBackupPayload(
            app = "SoraiX",
            version = 2,
            library = listOf(BackupLibraryItem(mediaId = 21, titleEnglish = "One Piece")),
            watchProgress = listOf(
                BackupWatchProgressItem(
                    mediaKey = "anilist:21",
                    lastEpisode = 5,
                    positionMs = 210_000L,
                    episodePositionsCsv = "5:210000:1440000",
                ),
            ),
            readProgress = listOf(
                BackupReadProgressItem(
                    mediaKey = "manga:1",
                    lastChapterId = "ch-10",
                    lastChapterNumber = "10",
                    lastPageIndex = 7,
                ),
            ),
            bookmarks = listOf(
                BackupBookmarkItem(
                    bookmarkKey = "manga:1_ch-10_7",
                    mediaKey = "manga:1",
                    chapterId = "ch-10",
                    chapterNumber = "10",
                    chapterTitle = "Chapter 10",
                    pageIndex = 7,
                    totalPages = 22,
                ),
            ),
            preferences = BackupPreferences(
                autoSkipIntroOutro = false,
                subtitleSizeScale = 1.25f,
                subtitleStyle = "AMBER",
                readerTint = "SEPIA",
                readerDimmer = 0.25f,
                volumeKeyPaging = true,
            ),
        )

        val json = backupAdapter.toJson(payload)
        val decoded = backupAdapter.fromJson(json)!!

        assertEquals(2, decoded.version)
        assertEquals(1, decoded.library.size)
        assertEquals("5:210000:1440000", decoded.watchProgress.first().episodePositionsCsv)
        assertEquals(7, decoded.readProgress.first().lastPageIndex)
        assertEquals(1, decoded.bookmarks.size)
        assertEquals("SEPIA", decoded.preferences?.readerTint)
        assertEquals(1.25f, decoded.preferences?.subtitleSizeScale)
    }

    @Test
    fun backupPayload_v1LegacyJsonImportsCleanly() {
        val v1Json = """
            {
              "app": "SoraiX",
              "version": 1,
              "exportedAt": 1700000000000,
              "library": [
                {
                  "mediaId": 100,
                  "titleEnglish": "Frieren",
                  "genresCsv": "Adventure|Fantasy",
                  "isFavorite": true
                }
              ]
            }
        """.trimIndent()
        val decoded = backupAdapter.fromJson(v1Json)!!
        assertEquals(1, decoded.library.size)
        assertTrue(decoded.watchProgress.isEmpty())
        assertTrue(decoded.bookmarks.isEmpty())
        assertEquals(null, decoded.preferences)
    }

    @Test
    fun formatPlaybackTime_formatsMinutesAndHours() {
        assertEquals("00:00", formatPlaybackTime(0L))
        assertEquals("04:12", formatPlaybackTime(252_000L))
        assertEquals("1:02:05", formatPlaybackTime(3_725_000L))
    }
}
