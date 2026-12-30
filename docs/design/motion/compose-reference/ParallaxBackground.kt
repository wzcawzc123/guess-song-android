package com.tinggecaiming.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import android.graphics.Bitmap

/**
 * 背景视差三层：远景静止、中景慢漂、前景快漂（配合 03_layered_assets 的
 * parallax_01_far_sky / mid_city / front_clouds_notes 三张分层图）。
 * driftDp 为前景最大漂移量；减弱动效时传 0。
 */
@Composable
fun ParallaxBackground(
    farLayer: Bitmap,
    midLayer: Bitmap,
    frontLayer: Bitmap,
    modifier: Modifier = Modifier,
    driftDp: Float = 18f,
    content: @Composable () -> Unit = {}
) {
    val transition = rememberInfiniteTransition(label = "parallax")
    val drift by transition.animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "parallaxDrift"
    )
    Box(modifier.fillMaxSize()) {
        Image(farLayer.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Image(
            midLayer.asImageBitmap(), null,
            Modifier.fillMaxSize().graphicsLayer { translationX = drift * driftDp * 0.45f },
            contentScale = ContentScale.Crop
        )
        Image(
            frontLayer.asImageBitmap(), null,
            Modifier.fillMaxSize().graphicsLayer { translationX = drift * driftDp },
            contentScale = ContentScale.Crop
        )
        content()
    }
}
