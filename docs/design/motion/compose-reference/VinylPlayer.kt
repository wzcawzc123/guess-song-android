package com.tinggecaiming.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap

/**
 * 黑胶唱片：播放时匀速旋转，暂停时速度缓停（用 speed 因子逼近目标值），
 * 封面贴中心，答后翻成封面由调用方切换 cover。
 */
@Composable
fun VinylPlayer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 280.dp,
    cover: Bitmap? = null
) {
    val speed by animateFloatAsState(if (isPlaying) 1f else 0f, tween(900), label = "vinylSpeed")
    val transition = rememberInfiniteTransition(label = "vinyl")
    val rotation by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "vinylRotation"
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size).graphicsLayer { rotationZ = rotation * speed }) {
            val r = this.size.minDimension / 2f
            drawCircle(Color(0xFF14262B), r)
            for (i in 1..6) {
                drawCircle(Color.White.copy(alpha = 0.10f), r * (1f - i * 0.11f), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
            }
            drawCircle(MusicQuizColors.RewardGold, 10f, Offset(center.x + r * 0.68f, center.y - r * 0.5f))
        }
        if (cover != null) {
            Image(
                bitmap = cover.asImageBitmap(), contentDescription = "歌曲封面",
                modifier = Modifier.size(size * 0.52f).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(Modifier.size(size * 0.34f).clip(CircleShape).background(MusicQuizColors.Primary))
            Box(Modifier.size(18.dp).clip(CircleShape).background(Color.White))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VinylPlayerPreview() {
    MusicQuizTheme { VinylPlayer(isPlaying = true) }
}
