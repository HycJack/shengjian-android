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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import com.example.ui.theme.AmberInk
import com.example.ui.theme.Berry
import com.example.ui.theme.BerrySoft
import com.example.ui.theme.Grape
import com.example.ui.theme.GrapeSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Mango
import com.example.ui.theme.MangoLip
import com.example.ui.theme.MangoSoft
import com.example.ui.theme.Mint
import com.example.ui.theme.MintLip
import com.example.ui.theme.MintSoft
import com.example.ui.theme.PaperBg
import com.example.ui.theme.PaperBorder
import com.example.ui.theme.PaperElevated
import com.example.ui.theme.PaperSurface
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueLip
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.Sunny
import com.example.ui.theme.SunnySoft

/**
 * Redesigned airy, magazine-style Storybook Home tab.
 * Eliminates stacked walls of banners/cards by focusing on:
 *  1. Clean greeting header + subtle star pill
 *  2. One Hero Spotlight story card (focal point)
 *  3. Horizontal carousel of illustrated picture-book posters
 *  4. Compact 2-tile daily progress bento row (Words & Badges)
 *  5. 3-pill graded bookshelf shortcut strip
 */
@Composable
fun HomeDiscoverScreen(
    uiState: DubbingUiState,
    onOpenStory: (StoryPassage) -> Unit,
    onOpenLibraryFiltered: (StoryLevel?) -> Unit,
    onOpenWordsTab: () -> Unit,
    onOpenBadgesTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = uiState.heroSpotlightStory
    val heroDone = uiState.storyProgressCounts[hero.id] ?: 0
    val heroTotal = hero.sentences.size
    val dailySnap = uiState.dailyChallengeSnapshot

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(PaperBg)
            .drawBehind {
                drawCircle(
                    color = SunnySoft.copy(alpha = 0.72f),
                    radius = size.width * 0.44f,
                    center = Offset(size.width * 0.94f, size.height * 0.04f)
                )
                drawCircle(
                    color = SkyBlueSoft.copy(alpha = 0.55f),
                    radius = size.width * 0.34f,
                    center = Offset(size.width * 0.04f, size.height * 0.34f)
                )
            },
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // 1. Minimal airy greeting header
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "你好，小主播",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Text(
                        text = "绘声小剧场",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = InkPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SunnySoft,
                    border = BorderStroke(1.dp, Sunny.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "已收集星星",
                            tint = Sunny,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${uiState.totalEarnedStars}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = AmberInk
                        )
                    }
                }
            }
        }

        // 2. Hero Spotlight Story Card (single strong focal point!)
        item(key = "hero_spotlight") {
            HeroSpotlightCard(
                story = hero,
                recordedCount = heroDone,
                totalCount = heroTotal,
                onClick = { onOpenStory(hero) },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // 3. Horizontal Carousel: 精选绘本 (breaks vertical monotony!)
        item(key = "featured_carousel") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeadingRow(
                    title = "精选推荐",
                    actionLabel = "全部 ${uiState.stories.size} 篇",
                    onAction = { onOpenLibraryFiltered(null) }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(
                        items = uiState.carouselStories,
                        key = { it.id }
                    ) { story ->
                        PosterCarouselCard(
                            story = story,
                            recordedCount = uiState.storyProgressCounts[story.id] ?: 0,
                            onClick = { onOpenStory(story) }
                        )
                    }
                }
            }
        }

        // 4. Clean 2-tile Daily Progress Bento Row (flat, calm, scannable)
        item(key = "daily_bento") {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "今日探索",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    color = InkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Words shortcut tile
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = SkyBlueSoft,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 122.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onOpenWordsTab)
                            .testTag("open_daily_challenge_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SkyBlue,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Quiz,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (dailySnap.streakDays > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = Mango,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            "${dailySnap.streakDays}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = MangoLip
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "每日词挑战",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Text(
                                text = if (dailySnap.todayCompleted) {
                                    "今日最高 ${dailySnap.todayBestCorrect}/5 题"
                                } else {
                                    "5 个故事核心词"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SkyBlueLip
                            )
                        }
                    }

                    // Badges shortcut tile
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = SunnySoft,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 122.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onOpenBadgesTab)
                            .testTag("open_badge_wall_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Sunny,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "勋章收藏馆",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Text(
                                text = "已点亮 ${uiState.unlockedBadgeCount}/${uiState.badges.size} 枚",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberInk
                            )
                        }
                    }
                }
            }
        }

        // 5. Sleek 3-level Shelf Shortcut Row
        item(key = "level_shelf") {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "按难度挑故事",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    color = InkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val starterCount = uiState.stories.count { it.level == StoryLevel.STARTER }
                    val basicCount = uiState.stories.count { it.level == StoryLevel.BASIC }
                    val interCount = uiState.stories.count { it.level == StoryLevel.INTERMEDIATE }
                    LevelShortcutPill(
                        levelTag = "LV.1",
                        label = "入门",
                        count = starterCount,
                        accent = Mint,
                        soft = MintSoft,
                        onClick = { onOpenLibraryFiltered(StoryLevel.STARTER) },
                        modifier = Modifier.weight(1f)
                    )
                    LevelShortcutPill(
                        levelTag = "LV.2",
                        label = "基础",
                        count = basicCount,
                        accent = Grape,
                        soft = GrapeSoft,
                        onClick = { onOpenLibraryFiltered(StoryLevel.BASIC) },
                        modifier = Modifier.weight(1f)
                    )
                    LevelShortcutPill(
                        levelTag = "LV.3",
                        label = "进阶",
                        count = interCount,
                        accent = Berry,
                        soft = BerrySoft,
                        onClick = { onOpenLibraryFiltered(StoryLevel.INTERMEDIATE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSpotlightCard(
    story: StoryPassage,
    recordedCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val started = recordedCount > 0
    val completed = recordedCount >= totalCount && totalCount > 0
    val progress = if (totalCount > 0) recordedCount.toFloat() / totalCount.toFloat() else 0f

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = PaperSurface,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 11f)
            .clip(RoundedCornerShape(30.dp))
            .clickable(onClick = onClick)
            .testTag("hero_story_card_${story.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            StorySceneArtwork(
                resId = story.coverRes,
                artTheme = story.coverArtTheme,
                contentDescription = story.titleZh,
                sceneIndex = 0,
                modifier = Modifier.fillMaxSize()
            )
            // Soft cinematic bottom vignette for crisp legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x281B1624),
                            0.42f to Color.Transparent,
                            1f to Color(0xD61B1624)
                        )
                    )
            )
            // Top subtle status tag
            Surface(
                color = Color(0xCC2E2438),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Sunny,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when {
                            completed -> "今日重温 · ${story.level.badgeZh.substringBefore(" ")}"
                            started -> "继续跟读 · ${story.level.badgeZh.substringBefore(" ")}"
                            else -> "今日推荐 · ${story.level.badgeZh.substringBefore(" ")}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            // Bottom title + progress + clean Play pill
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = story.titleEn,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "《${story.titleZh}》 · $totalCount 句",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFF3EBF9)
                    )
                    if (started) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = Sunny,
                            trackColor = Color.White.copy(alpha = 0.28f),
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MangoLip)
                        .padding(bottom = 3.dp)
                        .clip(CircleShape)
                        .background(Mango)
                        .clickable(onClick = onClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "开始练习",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterCarouselCard(
    story: StoryPassage,
    recordedCount: Int,
    onClick: () -> Unit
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
            .width(148.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("carousel_story_${story.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(22.dp))
        ) {
            StorySceneArtwork(
                resId = story.coverRes,
                artTheme = story.coverArtTheme,
                contentDescription = story.titleZh,
                sceneIndex = 0,
                modifier = Modifier.fillMaxSize()
            )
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
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = story.level.badgeZh.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = story.titleZh,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (recordedCount > 0) "已录 $recordedCount/$total 句" else "$total 句 · 点击跟读",
            style = MaterialTheme.typography.labelSmall,
            color = if (completed) MintLip else InkMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionHeadingRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            color = InkPrimary
        )
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = Mango
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Mango,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LevelShortcutPill(
    levelTag: String,
    label: String,
    count: Int,
    accent: Color,
    soft: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = soft,
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("home_level_$levelTag")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = levelTag,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = accent
            )
            Text(
                text = "$label · $count",
                style = MaterialTheme.typography.labelSmall,
                color = InkPrimary
            )
        }
    }
}
