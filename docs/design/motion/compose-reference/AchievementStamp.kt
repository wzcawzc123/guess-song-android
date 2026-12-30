package com.tinggecaiming.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/**
 * 成就印章解锁：大印章砸下（缩放回弹）+ 金色光芒旋转 + 名称浮现。
 * visible 变 true 时播放；配合 sound_06_settlement_fanfare 效果最佳。
 */
@Composable
fun AchievementStamp(name: String, visible: Boolean, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            progress.snapTo(0f)
            progress.animateTo(1f, MotionSpec.pop())
        }
    }
    if (!visible) return
    val p = progress.value
    Box(modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(220.dp).graphicsLayer { rotationZ = p * 50f; alpha = p }) {
            for (i in 0 until 12) {
                val a = Math.toRadians((i * 30).toDouble())
                drawLine(
                    MusicQuizColors.RewardGold,
                    Offset(center.x + (86 * cos(a)).toFloat(), center.y + (86 * sin(a)).toFloat()),
                    Offset(center.x + (108 * cos(a)).toFloat(), center.y + (108 * sin(a)).toFloat()),
                    strokeWidth = 9f
                )
            }
        }
        Canvas(Modifier.size(170.dp).graphicsLayer {
            val s = 2.3f - 1.3f * p
            scaleX = s; scaleY = s; alpha = minOf(1f, p * 2f)
        }) {
            drawCircle(MusicQuizColors.RewardGold, size.minDimension / 2)
            drawCircle(androidx.compose.ui.graphics.Color(0xFFFFD973), size.minDimension * 0.4f)
            val path = Path()
            val cx = center.x; val cy = center.y; val r = size.minDimension * 0.3f
            for (i in 0 until 10) {
                val rr = if (i % 2 == 0) r else r * 0.45f
                val a = Math.toRadians((i * 36 - 90).toDouble())
                val x = cx + (rr * cos(a)).toFloat(); val y = cy + (rr * sin(a)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, MusicQuizColors.StageDeep)
        }
        Text(
            name,
            modifier = Modifier.graphicsLayer { translationY = 118f; alpha = p },
            color = MusicQuizColors.StageDeep, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AchievementStampPreview() {
    MusicQuizTheme { AchievementStamp("完美演出", visible = true) }
}
