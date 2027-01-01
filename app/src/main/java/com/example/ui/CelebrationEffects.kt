package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dub.MetricStatus
import com.example.dub.PracticeScoreResult
import com.example.dub.ScoreMetric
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
import com.example.ui.theme.PaperBorder
import com.example.ui.theme.PaperElevated
import com.example.ui.theme.PaperSurface
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.Sunny
import com.example.ui.theme.SunnyLip
import com.example.ui.theme.SunnySoft
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val startXFrac: Float,
    val startYFrac: Float,
    val vx: Float,
    val vy: Float,
    val sizeDp: Float,
    val rotationSpeed: Float,
    val initialRotation: Float,
    val shape: Int, // 0=ribbon, 1=circle, 2=star
    val color: Color
)

/**
 * Joyful physics-based confetti celebration raining across the screen right after recording!
 */
@Composable
fun ConfettiBurstOverlay(
    triggerKey: Int,
    starCount: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    val pieces = remember(triggerKey, starCount) {
        if (triggerKey == 0) emptyList()
        else {
            val colors = listOf(Sunny, Mango, Berry, SkyBlue, Mint, Grape)
            val count = when (starCount) {
                3 -> 68
                2 -> 42
                else -> 24
            }
            val rng = Random(triggerKey * 97 + starCount * 13)
            List(count) {
                val spread = (rng.nextFloat() - 0.5f) * 1.15f
                ConfettiPiece(
                    startXFrac = 0.5f + (rng.nextFloat() - 0.5f) * 0.24f,
                    startYFrac = 0.36f + (rng.nextFloat() - 0.5f) * 0.08f,
                    vx = spread,
                    vy = -0.58f - rng.nextFloat() * 0.55f,
                    sizeDp = 7f + rng.nextFloat() * 7f,
                    rotationSpeed = (rng.nextFloat() - 0.5f) * 720f,
                    initialRotation = rng.nextFloat() * 360f,
                    shape = rng.nextInt(3),
                    color = colors[rng.nextInt(colors.size)]
                )
            }
        }
    }

    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1850, easing = LinearEasing)
            )
        }
    }

    if (progress.value >= 1f || pieces.isEmpty()) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val alpha = if (t < 0.72f) 1f else ((1f - t) / 0.28f).coerceIn(0f, 1f)
        val gravity = 1.55f

        pieces.forEach { p ->
            val x = size.width * (p.startXFrac + p.vx * t * 0.85f)
            val y = size.height * (p.startYFrac + p.vy * t + 0.5f * gravity * t * t)
            val rot = p.initialRotation + p.rotationSpeed * t
            val pxSize = p.sizeDp.dp.toPx()
            val drawColor = p.color.copy(alpha = alpha)

            rotate(degrees = rot, pivot = Offset(x, y)) {
                when (p.shape) {
                    0 -> drawRoundRect(
                        color = drawColor,
                        topLeft = Offset(x - pxSize * 0.6f, y - pxSize * 0.25f),
                        size = Size(pxSize * 1.2f, pxSize * 0.5f),
                        cornerRadius = CornerRadius(pxSize * 0.15f)
                    )
                    1 -> drawCircle(color = drawColor, radius = pxSize * 0.36f, center = Offset(x, y))
                    else -> drawMiniStar(Offset(x, y), pxSize * 0.52f, drawColor)
                }
            }
        }
    }
}

