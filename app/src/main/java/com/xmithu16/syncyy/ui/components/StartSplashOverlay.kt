package com.xmithu16.syncyy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.xmithu16.syncyy.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StartSplashOverlay(
    onFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.72f) }
    val flyProgress = remember { Animatable(0f) }
    val bgAlpha = remember { Animatable(1f) }

    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val targetX = with(density) { (-(config.screenWidthDp / 2f) + 74f).dp.toPx() }
    val targetY = with(density) { (-(config.screenHeightDp / 2f) + 56f).dp.toPx() }

    LaunchedEffect(Unit) {
        // Phase 1: Fade in + zoom in center
        launch { logoAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
        logoScale.animateTo(1.06f, tween(420, easing = FastOutSlowInEasing))
        delay(220L)

        // Phase 2: Fly to header position & slowly fade black background
        launch { flyProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
        launch { logoScale.animateTo(0.32f, tween(520, easing = FastOutSlowInEasing)) }
        launch { bgAlpha.animateTo(0f, tween(580, easing = FastOutSlowInEasing)) }
        delay(600L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = bgAlpha.value)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.syncyy_logo),
            contentDescription = "Syncyy Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(112.dp)
                .graphicsLayer {
                    alpha = logoAlpha.value * (1f - flyProgress.value * 0.15f)
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    translationX = targetX * flyProgress.value
                    translationY = targetY * flyProgress.value
                }
                .clip(RoundedCornerShape(28.dp))
        )
    }
}
