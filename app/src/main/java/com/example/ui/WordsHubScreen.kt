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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import com.example.dub.CoreWordItem
import com.example.dub.DailyWordCatalog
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
import com.example.ui.theme.PaperSurface
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueLip
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.Sunny

/**
 * Clean dedicated Daily Words tab featuring one strong Hero launch card
 * and today's 5 tap-to-listen interactive vocabulary flashcards.
 */
@Composable
fun WordsHubScreen(
    uiState: DubbingUiState,
    onPlayWordAudio: (CoreWordItem) -> Unit,
    onStartDailyQuiz: () -> Unit,
    onStartBonusQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snap = uiState.dailyChallengeSnapshot
    val totalBank = DailyWordCatalog.allWords.size

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier
            .fillMaxSize()
            .background(PaperBg)
            .drawBehind {
                drawCircle(
                    color = SkyBlueSoft.copy(alpha = 0.72f),
                    radius = size.width * 0.44f,
                    center = Offset(size.width * 0.90f, size.height * 0.06f)
                )
                drawCircle(
                    color = GrapeSoft.copy(alpha = 0.5f),
                    radius = size.width * 0.32f,
                    center = Offset(size.width * 0.06f, size.height * 0.65f)
                )
            },
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item(span = { GridItemSpan(2) }, key = "words_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "每日词挑战",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = InkPrimary
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MangoSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, null, tint = Mango, modifier = Modifier.size(16.dp))
                        Text(
                            text = "连续 ${snap.streakDays} 天",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MangoLip
                        )
                    }
                }
            }
        }

        // Single clean Hero Launch Card
        item(span = { GridItemSpan(2) }, key = "words_hero") {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = SkyBlue,
                shadowElevation = 5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(SkyBlue, Color(0xFF5D7CFF))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (snap.todayCompleted) "今日挑战已完成" else "今日 5 词趣味闯关",
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (snap.todayCompleted) {
                                    "今日最高答对 ${snap.todayBestCorrect}/5 题，继续保持！"
                                } else {
                                    "看词选意 · 句子填空 · 听音辨词"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        if (snap.todayCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Sunny,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Total vocabulary mastery progress bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = {
                                if (totalBank == 0) 0f else snap.masteredCount.toFloat() / totalBank.toFloat()
                            },
                            color = Sunny,
                            trackColor = Color.White.copy(alpha = 0.28f),
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text(
                            text = "已掌握 ${snap.masteredCount}/$totalBank",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .clickable(onClick = onStartDailyQuiz)
                                .testTag("start_daily_quiz_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = SkyBlueLip, modifier = Modifier.size(22.dp))
                                Text(
                                    text = if (snap.todayCompleted) "重玩今日题" else "开始闯关",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SkyBlueLip
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onStartBonusQuiz)
                                .testTag("start_bonus_quiz_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text("随机加练", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Section heading
        item(span = { GridItemSpan(2) }, key = "words_section_label") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "今日核心词汇",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    color = InkPrimary
                )
                Text(
                    text = "点卡片听例句",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
        }

        // Today's 5 word flashcards
        items(
            items = uiState.todayCoreWords,
            key = { it.word },
            span = { item ->
                if (item == uiState.todayCoreWords.lastOrNull() && uiState.todayCoreWords.size % 2 == 1) {
                    GridItemSpan(2)
                } else {
                    GridItemSpan(1)
                }
            }
        ) { wordItem ->
            val isSpeaking = uiState.speakingChallengeWord == wordItem.word
            val mastered = wordItem.word.lowercase() in snap.masteredWords
            WordFlashTile(
                item = wordItem,
                isSpeaking = isSpeaking,
                mastered = mastered,
                onClick = { onPlayWordAudio(wordItem) }
            )
        }
    }
}

@Composable
private fun WordFlashTile(
    item: CoreWordItem,
    isSpeaking: Boolean,
    mastered: Boolean,
    onClick: () -> Unit
) {
    val palette = badgePaletteFor(item.accentIndex)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PaperSurface,
        border = BorderStroke(
            width = if (isSpeaking) 2.dp else 1.dp,
            color = when {
                isSpeaking -> SkyBlue
                mastered -> Mint.copy(alpha = 0.55f)
                else -> PaperBorder
            }
        ),
        shadowElevation = if (isSpeaking) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("word_flash_${item.word}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (mastered) MintSoft else palette.soft
                ) {
                    Text(
                        text = item.categoryZh,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (mastered) MintLip else palette.lip,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = if (isSpeaking) Icons.AutoMirrored.Rounded.VolumeUp else if (mastered) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "播放例句",
                    tint = when {
                        isSpeaking -> SkyBlue
                        mastered -> Mint
                        else -> InkMuted
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = item.word,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${item.meaningZh} · ${item.phoneticHint}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
