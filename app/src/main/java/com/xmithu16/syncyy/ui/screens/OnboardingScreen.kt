package com.xmithu16.syncyy.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xmithu16.syncyy.R
import com.xmithu16.syncyy.ui.apple.TextButton
import com.xmithu16.syncyy.ui.apple.appleClick
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private data class Point(val icon: ImageVector, val text: String)

private data class IntroPage(val title: String, val body: String, val points: List<Point> = emptyList())

private val Pink = Color(0xFFFF375F)
private val Orange = Color(0xFFFF9F0A)
private val Blue = Color(0xFF0A84FF)
private val Purple = Color(0xFFBF5AF2)
private val Green = Color(0xFF30D158)
private val Teal = Color(0xFF64D2FF)
private val TILES = listOf(Pink, Blue, Orange, Purple)
private val ORBS = listOf(Pink to Orange, Blue to Teal, Purple to Pink, Green to Teal, Orange to Purple)

private val pages = listOf(
    IntroPage("Meet Syncyy", "Turn any song into word-by-word synced lyrics."),
    IntroPage(
        "How it works", "Three steps, that's it.",
        listOf(
            Point(Icons.Rounded.MusicNote, "Add your song"),
            Point(Icons.Rounded.Lyrics, "Paste your lyrics"),
            Point(Icons.Rounded.TouchApp, "Play, then tap each word")
        )
    ),
    IntroPage(
        "What's inside", "Made for getting every syllable right.",
        listOf(
            Point(Icons.Rounded.Group, "Duets with overlapping singers"),
            Point(Icons.Rounded.TouchApp, "Redo just one line"),
            Point(Icons.Rounded.Mic, "Sing-along recording"),
            Point(Icons.Rounded.IosShare, "TTML and LRC export")
        )
    ),
    IntroPage("See it move", "Lyrics light up as they're sung."),
    IntroPage(
        "Is it offline?",
        "Yes. Syncing, preview, recording and export work without internet.",
        listOf(
            Point(Icons.Rounded.CloudOff, "No accounts and no tracking."),
            Point(Icons.Rounded.Search, "Find lyrics online sends the song name to lyric websites."),
            Point(Icons.Rounded.AutoAwesome, "AI Sync is optional and sends your audio and lyrics to Google Gemini using your own key.")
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
    var finishing by remember { mutableStateOf(false) }
    // 0..1 while everything leaves and the tick takes the stage, then the screen fades away
    val finale = remember { Animatable(0f) }
    val tick = remember { Animatable(0f) }
    val words = remember { Animatable(0f) }
    val leave = remember { Animatable(0f) }
    var root by remember { mutableStateOf(Offset.Zero) }
    var button by remember { mutableStateOf(Offset.Zero) }
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val progress by animateFloatAsState(
        targetValue = page.toFloat(),
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 90f),
        label = "IntroProgress"
    )

    BackHandler(enabled = page > 0 && !finishing) { page-- }

    LaunchedEffect(finishing) {
        if (!finishing) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        finale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 55f))
    }
    LaunchedEffect(finishing) {
        if (!finishing) return@LaunchedEffect
        delay(450)
        tick.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        words.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 200f))
        delay(900)
        leave.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        onDone()
    }

    // Content slips away as the finale starts
    val away = Modifier.graphicsLayer {
        val t = finale.value.coerceIn(0f, 1f)
        alpha = (1f - t * 1.6f).coerceAtLeast(0f)
        scaleX = 1f - 0.25f * t
        scaleY = 1f - 0.25f * t
    }

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { root = Offset(it.size.width.toFloat(), it.size.height.toFloat()) }
            .graphicsLayer {
                alpha = 1f - leave.value
                scaleX = 1f + 0.08f * leave.value
                scaleY = 1f + 0.08f * leave.value
            }
            .background(colors.background)
    ) {
        AmbientThings({ progress }, { finale.value })

        TextButton(
            onClick = onDone,
            enabled = !finishing,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp).then(away)
        ) { Text("Skip") }

        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = if (targetState > initialState) 1 else -1
                (fadeIn(tween(350, delayMillis = 90)) +
                    slideInHorizontally(spring(dampingRatio = 0.78f, stiffness = 180f)) { forward * it / 2 }) togetherWith
                    (fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { -forward * it / 3 })
            },
            label = "IntroPage",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 56.dp, bottom = 96.dp)
                .then(away)
        ) { index ->
            val content = pages[index]
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (index == 0) {
                    Pop(0) {
                        Image(
                            painter = painterResource(R.drawable.syncyy_mark),
                            contentDescription = "Syncyy logo",
                            modifier = Modifier.size(120.dp).clip(RoundedCornerShape(28.dp))
                        )
                    }
                }
                Pop(1) {
                    Text(
                        content.title,
                        style = MaterialTheme.typography.displaySmall.merge(
                            TextStyle(brush = Brush.linearGradient(listOf(Pink, Purple, Blue)))
                        ),
                        fontSize = 40.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
                Pop(2) {
                    Text(content.body, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                if (index == 3) Pop(3) { LyricDemo() }
                content.points.forEachIndexed { i, point ->
                    Pop(3 + i) { PointRow(point, TILES[i % TILES.size]) }
                }
                if (index == 0 || index == pages.lastIndex) {
                    Pop(6) { Text("Made by xMithu16 and Claude", style = MaterialTheme.typography.labelLarge, color = colors.primary) }
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(32.dp).then(away),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            pages.indices.forEach { i ->
                val width by animateFloatAsState(if (i == page) 24f else 8f, spring(0.55f, 400f), label = "dot")
                Box(
                    Modifier
                        .size(width = width.coerceAtLeast(0f).dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(if (i == page) colors.primary else colors.outlineVariant)
                )
            }
        }

        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp)
                .size(64.dp)
                .onGloballyPositioned { button = it.boundsInRoot().center }
                .graphicsLayer { alpha = if (finishing) 0f else 1f }
                .appleClick(depth = 0.85f, enabled = !finishing) {
                    if (page < pages.lastIndex) page++ else finishing = true
                }
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Pink, Purple))),
            contentAlignment = Alignment.Center
        ) {
            if (page < pages.lastIndex) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Continue", tint = Color.White, modifier = Modifier.size(28.dp))
            } else {
                Icon(Icons.Rounded.Check, "Start using Syncyy", tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }

        if (finishing) Finale(root, button, { finale.value }, { tick.value }, { words.value })
    }
}

