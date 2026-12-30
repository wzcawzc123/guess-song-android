package com.tinggecaiming.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp

/**
 * 加分飘字：key 变化时重播——上浮、放大、淡出。放在总分/舞台上方叠层使用。
 * 例：ScoreFloatText(text = "+120", triggerKey = questionIndex)
 */
@Composable
fun ScoreFloatText(text: String, triggerKey: Any, modifier: Modifier = Modifier, positive: Boolean = true) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, MotionSpec.slow())
    }
    val p = progress.value
    Text(
        text = text,
        modifier = modifier.graphicsLayer {
            translationY = -90f * p
            alpha = if (p < 0.7f) 1f else 1f - (p - 0.7f) / 0.3f
            scaleX = 0.8f + 0.35f * p
            scaleY = 0.8f + 0.35f * p
        },
        color = if (positive) MusicQuizColors.CorrectGreen else MusicQuizColors.WrongRed,
        fontSize = 30.sp,
        fontWeight = FontWeight.ExtraBold
    )
}

@Preview(showBackground = true)
@Composable
private fun ScoreFloatTextPreview() {
    MusicQuizTheme { ScoreFloatText("+120", triggerKey = 1) }
}
