package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dub.CoreWordItem
import com.example.dub.DailyChallengeSnapshot
import com.example.dub.QuizOption
import com.example.dub.QuizQuestionType
import com.example.dub.WordQuizQuestion
import com.example.ui.theme.AmberInk
import com.example.ui.theme.Berry
import com.example.ui.theme.BerryLip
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
import com.example.ui.theme.SunnyLip
import com.example.ui.theme.SunnySoft
import kotlin.math.roundToInt

/**
 * Playful interactive Daily Core English Word Challenge screen.
 * Reuses real pre-generated offline NeuTTS Mini 1 audio clips from the app's 64 stories!
 */
@Composable
fun DailyChallengeScreen(
    questions: List<WordQuizQuestion>,
    snapshot: DailyChallengeSnapshot,
    isBonusRound: Boolean,
    isSpeakingAudio: Boolean,
    onPlayWordAudio: (CoreWordItem) -> Unit,
    onRoundFinished: (correctFirstTry: Int, masteredWords: List<String>, isBonus: Boolean) -> Unit,
    onStartBonusRound: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var currentIndex by remember(questions) { mutableIntStateOf(0) }
    var answeredCorrectly by remember(questions) { mutableStateOf(false) }
    var wrongPickedWords by remember(questions) { mutableStateOf(emptySet<String>()) }
    var firstTryCorrectCount by remember(questions) { mutableIntStateOf(0) }
    var masteredInRound by remember(questions) { mutableStateOf(emptyList<String>()) }
    var roundFinished by remember(questions) { mutableStateOf(false) }
    var confettiKey by remember { mutableIntStateOf(0) }
    var shakeKey by remember { mutableIntStateOf(0) }
    var feedbackMessage by remember(questions) { mutableStateOf<String?>(null) }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeKey) {
        if (shakeKey > 0) {
            listOf(-14f, 14f, -10f, 10f, -5f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(45))
            }
        }
    }

    // Auto-play story sentence audio smoothly for LISTEN_PICK questions
    val currentQuestion = questions.getOrNull(currentIndex)
    LaunchedEffect(questions, currentIndex, roundFinished) {
        if (!roundFinished && currentQuestion?.type == QuizQuestionType.LISTEN_PICK) {
            onPlayWordAudio(currentQuestion.target)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PaperBg)
                .drawBehind {
                    drawCircle(
                        color = SkyBlueSoft.copy(alpha = 0.88f),
                        radius = size.width * 0.44f,
                        center = Offset(size.width * 0.92f, size.height * 0.08f)
                    )
                    drawCircle(
                        color = GrapeSoft.copy(alpha = 0.7f),
                        radius = size.width * 0.34f,
                        center = Offset(size.width * 0.06f, size.height * 0.32f)
                    )
                    drawCircle(
                        color = SunnySoft.copy(alpha = 0.72f),
                        radius = size.width * 0.40f,
                        center = Offset(size.width * 0.86f, size.height * 0.86f)
                    )
                }
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = PaperSurface,
                    border = BorderStroke(1.5.dp, PaperBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("back_from_daily_challenge_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "返回绘本首页",
                            tint = InkPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = if (isBonusRound) "单词趣味加练" else "每日单词挑战",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = InkPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    // 5 progress stars/dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        questions.forEachIndexed { idx, _ ->
                            val isDone = idx < currentIndex || (idx == currentIndex && answeredCorrectly) || roundFinished
                            val isCurrent = idx == currentIndex && !roundFinished
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Sunny,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .width(if (isCurrent) 20.dp else 10.dp)
                                        .height(8.dp)
                                        .background(
                                            color = if (isCurrent) SkyBlue else PaperBorder,
                                            shape = RoundedCornerShape(999.dp)
                                        )
                                )
                            }
                        }
                    }
                }

                // Streak badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MangoSoft,
                    border = BorderStroke(1.5.dp, Mango.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "连续打卡",
                            tint = Mango,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${snapshot.streakDays}天",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MangoLip
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (roundFinished || currentQuestion == null) {
                ChallengeResultView(
                    totalQuestions = questions.size,
                    correctFirstTry = firstTryCorrectCount,
                    streakDays = snapshot.streakDays,
                    masteredTotal = snapshot.masteredCount,
                    roundWords = questions.map { it.target },
                    onTapWord = onPlayWordAudio,
                    onPlayAgain = onStartBonusRound,
                    onBackHome = onBack,
                    modifier = Modifier.weight(1f)
                )
            } else {
                AnimatedContent(
                    targetState = currentQuestion,
                    transitionSpec = {
                        (slideInHorizontally { it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut(tween(140)))
                    },
                    label = "quiz_question_switch",
                    modifier = Modifier.weight(1f)
                ) { q ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Main playful prompt card
                        QuizPromptCard(
                            question = q,
                            isSpeaking = isSpeakingAudio,
                            answeredCorrectly = answeredCorrectly,
                            feedbackMessage = feedbackMessage,
                            onPlayAudio = { onPlayWordAudio(q.target) },
                            modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                        )

                        Spacer(Modifier.height(16.dp))

                        // 4 bouncy option buttons
                        q.options.forEachIndexed { optIdx, option ->
                            val isWrongPicked = option.word in wrongPickedWords
                            val showAsCorrect = answeredCorrectly && option.isCorrect
                            QuizOptionButton(
                                index = optIdx,
                                option = option,
                                isWrongPicked = isWrongPicked,
                                isRevealedCorrect = showAsCorrect,
                                enabled = !answeredCorrectly && !isWrongPicked,
                                onClick = {
                                    if (option.isCorrect) {
                                        val firstTry = wrongPickedWords.isEmpty()
                                        if (firstTry) {
                                            firstTryCorrectCount++
                                            masteredInRound = (masteredInRound + q.target.word).distinct()
                                        }
                                        answeredCorrectly = true
                                        feedbackMessage = if (firstTry) "太棒啦！一次答对 +1 星！" else "答对啦！记住它哦！"
                                        confettiKey++
                                    } else {
                                        wrongPickedWords = wrongPickedWords + option.word
                                        shakeKey++
                                        feedbackMessage = "差一点点，点小喇叭再听听试试！"
                                    }
                                }
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        // Warm learning card & Next button when answered right
                        AnimatedVisibility(
                            visible = answeredCorrectly,
                            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                            exit = fadeOut()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MintSoft,
                                    border = BorderStroke(1.5.dp, Mint.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.TipsAndUpdates,
                                                contentDescription = null,
                                                tint = MintLip,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "${q.target.word} · ${q.target.meaningZh}（${q.target.phoneticHint}）",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MintLip
                                            )
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        Text(
                                            text = q.target.exampleEn,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = q.target.exampleZh,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                val isLast = currentIndex >= questions.lastIndex
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (isLast) SunnyLip else MintLip)
                                        .padding(bottom = 4.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (isLast) Sunny else Mint)
                                        .clickable {
                                            if (isLast) {
                                                roundFinished = true
                                                confettiKey++
                                                onRoundFinished(firstTryCorrectCount, masteredInRound, isBonusRound)
                                            } else {
                                                currentIndex++
                                                answeredCorrectly = false
                                                wrongPickedWords = emptySet()
                                                feedbackMessage = null
                                            }
                                        }
                                        .testTag("quiz_next_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (isLast) "完成挑战！看成绩" else "下一题",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }

        // Joyful confetti celebration on correct answer & completion!
        ConfettiBurstOverlay(
            triggerKey = confettiKey,
            starCount = if (roundFinished) 3 else 2
        )
    }
}

@Composable
private fun QuizPromptCard(
    question: WordQuizQuestion,
    isSpeaking: Boolean,
    answeredCorrectly: Boolean,
    feedbackMessage: String?,
    onPlayAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = badgePaletteFor(question.accentIndex)
    val infinite = rememberInfiniteTransition(label = "quiz_speaker_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(460),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = PaperSurface,
        border = BorderStroke(
            2.dp,
            if (answeredCorrectly) Mint.copy(alpha = 0.7f) else palette.primary.copy(alpha = 0.4f)
        ),
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(palette.soft.copy(alpha = 0.65f), PaperSurface)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mode & category chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.primary
                ) {
                    Text(
                        text = "${question.questionIndex + 1}/5 · ${question.type.badgeZh}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = PaperElevated
                ) {
                    Text(
                        text = "${question.target.level.badgeZh.substringBefore(" ")} · ${question.target.categoryZh}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = question.type.instructionZh,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            when (question.type) {
                QuizQuestionType.EN_TO_ZH -> {
                    Text(
                        text = question.target.word,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = InkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = GrapeSoft
                    ) {
                        Text(
                            text = question.target.phoneticHint,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = Grape,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                }

                QuizQuestionType.FILL_BLANK -> {
                    Text(
                        text = question.target.blankedExampleEn(),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = InkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PaperElevated
                    ) {
                        Text(
                            text = question.target.exampleZh,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                QuizQuestionType.LISTEN_PICK -> {
                    Text(
                        text = "中文提示：${question.target.meaningZh}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = InkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "点击下面小喇叭听故事原句",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Tactile playful speaker button (plays real offline NeuTTS Mini 1 story clip!)
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .scale(if (isSpeaking) pulse else 1f)
                    .clip(CircleShape)
                    .background(if (isSpeaking) SunnyLip else SkyBlueLip)
                    .padding(bottom = 3.dp)
                    .clip(CircleShape)
                    .background(if (isSpeaking) Sunny else SkyBlue)
                    .clickable(onClick = onPlayAudio)
                    .testTag("quiz_speaker_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "播放例句范读",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            if (feedbackMessage != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (answeredCorrectly) MintSoft else BerrySoft
                ) {
                    Text(
                        text = feedbackMessage,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (answeredCorrectly) MintLip else BerryLip,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizOptionButton(
    index: Int,
    option: QuizOption,
    isWrongPicked: Boolean,
    isRevealedCorrect: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val (bg, lip, border, fg) = when {
        isRevealedCorrect -> listOf(Mint, MintLip, MintLip, Color.White)
        isWrongPicked -> listOf(BerrySoft, Berry.copy(alpha = 0.35f), Berry.copy(alpha = 0.4f), BerryLip)
        else -> listOf(PaperSurface, PaperBorder, PaperBorder, InkPrimary)
    }

    val letter = ('A' + index).toString()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(lip)
            .padding(bottom = 3.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("quiz_option_$index"),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = when {
                    isRevealedCorrect -> Color.White.copy(alpha = 0.28f)
                    isWrongPicked -> Berry.copy(alpha = 0.16f)
                    else -> SunnySoft
                },
                border = BorderStroke(1.dp, border.copy(alpha = 0.4f)),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isRevealedCorrect) Color.White else if (isWrongPicked) BerryLip else AmberInk
                    )
                }
            }

            Text(
                text = option.displayLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                color = fg,
                modifier = Modifier.weight(1f)
            )

            when {
                isRevealedCorrect -> Icon(Icons.Default.CheckCircle, contentDescription = "回答正确", tint = Color.White, modifier = Modifier.size(24.dp))
                isWrongPicked -> Icon(Icons.Default.Close, contentDescription = "再试试", tint = BerryLip, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChallengeResultView(
    totalQuestions: Int,
    correctFirstTry: Int,
    streakDays: Int,
    masteredTotal: Int,
    roundWords: List<CoreWordItem>,
    onTapWord: (CoreWordItem) -> Unit,
    onPlayAgain: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stars = when {
        correctFirstTry >= totalQuestions -> 3
        correctFirstTry >= 3 -> 2
        else -> 1
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = PaperSurface,
            border = BorderStroke(3.dp, if (stars == 3) Sunny else PaperBorder),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("challenge_result_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    SmilingCartoonStar(lit = stars >= 1, starSize = 54.dp, delayMs = 0)
                    SmilingCartoonStar(lit = stars >= 2, starSize = 70.dp, delayMs = 140)
                    SmilingCartoonStar(lit = stars >= 3, starSize = 54.dp, delayMs = 280)
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = when (stars) {
                        3 -> "满分小单词王！"
                        2 -> "表现超级棒！"
                        else -> "勇敢挑战真厉害！"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "一次答对 $correctFirstTry / $totalQuestions 题",
                    style = MaterialTheme.typography.titleMedium,
                    color = Mango
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MangoSoft,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${streakDays} 天",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MangoLip
                            )
                            Text("连续打卡", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MintSoft,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$masteredTotal 词",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MintLip
                            )
                            Text("累计掌握", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "点一点巩固今天的核心词汇：",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    roundWords.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SkyBlueSoft,
                            border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onTapWord(item) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = SkyBlue, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${item.word} · ${item.meaningZh}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(SkyBlueLip)
                        .padding(bottom = 3.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SkyBlue)
                        .clickable(onClick = onPlayAgain)
                        .testTag("challenge_play_again_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Refresh, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Text("再挑战一组新词", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onBackHome)
                        .testTag("challenge_back_home_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("返回绘本首页", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                    }
                }
            }
        }
    }
}
