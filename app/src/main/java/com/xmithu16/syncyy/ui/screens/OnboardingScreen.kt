package com.xmithu16.syncyy.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import com.xmithu16.syncyy.ui.apple.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.xmithu16.syncyy.ui.apple.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xmithu16.syncyy.R
import kotlin.math.PI
import kotlin.math.sin

private data class IntroPage(val title: String, val body: String, val points: List<String> = emptyList())

private val pages = listOf(
    IntroPage("Meet Syncyy", "Turn any song into word-by-word synced lyrics."),
    IntroPage(
        "How it works", "Three steps, that's it.",
        listOf("1. Add your audio", "2. Paste your lyrics", "3. Play and stamp each word")
    ),
    IntroPage(
        "What's inside", "Made for getting every syllable right.",
        listOf("Duets with overlapping singers", "Hold to stamp and A-B loop", "Sing-along recording", "TTML and LRC export")
    ),
    IntroPage("See it move", "Lyrics light up as they're sung."),
    IntroPage(
        "Is it offline?",
        "Yes. Syncing, preview, recording and export work without internet.",
        listOf(
            "Find lyrics online sends the song name to lyric websites.",
            "AI Sync is optional and sends your audio and lyrics to Google Gemini using your own key."
        )
    )
)

// Where each floating thing sits on each page, as fractions of the screen.
// Values outside 0..1 mean it has drifted off.
private val spots = listOf(
    listOf(0.14f to 0.14f, -0.2f to 0.1f, 0.86f to 0.12f, 0.10f to 0.30f, 0.90f to 0.20f),
    listOf(0.84f to 0.22f, 0.20f to 0.10f, 1.2f to 0.30f, 0.78f to 0.08f, 0.12f to 0.20f),
    listOf(0.16f to 0.74f, 0.88f to 0.78f, 0.18f to 0.12f, 1.2f to 0.55f, 0.55f to 0.88f),
    listOf(0.50f to 0.08f, 0.10f to 0.66f, 0.90f to 0.60f, 0.30f to 0.84f, -0.2f to 0.4f),
    listOf(0.86f to 0.86f, 0.62f to 0.10f, 0.12f to 0.84f, 0.88f to 0.34f, 0.24f to 0.10f)
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val colors = MaterialTheme.colorScheme
    val progress by animateFloatAsState(
        targetValue = page.toFloat(),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 120f),
        label = "IntroProgress"
    )

    BackHandler(enabled = page > 0) { page-- }

    Box(Modifier.fillMaxSize().background(colors.background)) {
        AmbientThings(progress, listOf(colors.primary, colors.secondary, colors.tertiary))

        TextButton(
            onClick = onDone,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)
        ) { Text("Skip") }

        AnimatedContent(
            targetState = page,
            transitionSpec = {
                (fadeIn(tween(420, delayMillis = 120)) + slideInVertically { it / 8 }) togetherWith
                    (fadeOut(tween(200)) + slideOutVertically { -it / 8 })
            },
            label = "IntroPage",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 56.dp, bottom = 96.dp)
        ) { index ->
            val content = pages[index]
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (index == 0) {
                    Image(
                        painter = painterResource(R.drawable.syncyy_mark),
                        contentDescription = "Syncyy logo",
                        modifier = Modifier.size(112.dp).clip(RoundedCornerShape(32.dp))
                    )
                }
                Text(content.title, style = MaterialTheme.typography.displaySmall, color = colors.onBackground, textAlign = TextAlign.Center)
                Text(content.body, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                if (index == 3) LyricDemo()
                content.points.forEach { point ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainer.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(point, color = colors.onSurface, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                    }
                }
                if (index == 0 || index == pages.lastIndex) {
                    Text("Made by xMithu16 and Claude", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(32.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            pages.indices.forEach { i ->
                Box(
                    Modifier
                        .size(width = if (i == page) 22.dp else 8.dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(if (i == page) colors.primary else colors.outlineVariant)
                )
            }
        }

        FloatingActionButton(
            onClick = { if (page < pages.lastIndex) page++ else onDone() },
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp)
        ) {
            if (page < pages.lastIndex) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Continue")
            } else {
                Icon(Icons.Rounded.Check, "Start using Syncyy")
            }
        }
    }
}

@Composable
private fun AmbientThings(progress: Float, palette: List<Color>) {
    val drift = rememberInfiniteTransition(label = "Ambient")
    val time by drift.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "AmbientTime"
    )
    Canvas(Modifier.fillMaxSize()) {
        val from = progress.toInt().coerceIn(0, spots.lastIndex)
        val to = (from + 1).coerceAtMost(spots.lastIndex)
        val t = (progress - from).coerceIn(0f, 1f)
        spots[0].indices.forEach { i ->
            val (ax, ay) = spots[from][i]
            val (bx, by) = spots[to][i]
            val bob = sin(time + i * 1.3f)
            val center = Offset(
                (ax + (bx - ax) * t) * size.width + sin(time * 2 + i) * 6.dp.toPx(),
                (ay + (by - ay) * t) * size.height + bob * 14.dp.toPx()
            )
            val color = palette[i % palette.size]
            // Soft glow behind each thing
            drawCircle(color.copy(alpha = 0.07f), radius = 64.dp.toPx(), center = center)
            // Each thing turns into the next shape as the page changes
            rotate(bob * 12f + progress * 90f, pivot = center) {
                thing((i + from) % 4, center, 20.dp.toPx() * (1f - t), color.copy(alpha = 0.75f * (1f - t)))
                thing((i + to) % 4, center, 20.dp.toPx() * t, color.copy(alpha = 0.75f * t))
            }
        }
    }
}

private fun DrawScope.thing(kind: Int, center: Offset, r: Float, color: Color) {
    if (r <= 0.5f) return
    val (x, y) = center
    when (kind) {
        0 -> drawCircle(color, radius = r * 0.7f, center = center)
        1 -> { // music note
            drawOval(color, topLeft = Offset(x - r, y + r * 0.2f), size = Size(r, r * 0.75f))
            drawLine(color, Offset(x - r * 0.05f, y + r * 0.55f), Offset(x - r * 0.05f, y - r), r * 0.2f, StrokeCap.Round)
            drawLine(color, Offset(x - r * 0.05f, y - r), Offset(x + r * 0.7f, y - r * 0.55f), r * 0.24f, StrokeCap.Round)
        }
        2 -> { // sound bars
            listOf(0.5f, 1f, 0.7f).forEachIndexed { i, h ->
                val bx = x + (i - 1) * r * 0.65f
                drawLine(color, Offset(bx, y - r * h), Offset(bx, y + r * h), r * 0.3f, StrokeCap.Round)
            }
        }
        else -> { // sparkle
            val path = Path().apply {
                moveTo(x, y - r)
                quadraticTo(x, y, x + r, y)
                quadraticTo(x, y, x, y + r)
                quadraticTo(x, y, x - r, y)
                quadraticTo(x, y, x, y - r)
                close()
            }
            drawPath(path, color)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LyricDemo() {
    val words = remember { listOf("Every", "word", "lands", "right", "on", "the", "beat") }
    val loop = rememberInfiniteTransition(label = "Demo")
    val at by loop.animateFloat(
        initialValue = 0f,
        targetValue = words.size + 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "DemoWord"
    )
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceContainer.copy(alpha = 0.85f), modifier = Modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier.padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            words.forEachIndexed { i, word ->
                Text(
                    word,
                    fontSize = 28.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        at.toInt() == i -> colors.primary
                        at > i -> colors.onSurface
                        else -> colors.onSurface.copy(alpha = 0.3f)
                    }
                )
            }
        }
    }
}
