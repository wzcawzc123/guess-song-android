package com.xune.guesssong.ui.kit

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.xune.guesssong.ui.CoverLoader
import com.xune.guesssong.ui.design.Brand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 舞台底景：封面大图 + 重模糊 + 夜色压暗 + 极淡星点。 */
@Composable
fun SharedStageBackdrop(cover: ImageBitmap? = null, coverUrl: String? = null) {
    val effectiveUrl = coverUrl.orEmpty()
    val remoteCover by produceState<ImageBitmap?>(initialValue = null, effectiveUrl) {
        if (effectiveUrl.isBlank()) return@produceState
        value = withContext(Dispatchers.IO) { runCatching { CoverLoader.load(effectiveUrl)?.asImageBitmap() }.getOrNull() }
    }
    val cover = cover ?: remoteCover
    Box(Modifier.fillMaxSize()) {
        // 底色：夜幕
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xFF091B24),
                        0.5f to Color(0xFF08151D),
                        1f to Color(0xFF050B10),
                    ),
                ),
        )
        // 封面模糊层：放大到 1.35x 防模糊边缘露黑
        if (cover != null) {
            Image(
                bitmap = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { scaleX = 1.35f; scaleY = 1.35f }
                    .blur(46.dp)
                    .graphicsLayer { alpha = 0.26f },
            )
        }
        // 压暗遮罩：让文字清晰浮在上面，同时保留封面的一点色调
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xB3061118),
                        0.45f to Color(0x6B091B24),
                        1f to Color(0xF0050B10),
                    ),
                ),
        )
        // 同色系柔光层（深青/薄荷，极低透明度但具层次）：让顶/底磨砂模糊带能糊出光影层次，而非糊纯色
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.55f },
        ) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Brand.Mint.copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(w * 0.82f, h * 0.18f),
                    radius = w * 0.55f,
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.82f, h * 0.18f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF164E5E).copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.15f, h * 0.62f),
                    radius = w * 0.65f,
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.15f, h * 0.62f),
            )
        }
        AmbientStageMotion()
    }
}


/** 本地曲库缓存里找一张封面 URL（只读文件，命中 CoverLoader 内存缓存则零网络）。 */
@Composable
fun cachedStageCoverUrl(): String {
    val context = androidx.compose.ui.platform.LocalContext.current
    val url by produceState<String?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val f = java.io.File(context.filesDir, "pool_cache.json")
                if (!f.exists()) return@runCatching ""
                val m = Regex("\"coverUrl\":\"([^\"]+)\"").find(f.readText())
                m?.groupValues?.getOrNull(1)?.replace("\\u0026", "&") ?: ""
            }.getOrDefault("")
        }
    }
    return url ?: ""
}

/** 舞台动态背景：呼吸极光 + 声波光带 + 上升星尘（低透明度，不抢黑胶）。 */
@Composable
internal fun AmbientStageMotion(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "ambient")
    val breath by infinite.animateFloat(
        initialValue = 0.85f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Reverse),
        label = "auraBreath",
    )
    val flow by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing)),
        label = "waveFlow",
    )
    val rise by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "dustRise",
    )

    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val r = w * 0.55f * breath
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Brand.Mint.copy(alpha = 0.13f), Brand.Mint.copy(alpha = 0.04f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.42f),
                radius = r,
            ),
            radius = r,
            center = Offset(w * 0.5f, h * 0.42f),
        )
        listOf(0.62f to 0.07f, 0.74f to 0.05f).forEachIndexed { idx, pair ->
            val yFrac = pair.first
            val alpha = pair.second
            val p = Path().apply {
                val yBase = h * yFrac
                moveTo(0f, yBase)
                for (x in 0..12) {
                    val fx = x / 12f
                    val y = yBase + kotlin.math.sin(fx * 5.2f + flow * 6.283f + idx * 2f).toFloat() * h * 0.018f
                    lineTo(fx * w, y)
                }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                p,
                Brush.verticalGradient(
                    listOf(Brand.Mint.copy(alpha = alpha), Color.Transparent),
                    startY = h * (yFrac - 0.02f), endY = h * (yFrac + 0.14f),
                ),
            )
        }
        repeat(14) { i ->
            val seedX = ((i * 37 + 11) % 100) / 100f
            val speed = 0.6f + (i % 3) * 0.25f
            val y = h - (((rise * speed + i * 0.07f) % 1f) * h * 1.05f)
            val sway = kotlin.math.sin(rise * 12f + i * 1.3f).toFloat() * w * 0.02f
            val x = w * seedX + sway
            val fade = kotlin.math.sin((1f - (y / h)).coerceIn(0f, 1f) * 3.14f).toFloat()
            drawCircle(
                color = Brand.MintBright.copy(alpha = 0.22f * fade),
                radius = (1.6f + (i % 3) * 0.8f).dp.toPx(),
                center = Offset(x, y),
            )
        }
    }
}