/** The tick flies to the middle, draws itself and announces we're ready. */
@Composable
private fun Finale(screen: Offset, from: Offset, move: () -> Float, tick: () -> Float, words: () -> Float) {
    val size = 128.dp
    val half = with(LocalDensity.current) { size.toPx() / 2 }
    val middle = Offset(screen.x / 2, screen.y / 2 - half / 2)
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .size(size)
                .graphicsLayer {
                    val t = move()
                    translationX = from.x + (middle.x - from.x) * t - half
                    // Swoop upwards in a curve
                    translationY = from.y + (middle.y - from.y) * t - half -
                        sin(t.coerceIn(0f, 1f) * PI.toFloat()) * half
                    scaleX = 0.5f + 0.5f * t
                    scaleY = 0.5f + 0.5f * t
                }
        ) {
            val drawn = tick()
            val w = this.size.width
            // Glow, then a ripple once the tick lands
            drawCircle(
                Brush.radialGradient(listOf(Purple.copy(alpha = 0.55f), Color.Transparent), radius = w),
                radius = w
            )
            if (drawn > 0f) {
                drawCircle(
                    Color.White.copy(alpha = (1f - drawn) * 0.6f),
                    radius = w / 2 + drawn * w * 0.6f,
                    style = Stroke(w * 0.03f)
                )
            }
            drawCircle(Brush.linearGradient(listOf(Pink, Purple, Blue)))
            val first = (drawn * 2.2f).coerceAtMost(1f)
            val second = ((drawn - 0.45f) / 0.55f).coerceIn(0f, 1f)
            val a = Offset(w * 0.29f, w * 0.52f)
            val b = Offset(w * 0.44f, w * 0.67f)
            val c = Offset(w * 0.72f, w * 0.37f)
            // Before it lands, show the whole tick like the button it came from
            val path = Path().apply {
                moveTo(a.x, a.y)
                val f = if (drawn == 0f) 1f else first
                lineTo(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
                val s = if (drawn == 0f) 1f else second
                if (s > 0f) lineTo(b.x + (c.x - b.x) * s, b.y + (c.y - b.y) * s)
            }
            drawPath(path, Color.White, style = Stroke(w * 0.085f, cap = StrokeCap.Round))
        }
        Text(
            "Ready to Sync!",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val t = words()
                    translationY = middle.y + half * 1.4f + (1f - t) * half * 0.6f
                    scaleX = 0.7f + 0.3f * t
                    scaleY = 0.7f + 0.3f * t
                    alpha = t.coerceIn(0f, 1f)
                }
        )
    }
}