private fun DrawScope.drawMiniStar(center: Offset, r: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) r else r * 0.45f
        val angle = -PI / 2.0 + i * PI / 5.0
        val x = center.x + (cos(angle) * radius).toFloat()
        val y = center.y + (sin(angle) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

/**
 * Cute bouncy smiling cartoon star drawn with Canvas (blushy cheeks + happy eyes when lit!).
 */
@Composable
fun SmilingCartoonStar(
    lit: Boolean,
    starSize: Dp,
    delayMs: Int = 0,
    triggerKey: Any = lit,
    modifier: Modifier = Modifier
) {
    val scale = remember(triggerKey, lit) { Animatable(if (lit) 0.25f else 0.9f) }

    LaunchedEffect(triggerKey, lit) {
        if (lit) {
            delay(delayMs.toLong())
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else {
            scale.snapTo(0.9f)
        }
    }

    Canvas(
        modifier = modifier
            .size(starSize)
            .scale(scale.value)
    ) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h * 0.53f)
        val outerR = minOf(w, h) * 0.47f
        val innerR = outerR * 0.54f

        val path = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = -PI / 2.0 + i * PI / 5.0
            val x = c.x + (cos(angle) * r).toFloat()
            val y = c.y + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        val fillColor = if (lit) Sunny else Color(0xFFEDE2CC)
        val strokeColor = if (lit) SunnyLip else Color(0xFFD7C8AE)

        drawPath(path, fillColor)
        drawPath(path, strokeColor, style = Stroke(width = outerR * 0.12f, cap = StrokeCap.Round))

        if (lit) {
            // Shiny forehead highlight
            drawOval(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = Offset(c.x - outerR * 0.22f, c.y - outerR * 0.50f),
                size = Size(outerR * 0.16f, outerR * 0.10f)
            )
            // Happy eyes
            val eyeX = outerR * 0.20f
            val eyeY = c.y - outerR * 0.04f
            drawCircle(InkPrimary, outerR * 0.085f, Offset(c.x - eyeX, eyeY))
            drawCircle(InkPrimary, outerR * 0.085f, Offset(c.x + eyeX, eyeY))
            drawCircle(Color.White, outerR * 0.032f, Offset(c.x - eyeX + outerR * 0.025f, eyeY - outerR * 0.03f))
            drawCircle(Color.White, outerR * 0.032f, Offset(c.x + eyeX + outerR * 0.025f, eyeY - outerR * 0.03f))
            // Rosy cheeks
            drawCircle(Color(0xFFFF7D8D).copy(alpha = 0.65f), outerR * 0.10f, Offset(c.x - eyeX * 1.48f, eyeY + outerR * 0.16f))
            drawCircle(Color(0xFFFF7D8D).copy(alpha = 0.65f), outerR * 0.10f, Offset(c.x + eyeX * 1.48f, eyeY + outerR * 0.16f))
            // Big smile
            val smile = Path().apply {
                moveTo(c.x - outerR * 0.13f, eyeY + outerR * 0.15f)
                quadraticTo(c.x, eyeY + outerR * 0.29f, c.x + outerR * 0.13f, eyeY + outerR * 0.15f)
            }
            drawPath(smile, InkPrimary, style = Stroke(width = outerR * 0.06f, cap = StrokeCap.Round))
        } else {
            // Sleepy closed arcs when unlit
            val eyeX = outerR * 0.20f
            val eyeY = c.y + outerR * 0.01f
            val stroke = Stroke(width = outerR * 0.055f, cap = StrokeCap.Round)
            drawLine(InkMuted, Offset(c.x - eyeX - outerR * 0.08f, eyeY), Offset(c.x - eyeX + outerR * 0.08f, eyeY), stroke.width, StrokeCap.Round)
            drawLine(InkMuted, Offset(c.x + eyeX - outerR * 0.08f, eyeY), Offset(c.x + eyeX + outerR * 0.08f, eyeY), stroke.width, StrokeCap.Round)
        }
    }
}

