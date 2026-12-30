package com.tinggecaiming.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

/**
 * 环形倒计时：与唱片同心叠放。剩 8 秒变橙、剩 5 秒变红并脉冲放大数字。
 * secondsLeft 由调用方每帧/每 100ms 更新。
 */
@Composable
fun CountdownRing(
    secondsLeft: Float,
    totalSeconds: Float = 30f,
    modifier: Modifier = Modifier,
    size: Dp = 320.dp,
    strokeWidth: Dp = 10.dp
) {
    val fraction = (secondsLeft / totalSeconds).coerceIn(0f, 1f)
    val color = when {
        secondsLeft <= 5f -> MusicQuizColors.WrongRed
        secondsLeft <= 8f -> MusicQuizColors.WarnOrange
        else -> MusicQuizColors.Primary
    }
    val pulse by animateFloatAsState(if (secondsLeft <= 5f) 1.18f else 1f, MotionSpec.pop(), label = "pulse")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val sw = strokeWidth.toPx()
            drawArc(
                color = MusicQuizColors.Masked, startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(sw / 2, sw / 2), size = Size(this.size.width - sw, this.size.height - sw),
                style = Stroke(sw, cap = StrokeCap.Round)
            )
            drawArc(
                color = color, startAngle = -90f, sweepAngle = 360f * fraction, useCenter = false,
                topLeft = Offset(sw / 2, sw / 2), size = Size(this.size.width - sw, this.size.height - sw),
                style = Stroke(sw, cap = StrokeCap.Round)
            )
        }
        Text(
            text = ceil(secondsLeft).toInt().toString(),
            fontSize = (34 * pulse).sp, fontWeight = FontWeight.ExtraBold, color = color
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CountdownRingPreview() {
    MusicQuizTheme { CountdownRing(secondsLeft = 7f) }
}
