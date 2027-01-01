package com.xune.guesssong.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.kit.SharedStageBackdrop
import com.xune.guesssong.ui.kit.VinylDisc
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.cos
import kotlin.math.sin

/**
 * 备题过场 · 字与线版本（与首页共享同一舞台背景，切进来背景不动）：
 * - 斜置精修黑胶缓慢旋转 + 底部细声波线（无 A/B/?/D 卡片、无金色块）；
 * - 浅字重状态文案 + 细线进度（带 x / N 时走真实进度，否则短光往返流动）。
 */
@Composable
fun PrepStage(text: String) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enterFadeIn(enter) }

    val loop = rememberInfiniteTransition(label = "prepStage")
    val angle by loop.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4800, easing = LinearEasing)),
        label = "prepVinylAngle",
    )
    val wave by loop.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "prepWave",
    )
    val sweep by loop.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "prepSweep",
    )

    val progressMatch = Regex("""(\d+)\s*/\s*(\d+)""").find(text)
    val realProgress = progressMatch?.let { m ->
        val cur = m.groupValues[1].toFloatOrNull() ?: 0f
        val total = m.groupValues[2].toFloatOrNull() ?: 0f
        if (total > 0f) (cur / total).coerceIn(0.04f, 1f) else null
    }

    Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = enter.value }) {
        SharedStageBackdrop()

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            VinylDisc(angle = angle, size = 200.dp, tiltDeg = 20f, labelColor = Brand.MintBright)

            Spacer(Modifier.height(30.dp))

            // 细声波：22 根 1.5dp 短竖线随相位轻轻起伏，去掉一切方块装饰
            Canvas(Modifier.width(150.dp).height(22.dp)) {
                val bars = 23
                val gap = size.width / (bars - 1)
                for (i in 0 until bars) {
                    val x = i * gap
                    val centerFactor = sin((i.toFloat() / (bars - 1) * Math.PI)).toFloat()
                    val amp = (0.55f + 0.45f * sin(wave - i * 0.38f).let { (it + 1f) / 2f }) * centerFactor
                    val half = (2.2f + 8f * amp) * density
                    drawLine(
                        color = Brand.MintBright.copy(alpha = 0.35f + 0.55f * centerFactor),
                        start = Offset(x, size.height / 2f - half),
                        end = Offset(x, size.height / 2f + half),
                        strokeWidth = 1.6f * density,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    )
                }
            }

            Spacer(Modifier.height(34.dp))

            Text(
                text = text.ifEmpty { "正在备题…" },
                fontSize = 20.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 2.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "正在精选曲目与音源，马上开场",
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0x80FFFFFF),
            )

            Spacer(Modifier.height(22.dp))

            // 细线进度轨：有真实比例走真实进度，否则一段薄荷短光往返流动
            Box(
                Modifier
                    .width(160.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x1AFFFFFF)),
            ) {
                if (realProgress != null) {
                    Box(
                        Modifier
                            .fillMaxWidth(realProgress)
                            .height(2.dp)
                            .background(Brand.MintBright),
                    )
                } else {
                    Canvas(Modifier.fillMaxSize()) {
                        val segW = size.width * 0.32f
                        val x = -segW + (size.width + segW * 2) * sweep
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Brand.MintBright, Color.Transparent),
                                startX = x,
                                endX = x + segW,
                            ),
                            start = Offset(x, size.height / 2f),
                            end = Offset(x + segW, size.height / 2f),
                            strokeWidth = size.height,
                        )
                    }
                }
            }
        }
    }
}

private suspend fun enterFadeIn(anim: Animatable<Float, *>) {
    anim.animateTo(1f, tween(260))
}
