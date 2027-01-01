package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.DubbingUiState
import com.example.dub.AchievementBadge
import com.example.dub.BadgeStatus
import com.example.ui.theme.AmberInk
import com.example.ui.theme.BerrySoft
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
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.Sunny
import com.example.ui.theme.SunnyLip
import com.example.ui.theme.SunnySoft

/**
 * Joyful Achievement Badge Collection Wall showing all 12 collectible toy medallions,
 * real unlock progress, hero stats banner, tap-to-inspect detail dialog, and confetti!
 */
@Composable
fun BadgeWallScreen(
    uiState: DubbingUiState,
    onBack: () -> Unit,
    showBackButton: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    var selectedBadge by remember { mutableStateOf<BadgeStatus?>(null) }
    var confettiTrigger by remember { mutableIntStateOf(0) }
    val unlockedCount = uiState.unlockedBadgeCount
    val totalCount = uiState.badges.size
    val stats = uiState.achievementStats

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PaperBg)
                .drawBehind {
                    drawCircle(
                        color = SunnySoft.copy(alpha = 0.85f),
                        radius = size.width * 0.45f,
                        center = Offset(size.width * 0.88f, size.height * 0.08f)
                    )
                    drawCircle(
                        color = BerrySoft.copy(alpha = 0.5f),
                        radius = size.width * 0.34f,
                        center = Offset(size.width * 0.06f, size.height * 0.35f)
                    )
                }
        ) {
            // Minimal gallery header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showBackButton) {
                        Surface(
                            shape = CircleShape,
                            color = PaperSurface,
                            border = BorderStroke(1.dp, PaperBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBack)
                                .testTag("back_from_badges_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ChevronLeft,
                                    contentDescription = "返回",
                                    tint = InkPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "勋章馆",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = InkPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SunnySoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.EmojiEvents, null, tint = Sunny, modifier = Modifier.size(16.dp))
                        Text(
                            text = "$unlockedCount / $totalCount",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = AmberInk
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Airy open trophy summary bar (replaces nested colored boxes!)
                item(span = { GridItemSpan(2) }, key = "hero_summary") {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = PaperSurface,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("badge_hero_summary")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LinearProgressIndicator(
                                progress = {
                                    if (totalCount == 0) 0f
                                    else unlockedCount.toFloat() / totalCount.toFloat()
                                },
                                color = Sunny,
                                trackColor = PaperElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SummaryStatText(
                                    label = "完成故事",
                                    value = "${stats.completedStoryCount}",
                                    accentColor = Mint
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 1.dp, height = 28.dp)
                                        .background(PaperBorder)
                                )
                                SummaryStatText(
                                    label = "最高评分",
                                    value = if (stats.bestSentenceScore > 0) "${stats.bestSentenceScore}" else "--",
                                    accentColor = Mango
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 1.dp, height = 28.dp)
                                        .background(PaperBorder)
                                )
                                SummaryStatText(
                                    label = "三星句数",
                                    value = "${stats.threeStarSentencesCount}",
                                    accentColor = Color(0xFF1F7FE0)
                                )
                            }
                        }
                    }
                }

                // 12 Collectible Badge Cards
                items(
                    items = uiState.badges,
                    key = { it.badge.id }
                ) { status ->
                    BadgeWallCard(
                        status = status,
                        onClick = {
                            selectedBadge = status
                            if (status.unlocked) confettiTrigger++
                        }
                    )
                }

                item(span = { GridItemSpan(2) }) {
                    Spacer(Modifier.height(16.dp))
                }
            }
        }

        // Celebratory confetti when tapping an unlocked badge
        ConfettiBurstOverlay(
            triggerKey = confettiTrigger,
            starCount = 3
        )

        // Tap-to-inspect detail dialog
        selectedBadge?.let { status ->
            BadgeDetailDialog(
                status = status,
                onDismiss = { selectedBadge = null }
            )
        }
    }
}

@Composable
private fun SummaryStatText(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = accentColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary
        )
    }
}

