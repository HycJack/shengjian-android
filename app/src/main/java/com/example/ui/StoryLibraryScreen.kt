package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.DubbingUiState
import com.example.story.StoryLevel
import com.example.story.StoryPassage
import com.example.ui.theme.Berry
import com.example.ui.theme.Grape
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Mango
import com.example.ui.theme.Mint
import com.example.ui.theme.MintLip
import com.example.ui.theme.PaperBg
import com.example.ui.theme.PaperBorder
import com.example.ui.theme.PaperElevated
import com.example.ui.theme.PaperSurface
import com.example.ui.theme.Sunny

/**
 * Clean 2-column illustrated Picture-Book Shelf replacing the old tall stacked story card feed.
 * Shows 4–6 storybook covers immediately at once with zero visual clutter!
 */
@Composable
fun StoryLibraryScreen(
    uiState: DubbingUiState,
    onSelectFilter: (StoryLevel?) -> Unit,
    onOpenStory: (StoryPassage) -> Unit,
    onWatchStory: (StoryPassage) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PaperBg)
    ) {
        // Minimal Library Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "绘本库",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = InkPrimary
            )
            Text(
                text = "共 ${uiState.filteredStories.size} 篇",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = InkSecondary
            )
        }

        // Single-row compact level pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            item(key = "filter_all") {
                LibraryFilterChip("全部", uiState.selectedLevelFilter == null, Mango, { onSelectFilter(null) }, "filter_all")
            }
            item(key = "filter_starter") {
                LibraryFilterChip("LV.1 入门", uiState.selectedLevelFilter == StoryLevel.STARTER, Mint, { onSelectFilter(StoryLevel.STARTER) }, "filter_starter")
            }
            item(key = "filter_basic") {
                LibraryFilterChip("LV.2 基础", uiState.selectedLevelFilter == StoryLevel.BASIC, Grape, { onSelectFilter(StoryLevel.BASIC) }, "filter_basic")
            }
            item(key = "filter_intermediate") {
                LibraryFilterChip("LV.3 进阶", uiState.selectedLevelFilter == StoryLevel.INTERMEDIATE, Berry, { onSelectFilter(StoryLevel.INTERMEDIATE) }, "filter_intermediate")
            }
        }

        // 2-Column Bookshelf Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(
                items = uiState.filteredStories,
                key = { it.id }
            ) { story ->
                BookshelfTile(
                    story = story,
                    recordedCount = uiState.storyProgressCounts[story.id] ?: 0,
                    onOpen = { onOpenStory(story) },
                    onWatch = { onWatchStory(story) }
                )
            }
        }
    }
}

@Composable
private fun LibraryFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent else PaperSurface,
        border = BorderStroke(1.dp, if (selected) accent else PaperBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else InkSecondary
            )
        }
    }
}

@Composable
private fun BookshelfTile(
    story: StoryPassage,
    recordedCount: Int,
    onOpen: () -> Unit,
    onWatch: () -> Unit
) {
    val total = story.sentences.size
    val completed = recordedCount >= total && total > 0
    val accent = when (story.level) {
        StoryLevel.STARTER -> Mint
        StoryLevel.BASIC -> Grape
        StoryLevel.INTERMEDIATE -> Berry
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpen)
            .testTag("story_card_${story.id}")
    ) {
        // Picture-book cover
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 11.5f)
                .clip(RoundedCornerShape(20.dp))
        ) {
            StorySceneArtwork(
                resId = story.coverRes,
                artTheme = story.coverArtTheme,
                contentDescription = story.titleZh,
                sceneIndex = 0,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1f to Color(0x881B1624)
                        )
                    )
            )
            Surface(
                color = accent.copy(alpha = 0.92f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = story.level.badgeZh.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            if (completed) {
                Surface(
                    shape = CircleShape,
                    color = Sunny,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Star, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
            }
            Text(
                text = "$total 句",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(7.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = story.titleZh,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = story.titleEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (recordedCount > 0) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onWatch)
                        .testTag("watch_story_${story.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.14f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = "看成片",
                                tint = accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LinearProgressIndicator(
                progress = { recordedCount.toFloat() / total.coerceAtLeast(1).toFloat() },
                color = if (completed) Mint else accent,
                trackColor = PaperElevated,
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Text(
                text = "$recordedCount/$total",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp
                ),
                color = if (completed) MintLip else InkSecondary
            )
        }
    }
}
