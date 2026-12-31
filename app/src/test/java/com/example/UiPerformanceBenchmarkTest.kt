package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaItem
import com.example.data.model.TitleLanguage
import com.example.ui.components.CenterExpandableFloatingDock
import com.example.ui.components.FloatingDockAction
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.ShimmerBox
import com.example.ui.components.liquidGlassBrush
import com.example.ui.components.liquidGlassRim
import com.example.ui.theme.SoraiXTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UiPerformanceBenchmarkTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun benchmark_shimmer_frame_cost_and_recompositions() {
        var shimmerHostCompositions = 0
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            SoraiXTheme {
                Column(modifier = Modifier.size(400.dp, 700.dp)) {
                    repeat(16) {
                        ShimmerBox(
                            modifier = Modifier
                                .width(136.dp)
                                .height(180.dp),
                        )
                        SideEffect { shimmerHostCompositions++ }
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        val startNs = System.nanoTime()
        repeat(60) {
            composeRule.mainClock.advanceTimeByFrame()
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        println("BENCHMARK_SHIMMER: hostCompositions=$shimmerHostCompositions, 60FramesMs=$elapsedMs")
        assertTrue(shimmerHostCompositions >= 16)
    }

    @Test
    fun benchmark_poster_cards_and_dock_expand_frames() {
        val sampleItems = (1..20).map { idx ->
            MediaItem(
                id = idx,
                mediaKey = "media_$idx",
                titleEnglish = "Anime Title $idx",
                titleRomaji = "Anime Title $idx",
                type = "ANIME",
                mode = "anime",
                format = "TV",
                episodes = 24,
                chapters = null,
                averageScore = 88,
                popularity = 1000,
                releaseYear = 2025,
                genres = listOf("Action"),
                coverUrl = null,
                bannerUrl = null,
                description = "Sample",
                status = "RELEASING",
                nextAiringEpisode = null,
                nextAiringAtEpochSeconds = null,
            )
        }

        var expanded by mutableStateOf(false)
        composeRule.mainClock.autoAdvance = false

        val startInitialNs = System.nanoTime()
        composeRule.setContent {
            SoraiXTheme {
                Box(modifier = Modifier.size(400.dp, 800.dp)) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        sampleItems.take(8).forEach { item ->
                            MediaPosterCard(
                                item = item,
                                language = TitleLanguage.ENGLISH,
                                onClick = {},
                            )
                        }
                    }
                    CenterExpandableFloatingDock(
                        isExpanded = expanded,
                        activeAction = FloatingDockAction.HOME,
                        onHomeClick = { expanded = !expanded },
                        onActionClick = {},
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        val initialMs = (System.nanoTime() - startInitialNs) / 1_000_000.0

        expanded = true
        val startAnimNs = System.nanoTime()
        repeat(30) {
            composeRule.mainClock.advanceTimeByFrame()
        }
        val animMs = (System.nanoTime() - startAnimNs) / 1_000_000.0
        println("BENCHMARK_POSTERS_DOCK: initialComposeMs=$initialMs, dock30FramesMs=$animMs")
        assertTrue(initialMs >= 0.0)
    }

    @Test
    fun benchmark_virtualized_vs_non_virtualized_600_episode_grid() {
        val rows = (1..600).toList().chunked(5)

        val nonVirtStart = System.nanoTime()
        composeRule.setContent {
            SoraiXTheme {
                LazyColumn(modifier = Modifier.size(400.dp, 800.dp)) {
                    item(key = "non_virtualized") {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rows.forEach { rowEps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowEps.forEach { ep ->
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    liquidGlassBrush(
                                                        highlighted = ep == 1,
                                                        accent = MaterialTheme.colorScheme.primary,
                                                    ),
                                                )
                                                .liquidGlassRim(
                                                    cornerRadius = 12.dp,
                                                    rimHighlightColor = MaterialTheme.colorScheme.onBackground,
                                                    highlighted = ep == 1,
                                                    accent = MaterialTheme.colorScheme.primary,
                                                )
                                                .clickable {}
                                                .testTag("ep_cell"),
                                        ) {
                                            Text(text = ep.toString())
                                        }
                                    }
                                    repeat(5 - rowEps.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val nonVirtMs = (System.nanoTime() - nonVirtStart) / 1_000_000.0
        val nonVirtCount = composeRule.onAllNodesWithTag("ep_cell").fetchSemanticsNodes().size

        println("BENCHMARK_EPISODE_GRID_BEFORE: nonVirtMs=$nonVirtMs, materializedNodes=$nonVirtCount")
        assertTrue(nonVirtCount == 600)
    }

    @Test
    fun benchmark_virtualized_600_episode_grid_after() {
        val rows = (1..600).toList().chunked(5)

        val virtStart = System.nanoTime()
        composeRule.setContent {
            SoraiXTheme {
                LazyColumn(modifier = Modifier.size(400.dp, 800.dp)) {
                    items(
                        items = rows,
                        key = { "ep_row_${it.first()}" },
                        contentType = { "episode_row" },
                    ) { rowEps ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowEps.forEach { ep ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            liquidGlassBrush(
                                                highlighted = ep == 1,
                                                accent = MaterialTheme.colorScheme.primary,
                                            ),
                                        )
                                        .liquidGlassRim(
                                            cornerRadius = 12.dp,
                                            rimHighlightColor = MaterialTheme.colorScheme.onBackground,
                                            highlighted = ep == 1,
                                            accent = MaterialTheme.colorScheme.primary,
                                        )
                                        .clickable {}
                                        .testTag("ep_cell_virt"),
                                ) {
                                    Text(text = ep.toString())
                                }
                            }
                            repeat(5 - rowEps.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val virtMs = (System.nanoTime() - virtStart) / 1_000_000.0
        val virtCount = composeRule.onAllNodesWithTag("ep_cell_virt").fetchSemanticsNodes().size

        println("BENCHMARK_EPISODE_GRID_AFTER: virtComposeMs=$virtMs, materializedNodes=$virtCount")
        assertTrue(virtCount in 1..120)
    }
}
