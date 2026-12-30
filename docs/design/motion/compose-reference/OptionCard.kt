package com.tinggecaiming.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class OptionState { Masked, Shown, Correct, Wrong, Eliminated }

/**
 * 选项卡五态：遮挡（雾面声波占位）/ 显示 / 答对 / 答错 / 50:50 排除。
 * Masked -> Shown 时做翻牌动画（绕 X 轴翻转）。
 */
@Composable
fun OptionCard(
    letter: String,
    title: String,
    state: OptionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flip by animateFloatAsState(if (state == OptionState.Masked) 0f else 360f, MotionSpec.slow(), label = "flip")
    val bg = when (state) {
        OptionState.Masked -> MusicQuizColors.Masked
        OptionState.Shown -> Color.White
        OptionState.Correct -> Color(0xFFD9F7E8)
        OptionState.Wrong -> Color(0xFFFFE3E6)
        OptionState.Eliminated -> Color(0xFFF0F0F0)
    }
    val borderColor = when (state) {
        OptionState.Correct -> MusicQuizColors.CorrectGreen
        OptionState.Wrong -> MusicQuizColors.WrongRed
        OptionState.Masked -> MusicQuizColors.Primary.copy(alpha = 0.35f)
        else -> MusicQuizColors.Primary.copy(alpha = 0.18f)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .graphicsLayer { rotationX = flip; cameraDistance = 14f * density }
            .alpha(if (state == OptionState.Eliminated) 0.45f else 1f)
            .clip(RoundedCornerShape(MusicQuizRadius.Medium))
            .background(bg)
            .border(2.dp, borderColor, RoundedCornerShape(MusicQuizRadius.Medium))
            .clickable(enabled = state == OptionState.Shown) { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(MusicQuizColors.Primary),
            contentAlignment = Alignment.Center
        ) { Text(letter, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp) }
        Text(
            text = when (state) {
                OptionState.Masked -> "♪ ♪ ♪ ♪ ♪"
                OptionState.Eliminated -> "已排除"
                else -> title
            },
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MusicQuizColors.TextPrimary
        )
        Box(Modifier.weight(1f))
        when (state) {
            OptionState.Correct -> Text("✓", color = MusicQuizColors.CorrectGreen, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            OptionState.Wrong -> Text("✕", color = MusicQuizColors.WrongRed, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            else -> {}
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OptionCardPreview() {
    MusicQuizTheme { OptionCard("A", "夜空中最亮的星", OptionState.Correct, onClick = {}) }
}