@Composable
private fun BadgeWallCard(
    status: BadgeStatus,
    onClick: () -> Unit
) {
    val palette = badgePaletteFor(status.badge.accentIndex)
    val unlocked = status.unlocked

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = PaperSurface,
        border = BorderStroke(
            width = 2.dp,
            color = if (unlocked) palette.primary.copy(alpha = 0.55f) else PaperBorder
        ),
        shadowElevation = if (unlocked) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("badge_card_${status.badge.id}")
    ) {
        Column(
            modifier = Modifier
                .background(
                    if (unlocked) {
                        Brush.verticalGradient(listOf(palette.soft.copy(alpha = 0.72f), PaperSurface))
                    } else {
                        Brush.verticalGradient(listOf(PaperSurface, PaperSurface))
                    }
                )
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                BadgeMedallionIcon(
                    visualKind = status.badge.visualKind,
                    accentIndex = status.badge.accentIndex,
                    unlocked = unlocked,
                    iconSize = 82.dp
                )
                if (!unlocked) {
                    Surface(
                        shape = CircleShape,
                        color = PaperElevated,
                        border = BorderStroke(1.5.dp, PaperBorder),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "未解锁",
                                tint = InkMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Mint,
                        border = BorderStroke(1.5.dp, Color.White),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "已解锁",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = status.badge.titleZh,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = if (unlocked) InkPrimary else InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = status.badge.subtitleZh,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = if (unlocked) InkSecondary else InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            if (unlocked) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SunnySoft,
                    border = BorderStroke(1.dp, Sunny.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Default.Star, null, tint = Sunny, modifier = Modifier.size(13.dp))
                        Text(
                            text = "已点亮",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = AmberInk
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { status.progressFraction },
                        color = palette.primary,
                        trackColor = PaperElevated,
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        text = "${status.current}/${status.badge.target}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp
                        ),
                        color = InkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeDetailDialog(
    status: BadgeStatus,
    onDismiss: () -> Unit
) {
    val palette = badgePaletteFor(status.badge.accentIndex)
    val unlocked = status.unlocked

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x661B1624))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = PaperSurface,
            border = BorderStroke(3.dp, if (unlocked) Sunny else PaperBorder),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("badge_detail_dialog")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BadgeMedallionIcon(
                    visualKind = status.badge.visualKind,
                    accentIndex = status.badge.accentIndex,
                    unlocked = unlocked,
                    iconSize = 112.dp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = status.badge.titleZh,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = status.badge.subtitleZh,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (unlocked) palette.soft else PaperElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (unlocked) "达成条件：${status.badge.ruleHintZh}" else "解锁条件：${status.badge.ruleHintZh}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (unlocked) "恭喜你点亮了这枚闪亮勋章！" else "当前进度：${status.current} / ${status.badge.target}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (unlocked) palette.lip else InkSecondary
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (unlocked) MintLip else MangoLip)
                        .padding(bottom = 3.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (unlocked) Mint else Mango)
                        .clickable(onClick = onDismiss)
                        .testTag("badge_detail_close_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unlocked) "太开心啦！" else "加油去收集！",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Celebratory popup shown right inside SentenceCardScreen when the kid unlocks new badge(s).
 */
@Composable
fun BadgeUnlockDialog(
    badges: List<AchievementBadge>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (badges.isEmpty()) return
    var unlockBurstKey by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(badges) {
        unlockBurstKey++
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x661B1624))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = PaperSurface,
            border = BorderStroke(3.dp, Sunny),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("badge_unlock_dialog")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SunnySoft,
                    border = BorderStroke(1.5.dp, Sunny.copy(alpha = 0.8f))
                ) {
                    Text(
                        text = if (badges.size > 1) "解锁 ${badges.size} 枚新勋章！" else "解锁新勋章！",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    badges.take(3).forEach { badge ->
                        BadgeMedallionIcon(
                            visualKind = badge.visualKind,
                            accentIndex = badge.accentIndex,
                            unlocked = true,
                            iconSize = if (badges.size == 1) 112.dp else 78.dp
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = badges.joinToString(" · ") { it.titleZh },
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = badges.first().ruleHintZh,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(SunnyLip)
                        .padding(bottom = 3.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Sunny)
                        .clickable(onClick = onDismiss)
                        .testTag("dismiss_badge_unlock_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "收下闪亮勋章！",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }
        ConfettiBurstOverlay(
            triggerKey = unlockBurstKey,
            starCount = 3
        )
    }
}
