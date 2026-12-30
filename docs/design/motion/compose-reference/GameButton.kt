package com.tinggecaiming.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class GameButtonStyle { Primary, Gold, Ghost }

/** 渐变胶囊按钮：按下缩放 + 涟漪，文字由代码绘制（不要烘焙在图里）。 */
@Composable
fun GameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GameButtonStyle = GameButtonStyle.Primary,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, MotionSpec.fast(), label = "btnScale")
    val brush = when (style) {
        GameButtonStyle.Primary -> Brush.horizontalGradient(listOf(MusicQuizColors.Primary, MusicQuizColors.PrimaryDark))
        GameButtonStyle.Gold -> Brush.horizontalGradient(listOf(Color(0xFFFFD166), MusicQuizColors.RewardGold))
        GameButtonStyle.Ghost -> Brush.horizontalGradient(listOf(Color.White, MusicQuizColors.Masked))
    }
    val textColor = if (style == GameButtonStyle.Ghost) MusicQuizColors.StageDeep else Color.White
    Box(
        modifier = modifier
            .scale(scale)
            .shadow(if (pressed) 2.dp else 8.dp, RoundedCornerShape(MusicQuizRadius.Pill))
            .clip(RoundedCornerShape(MusicQuizRadius.Pill))
            .background(if (enabled) brush else Brush.horizontalGradient(listOf(Color.LightGray, Color.Gray)))
            .clickable(interactionSource = interaction, indication = ripple(color = Color.White), enabled = enabled) { onClick() }
            .padding(horizontal = 36.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = textColor, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Preview(showBackground = true)
@Composable
private fun GameButtonPreview() {
    MusicQuizTheme { GameButton("开始挑战", onClick = {}) }
}