/** Springs its content in, a little later for each step. */
@Composable
private fun Pop(order: Int, content: @Composable () -> Unit) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(60L + order * 70L)
        shown.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 260f))
    }
    Box(
        Modifier.graphicsLayer {
            alpha = shown.value.coerceIn(0f, 1f)
            scaleX = 0.85f + 0.15f * shown.value
            scaleY = 0.85f + 0.15f * shown.value
            translationY = (1f - shown.value) * 40.dp.toPx()
        }
    ) { content() }
}

@Composable
private fun PointRow(point: Point, tint: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.8f), tint))),
            contentAlignment = Alignment.Center
        ) { Icon(point.icon, null, tint = Color.White) }
        Text(
            point.text,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Glossy bubbles with spinning light rings, drifting over soft colour. */
@Composable
private fun AmbientThings(progress: () -> Float, finale: () -> Float) {
    val drift = rememberInfiniteTransition(label = "Ambient")
    // One slow lap; everything else is a whole multiple of it, so the loop never jumps
    val time by drift.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Restart),
        label = "AmbientTime"
    )
    Canvas(Modifier.fillMaxSize()) {
        val at = progress().coerceIn(0f, spots.lastIndex.toFloat())
        val from = at.toInt()
        val to = (from + 1).coerceAtMost(spots.lastIndex)
        val t = at - from
        val gone = finale().coerceIn(0f, 1f)

        listOf(Pink, Blue, Purple).forEachIndexed { i, color ->
            val angle = time + i * 2.1f + at * 0.9f
            val center = Offset(
                size.width * (0.5f + 0.45f * cos(angle)),
                size.height * (0.45f + 0.35f * sin(angle))
            )
            val radius = size.width * 0.8f
            drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent), center, radius),
                radius,
                center
            )
        }

        val middle = Offset(size.width / 2, size.height / 2)
        spots[0].indices.forEach { i ->
            val (ax, ay) = spots[from][i]
            val (bx, by) = spots[to][i]
            val home = Offset(
                (ax + (bx - ax) * t) * size.width + sin(time * 3 + i) * 10.dp.toPx(),
                (ay + (by - ay) * t) * size.height + sin(time * 2 + i * 1.3f) * 18.dp.toPx()
            )
            // In the finale they shoot outwards, off the screen
            val center = home + (home - middle) * (gone * 2.5f)
            val (first, second) = ORBS[i]
            // A hop and a flip on the way to the next page
            val hop = sin(t * PI.toFloat())
            val pulse = 1f + 0.07f * sin(time * 5 + i * 2f)
            val r = (26 + i % 3 * 4).dp.toPx() * (pulse + 0.35f * hop) * (1f - gone)
            if (r < 1f) return@forEach

            drawCircle(
                Brush.radialGradient(listOf(first.copy(alpha = 0.45f), Color.Transparent), center, r * 2.6f),
                r * 2.6f,
                center
            )
            // Spinning comet rings, a sharp one over a wide soft one
            val spin = time * (if (i % 2 == 0) 360f else -360f) * 2 / (2 * PI.toFloat()) + i * 70f + t * 360f
            rotate(spin, center) {
                val ring = Brush.sweepGradient(
                    0f to Color.Transparent, 0.45f to first, 0.7f to second, 0.9f to Color.White, 1f to Color.Transparent,
                    center = center
                )
                drawCircle(ring, r * 1.45f, center, alpha = 0.35f, style = Stroke(r * 0.35f))
                drawCircle(ring, r * 1.45f, center, style = Stroke(r * 0.09f))
                drawCircle(Color.White, r * 0.11f, Offset(center.x + r * 1.45f, center.y - r * 0.12f))
            }
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.9f), first, second),
                    Offset(center.x - r * 0.35f, center.y - r * 0.45f),
                    r * 1.6f
                ),
                r,
                center
            )
            // Glassy highlight
            drawOval(
                Color.White.copy(alpha = 0.35f),
                topLeft = Offset(center.x - r * 0.55f, center.y - r * 0.85f),
                size = Size(r * 1.1f, r * 0.45f)
            )
            val flip = abs(cos(t * PI.toFloat())).coerceAtLeast(0.05f)
            val kind = (i + if (t < 0.5f) from else to) % 4
            rotate(sin(time * 2 + i) * 14f, center) {
                scale(flip, 1f, center) { thing(kind, center, r * 0.5f, Color.White) }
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
