package com.xmithu16.syncyy.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import com.xmithu16.syncyy.ui.apple.Button
import androidx.compose.material3.Icon
import com.xmithu16.syncyy.ui.apple.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.xmithu16.syncyy.ui.apple.OutlinedTextField
import androidx.compose.material3.Text
import com.xmithu16.syncyy.ui.apple.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.domain.FetchError
import com.xmithu16.syncyy.domain.LinkFetch
import com.xmithu16.syncyy.domain.LinkPlatform
import com.xmithu16.syncyy.domain.TrackHit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed interface FetchState {
    data object Idle : FetchState
    /** Progress is null until the server starts sending a file of known size. */
    data class Working(val progress: Float?) : FetchState
    data object Success : FetchState
    data class Failed(val message: String) : FetchState
}

private val MARK_SIZE = 72.dp

/** The popup grows out of [origin] and the tick flies into [target]. */
@Composable
fun LinkFetchOverlay(
    state: FetchState,
    origin: Rect,
    target: Rect,
    hasServer: Boolean,
    youtubeKey: String,
    onFetch: (String, TrackHit?) -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onDone: (success: Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val grow = remember { Animatable(0f) }
    val flight = remember { Animatable(0f) }
    var card by remember { mutableStateOf(Rect.Zero) }
    var root by remember { mutableStateOf(Rect.Zero) }
    var mark by remember { mutableStateOf(Offset.Zero) }
    var flying by remember { mutableStateOf(false) }

    var input by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(LinkPlatform.YOUTUBE) }
    var hits by remember { mutableStateOf<List<TrackHit>>(emptyList()) }
    var searchNote by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        grow.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow))
    }

    fun close() {
        scope.launch {
            grow.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
            onDone(false)
        }
    }
    BackHandler { close() }

    val isLink = LinkFetch.isLink(input)
    val detected = LinkFetch.platformOf(input)

    // Name search, once typing pauses so the free quota lasts
    LaunchedEffect(input, filter, youtubeKey) {
        hits = emptyList()
        searchNote = ""
        val query = input.trim()
        if (isLink || query.length < 3 || youtubeKey.isBlank()) return@LaunchedEffect
        delay(900)
        searchNote = "Searching..."
        try {
            hits = LinkFetch.search(query, filter == LinkPlatform.YT_MUSIC, youtubeKey)
            searchNote = if (hits.isEmpty()) "Nothing found" else ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            searchNote = if (e is FetchError) e.message.orEmpty() else "Can't search. Check your internet."
        }
    }

    // After the tick or the cross has been seen, send it on its way
    LaunchedEffect(state) {
        flying = false
        flight.snapTo(0f)
        when (state) {
            FetchState.Success -> {
                delay(1100)
                flying = true
                flight.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
                onDone(true)
            }
            is FetchState.Failed -> {
                delay(6000)
                flying = true
                flight.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
                onDone(false)
            }
            else -> Unit
        }
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { root = it.boundsInRoot() }) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = grow.value.coerceIn(0f, 1f) * (if (flying) 1f - flight.value else 1f) }
                .background(Color.Black.copy(alpha = 0.55f))
                // Swallows taps so nothing underneath reacts
                .clickable(remember { MutableInteractionSource() }, indication = null) {
                    if (state is FetchState.Idle) close()
                }
        )
        Box(
            Modifier.fillMaxSize().statusBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { card = it.boundsInRoot() }
                    .graphicsLayer {
                        val p = grow.value
                        if (card.width > 0f && origin.width > 0f) {
                            val start = origin.width / card.width
                            scaleX = start + (1f - start) * p
                            scaleY = 0.1f + 0.9f * p
                            translationX = (origin.center.x - card.center.x) * (1f - p)
                            translationY = (origin.center.y - card.center.y) * (1f - p)
                        }
                        alpha = (p * 2f).coerceIn(0f, 1f) * (if (flying) (1f - flight.value * 2f).coerceAtLeast(0f) else 1f)
                    }
                    .clip(RoundedCornerShape(32.dp))
                    .background(colors.surfaceContainerHigh)
                    .clickable(remember { MutableInteractionSource() }, indication = null) {}
                    .animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Link Fetch", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = { close() }) { Icon(Icons.Rounded.Close, "Close") }
                }
                AnimatedContent(
                    targetState = state,
                    contentKey = { it::class },
                    transitionSpec = { fadeIn(tween(250, delayMillis = 100)) togetherWith fadeOut(tween(150)) },
                    label = "fetch"
                ) { shown ->
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when (shown) {
                            FetchState.Idle -> SearchPane(
                                input = input,
                                onInput = { input = it },
                                detected = if (isLink) detected else null,
                                isLink = isLink,
                                filter = filter,
                                onFilter = { filter = it },
                                hits = hits,
                                searchNote = searchNote,
                                hasServer = hasServer,
                                hasYoutubeKey = youtubeKey.isNotBlank(),
                                onFetch = onFetch,
                                onOpenSettings = onOpenSettings
                            )
                            is FetchState.Working -> WorkingPane((state as? FetchState.Working)?.progress)
                            FetchState.Success -> {
                                ResultMark(true, !flying) { mark = it }
                                Text("Got it", style = MaterialTheme.typography.titleMedium)
                            }
                            is FetchState.Failed -> {
                                ResultMark(false, !flying) { mark = it }
                                Text(shown.message, textAlign = TextAlign.Center)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { close() }) { Text("Close") }
                                    Button(onClick = onRetry) { Text("Retry") }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (flying) {
            val half = with(density) { MARK_SIZE.toPx() } / 2f
            val success = state is FetchState.Success
            val end = when {
                !success -> Offset(mark.x, root.bottom + half * 2)
                target.width > 0f -> target.center
                else -> Offset(root.center.x, root.top + half * 3)
            }
            Mark(
                success = success,
                drawn = 1f,
                modifier = Modifier.graphicsLayer {
                    val p = flight.value
                    // A gentle arc on the way to the audio box
                    val arc = if (success) -kotlin.math.sin(p * Math.PI).toFloat() * half * 2 else 0f
                    translationX = mark.x + (end.x - mark.x) * p - root.left - half
                    translationY = mark.y + (end.y - mark.y) * p - root.top - half + arc
                    val size = 1f - 0.65f * p
                    scaleX = size
                    scaleY = size
                    alpha = if (p > 0.85f) (1f - p) / 0.15f else 1f
                }
            )
        }
    }
}

