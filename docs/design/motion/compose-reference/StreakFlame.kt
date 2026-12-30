package com.tinggecaiming.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 连对火焰：连对越长火焰越大、摆动越快，旁带 ×N 数字。streak<2 时不显示。 */
@Composable
fun StreakFlame(streak: Int, modifier: Modifier = Modifier) {
    if (streak < 2) return
    val transition = rememberInfiniteTransition(label = "flame")
    val sway by transition.animateFloat(
        initialValue = -5f, targetValue = 5f,
        animationSpec = infiniteRepeatable(tween((420 - streak * 18).coerceAtLeast(180)), RepeatMode.Reverse),
        label = "flameSway"
    )
    val grow = 1f + (streak.coerceAtMost(10) - 2) * 0.05f
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(34.dp).graphicsLayer { rotationZ = sway; scaleX = grow; scaleY = grow }) {
            fun flame(w: Float, h: Float, color: androidx.compose.ui.graphics.Color, dy: Float) {
                val cx = size.width / 2; val base = size.height
                val path = Path().apply {
                    moveTo(cx, base - h + dy)
                    cubicTo(cx + w * 0.55f, base - h * 0.55f, cx + w * 0.5f, base - h * 0.2f, cx + w * 0.3f, base)
                    lineTo(cx - w * 0.3f, base)
                    cubicTo(cx - w * 0.5f, base - h * 0.2f, cx - w * 0.55f, base - h * 0.55f, cx, base - h + dy)
                    close()
                }
                drawPath(path, color)
            }
            flame(size.width * 0.9f, size.height * 0.98f, MusicQuizColors.WarnOrange, 0f)
            flame(size.width * 0.52f, size.height * 0.62f, MusicQuizColors.RewardGold, size.height * 0.3f)
        }
        Text("×$streak", color = MusicQuizColors.WarnOrange, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
    }
}

@Preview(showBackground = true)
@Composable
private fun StreakFlamePreview() {
    MusicQuizTheme { StreakFlame(streak = 5) }
}
