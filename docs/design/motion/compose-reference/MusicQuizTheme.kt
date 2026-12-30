package com.tinggecaiming.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 设计令牌：与高清资源包 colors.xml / design-tokens.json 同源。 */
object MusicQuizColors {
    val Primary = Color(0xFF1AC3A6)       // 薄荷绿主色
    val PrimaryDark = Color(0xFF0E9C84)
    val StageDeep = Color(0xFF095F6C)     // 深青舞台
    val StageDarker = Color(0xFF06333B)
    val RewardGold = Color(0xFFF5B93F)
    val WrongPink = Color(0xFFEB8694)
    val WrongRed = Color(0xFFEF5A5A)
    val WarnOrange = Color(0xFFFF9F43)
    val CorrectGreen = Color(0xFF35D07F)
    val Background = Color(0xFFF0FCF9)
    val Surface = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF123B40)
    val TextSecondary = Color(0xFF5E7E83)
    val Masked = Color(0xFFD9F2EC)
}

object MusicQuizRadius {
    val Small = 12.dp
    val Medium = 20.dp
    val Large = 28.dp
    val Pill = 999.dp
}

private val LightScheme = lightColorScheme(
    primary = MusicQuizColors.Primary,
    onPrimary = Color.White,
    secondary = MusicQuizColors.RewardGold,
    background = MusicQuizColors.Background,
    surface = MusicQuizColors.Surface,
    onBackground = MusicQuizColors.TextPrimary,
    onSurface = MusicQuizColors.TextPrimary,
    error = MusicQuizColors.WrongRed
)

private val QuizTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 15.sp)
)

private val QuizShapes = Shapes(
    small = RoundedCornerShape(MusicQuizRadius.Small),
    medium = RoundedCornerShape(MusicQuizRadius.Medium),
    large = RoundedCornerShape(MusicQuizRadius.Large)
)

@Composable
fun MusicQuizTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightScheme, typography = QuizTypography, shapes = QuizShapes, content = content)
}
