package com.tinggecaiming.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.tooling.preview.Preview
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(val angle: Float, val speed: Float, val size: Float, val color: Color, val spin: Float)

/**
 * 星星粒子洒落：triggerKey 变化时从中心爆开一轮（答对/结算用）。
 * 纯代码粒子，零图片资源；particleCount 控制密度，减弱动效时传 0 或不调用。
 */
@Composable
fun ConfettiStars(triggerKey: Any, modifier: Modifier = Modifier, particleCount: Int = 42) {
    val progress = remember { Animatable(0f) }
    val particles = remember(triggerKey) {
        val colors = listOf(MusicQuizColors.RewardGold, MusicQuizColors.Primary, MusicQuizColors.WrongPink, Color.White)
        List(particleCount) {
            Particle(
                angle = Random.nextFloat() * 360f,
                speed = 0.45f + Random.nextFloat() * 0.75f,
                size = 7f + Random.nextFloat() * 13f,
                color = colors[it % colors.size],
                spin = Random.nextFloat() * 360f
            )
        }
    }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, MotionSpec.slow())
    }
    val p = progress.value
    if (p <= 0f || p >= 1f) return
    Canvas(modifier.fillMaxSize()) {
        val cx = size.width / 2; val cy = size.height * 0.42f
        val maxR = size.minDimension * 0.52f
        particles.forEach { pt ->
            val rad = Math.toRadians(pt.angle.toDouble())
            val dist = maxR * pt.speed * p
            val x = cx + (dist * cos(rad)).toFloat()
            val y = cy + (dist * sin(rad)).toFloat() + size.height * 0.22f * p * p
            val alpha = 1f - p
            val path = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) pt.size else pt.size * 0.45f
                val a = Math.toRadians((pt.spin * p + i * 36 - 90).toDouble())
                val px = x + (r * cos(a)).toFloat(); val py = y + (r * sin(a)).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, pt.color.copy(alpha = alpha))
            drawCircle(pt.color.copy(alpha = alpha * 0.7f), pt.size * 0.22f, Offset(x, y))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConfettiStarsPreview() {
    MusicQuizTheme { ConfettiStars(triggerKey = 1) }
}