/**
 * Playful post-recording reward & gentle pronunciation-correction modal card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartoonStarScoreOverlay(
    score: PracticeScoreResult?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = score != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160)),
        modifier = modifier.fillMaxSize()
    ) {
        if (score == null) return@AnimatedVisibility

        val animatedScore by animateIntAsState(
            targetValue = score.totalScore,
            animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            label = "score_counter"
        )

        val infinite = rememberInfiniteTransition(label = "focus_word_bounce")
        val gentlePulse by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750),
                repeatMode = RepeatMode.Reverse
            ),
            label = "focus_word_scale"
        )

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
                shape = RoundedCornerShape(32.dp),
                color = PaperSurface,
                border = BorderStroke(3.dp, if (score.stars == 3) Sunny else PaperBorder),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .animateEnterExit(
                        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                        exit = scaleOut()
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {} // Swallow clicks inside card
                    )
                    .testTag("score_reward_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 3 Cute Smiling Cartoon Stars popping sequentially!
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        SmilingCartoonStar(
                            lit = score.stars >= 1,
                            starSize = 58.dp,
                            delayMs = 0,
                            triggerKey = score
                        )
                        SmilingCartoonStar(
                            lit = score.stars >= 2,
                            starSize = 74.dp,
                            delayMs = 150,
                            triggerKey = score
                        )
                        SmilingCartoonStar(
                            lit = score.stars >= 3,
                            starSize = 58.dp,
                            delayMs = 300,
                            triggerKey = score
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Big celebratory numeric score badge
                    Surface(
                        color = SunnySoft,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.5.dp, Sunny.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "$animatedScore",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 28.sp
                                ),
                                color = AmberInk
                            )
                            Text(
                                text = "分",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberInk
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = score.headlineZh,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                        color = InkPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(14.dp))

                    // 3 real acoustic metric pills: 音量 / 节奏 / 完整
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        score.metrics.forEach { metric ->
                            ScoreMetricPill(metric = metric, modifier = Modifier.weight(1f))
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Friendly pronunciation & rhythm coaching box
                    Surface(
                        color = MangoSoft,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Mango.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TipsAndUpdates,
                                contentDescription = null,
                                tint = Mango,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Text(
                                text = score.coachingTipZh,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = InkPrimary
                            )
                        }
                    }

                    // Gentle animated focus-word correction chips
                    if (score.focusWords.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = Grape,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "重点读读：",
                                style = MaterialTheme.typography.labelMedium,
                                color = Grape
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            score.focusWords.forEach { word ->
                                Surface(
                                    color = GrapeSoft,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.5.dp, Grape.copy(alpha = 0.45f)),
                                    modifier = Modifier.scale(if (score.stars < 3) gentlePulse else 1f)
                                ) {
                                    Text(
                                        text = word,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Grape,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Honest transparent micro-caption
                    Text(
                        text = "基于本地音量与节奏实时评分",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )

                    Spacer(Modifier.height(14.dp))

                    // Chunky toy-style dismiss button
                    val btnColor = if (score.stars == 3) Mint else Mango
                    val btnLip = if (score.stars == 3) MintLip else MangoLip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(btnLip)
                            .padding(bottom = 3.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(btnColor)
                            .clickable(onClick = onDismiss)
                            .testTag("dismiss_score_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (score.stars == 3) "太棒啦！继续" else "我再挑战一次！",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreMetricPill(metric: ScoreMetric, modifier: Modifier = Modifier) {
    val (bg, fg) = when (metric.status) {
        MetricStatus.GREAT -> MintSoft to Mint
        MetricStatus.GOOD -> SunnySoft to AmberInk
        MetricStatus.TRY_AGAIN -> BerrySoft to Berry
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = metric.labelZh,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = metric.shortHintZh,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1
            )
        }
    }
}

/**
 * Tiny persistent star/score badge displayed on recorded sentence cards so kids can tap
 * to reopen their encouraging feedback & focus-word tips anytime!
 */
@Composable
fun CompactStarScoreBadge(
    score: PracticeScoreResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SunnySoft,
        border = BorderStroke(1.5.dp, Sunny.copy(alpha = 0.85f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag("open_score_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            repeat(3) { idx ->
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = if (idx < score.stars) Sunny else Color(0xFFE0D2B8),
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(Modifier.width(3.dp))
            Text(
                text = "${score.totalScore}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = AmberInk
            )
        }
    }
}