@Composable
private fun SearchPane(
    input: String,
    onInput: (String) -> Unit,
    detected: LinkPlatform?,
    isLink: Boolean,
    filter: LinkPlatform,
    onFilter: (LinkPlatform) -> Unit,
    hits: List<TrackHit>,
    searchNote: String,
    hasServer: Boolean,
    hasYoutubeKey: Boolean,
    onFetch: (String, TrackHit?) -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    fun go(link: String, hit: TrackHit?) {
        keyboard?.hide()
        onFetch(link, hit)
    }
    val ready = hasServer && isLink && detected != null

    OutlinedTextField(
        value = input,
        onValueChange = onInput,
        placeholder = { Text("Paste link or search song...") },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { if (ready) go(LinkFetch.fullLink(input), null) }),
        modifier = Modifier.fillMaxWidth()
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        LinkPlatform.entries.forEach { platform ->
            val searchable = platform != LinkPlatform.SOUNDCLOUD
            val lit = if (isLink) platform == detected else platform == filter
            val shade by animateFloatAsState(if (lit) 1f else 0.3f, tween(300), label = "lit")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !isLink && searchable) { onFilter(platform) }
                    .graphicsLayer {
                        alpha = shade
                        scaleX = 0.92f + 0.12f * shade
                        scaleY = 0.92f + 0.12f * shade
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                val icon = when (platform) {
                    LinkPlatform.YOUTUBE -> Icons.Rounded.PlayArrow
                    LinkPlatform.YT_MUSIC -> Icons.Rounded.MusicNote
                    LinkPlatform.SOUNDCLOUD -> Icons.Rounded.Cloud
                }
                Icon(icon, null, tint = colors.onSurface)
                Text(platform.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    val hint = when {
        !hasServer -> "Add your cobalt server in Settings first."
        isLink && detected == null -> "Only YouTube, YT Music and SoundCloud links work."
        !isLink && input.isNotBlank() && !hasYoutubeKey -> "To search by name, add a YouTube API key in Settings."
        !isLink -> searchNote
        else -> ""
    }
    if (hint.isNotEmpty()) {
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
    }
    if (!hasServer || (!hasYoutubeKey && !isLink && input.isNotBlank())) {
        TextButton(onClick = onOpenSettings) { Text("Open Settings") }
    }

    AnimatedVisibility(visible = !isLink && hits.isNotEmpty()) {
        Column(Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
            hits.forEach { hit ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = hasServer) { go(hit.url, hit) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val image by produceState<android.graphics.Bitmap?>(null, hit.thumbnail) {
                        value = LinkFetch.thumbnail(hit.thumbnail)
                    }
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(colors.surfaceContainerHighest)) {
                        image?.let {
                            Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(hit.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            hit.artist,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(hit.duration, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
        }
    }

    if (isLink) {
        Button(onClick = { go(LinkFetch.fullLink(input), null) }, enabled = ready, modifier = Modifier.fillMaxWidth()) {
            Text("Fetch")
        }
    }
    Text(
        "Only download songs you have the right to use.",
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSurfaceVariant
    )
}

/** Bouncing dots while the server works, then a progress bar. */
@Composable
private fun WorkingPane(progress: Float?) {
    val colors = MaterialTheme.colorScheme
    var downloading by remember { mutableStateOf(false) }
    if (progress != null) downloading = true
    val shownProgress by animateFloatAsState(progress ?: 0f, tween(200), label = "progress")

    AnimatedContent(
        targetState = downloading,
        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
        label = "dots"
    ) { bar ->
        if (bar) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                LinearProgressIndicator(
                    progress = { shownProgress },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).size(10.dp).clip(CircleShape)
                )
                Text("${(shownProgress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
            }
        } else {
            val wave = rememberInfiniteTransition(label = "wave")
            Row(
                Modifier.fillMaxWidth().padding(vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                repeat(3) { index ->
                    val lift by wave.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            tween(420, delayMillis = index * 90, easing = FastOutSlowInEasing), RepeatMode.Reverse
                        ),
                        label = "dot"
                    )
                    Box(
                        Modifier
                            .size(14.dp)
                            .graphicsLayer { translationY = -12.dp.toPx() * lift }
                            .background(colors.primary, CircleShape)
                    )
                }
            }
        }
    }
    Text("Getting your song...", color = colors.onSurfaceVariant)
}

@Composable
private fun ResultMark(success: Boolean, visible: Boolean, onPlaced: (Offset) -> Unit) {
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(success) { drawn.animateTo(1f, tween(650, delayMillis = 150, easing = FastOutSlowInEasing)) }
    Box(Modifier.onGloballyPositioned { onPlaced(it.boundsInRoot().center) }) {
        Mark(success, drawn.value, Modifier.graphicsLayer { alpha = if (visible) 1f else 0f })
    }
}

/** A ring and a tick or cross that draw themselves. */
@Composable
private fun Mark(success: Boolean, drawn: Float, modifier: Modifier = Modifier) {
    val color = if (success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Canvas(modifier.size(MARK_SIZE)) {
        val w = size.width
        val stroke = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
        drawArc(color, -90f, 360f * (drawn * 1.6f).coerceAtMost(1f), false, style = stroke)
        val shape = ((drawn - 0.35f) / 0.65f).coerceIn(0f, 1f)
        val strokes = if (success) {
            listOf(listOf(Offset(0.28f, 0.53f), Offset(0.44f, 0.68f), Offset(0.73f, 0.36f)))
        } else {
            listOf(
                listOf(Offset(0.34f, 0.34f), Offset(0.66f, 0.66f)),
                listOf(Offset(0.66f, 0.34f), Offset(0.34f, 0.66f))
            )
        }
        strokes.forEach { points ->
            val path = Path().apply {
                moveTo(points.first().x * w, points.first().y * w)
                points.drop(1).forEach { lineTo(it.x * w, it.y * w) }
            }
            val measure = PathMeasure().apply { setPath(path, false) }
            val part = Path()
            measure.getSegment(0f, measure.length * shape, part, true)
            if (shape > 0f) drawPath(part, color, style = stroke)
        }
    }
}
