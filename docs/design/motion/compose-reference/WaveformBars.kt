package com.tinggecaiming.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/**
 * 声波律动条。amplitudes 为 0f..1f 振幅列表（可接 Visualizer/播放器实时振幅），
 * 传 null 时用正弦模拟律动（加载/等待状态）。progress 为已播放比例，播过的条变金色。
 */
@Composable
fun WaveformBars(
    modifier: Modifier = Modifier,
    amplitudes: List<Float>? = null,
    progress: Float = 0f,
    barCount: Int = 36,
    phase: Float = 0f
) {
    val animatedProgress by animateFloatAsState(progress, MotionSpec.fast(), label = "waveProgress")
    val bars = remember(amplitudes, phase, barCount) {
        List(barCount) { i ->
            amplitudes?.getOrNull(i)?.coerceIn(0.06f, 1f)
                ?: (0.18f + 0.82f * abs(sin(phase + i * 0.55f)))
        }
    }
    Canvas(modifier.fillMaxWidth().height(72.dp)) {
        val slot = size.width / barCount
        val barW = slot * 0.55f
        bars.forEachIndexed { i, amp ->
            val h = size.height * amp
            val played = i.toFloat() / barCount <= animatedProgress
            drawRoundRect(
                color = if (played) MusicQuizColors.RewardGold else MusicQuizColors.Primary,
                topLeft = Offset(i * slot + (slot - barW) / 2, (size.height - h) / 2),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2, barW / 2)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WaveformBarsPreview() {
    MusicQuizTheme { WaveformBars(progress = 0.4f, phase = 1.2f) }
}
