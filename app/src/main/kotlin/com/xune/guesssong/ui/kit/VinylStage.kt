package com.xune.guesssong.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xune.guesssong.R
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.design.LiveWaveform
import com.xune.guesssong.ui.design.RingProgress
import com.xune.guesssong.ui.design.rememberBreath

/**
 * 代码绘制的黑胶唱片（首页与答题页共用）。
 *
 * 不用图片素材：唱片是本作最核心的视觉符号，代码画可以精确控制
 * 纹路密度、高光扇形和中心标签配色，转起来才有「在转」的实感。
 */
/**
 * 精修黑胶：像真碟片，而不是「圆图标」。
 *
 * 细节：曲目分隔槽（打破靶心感）、局部受光的外沿镜面弧（非均匀描边）、
 * 金属轴环倒角、盘面多层镜面反光扇形。
 */
@Composable
fun VinylDisc(
    angle: Float,
    size: Dp,
    modifier: Modifier = Modifier,
    labelColor: Color = Brand.Mint,
    tiltDeg: Float = 20f,
    coverUrl: String? = null,
) {
    val squash = kotlin.math.cos(Math.toRadians(tiltDeg.toDouble())).toFloat().coerceIn(0.45f, 1f)
    val coverBitmap = if (!coverUrl.isNullOrBlank()) rememberVinylCover(coverUrl, (size.value * 0.58f).toInt().coerceAtLeast(8)) else null
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (tiltDeg > 0.5f) {
            val px = with(androidx.compose.ui.platform.LocalDensity.current) { size.toPx() }
            val drift = (kotlin.math.sin(Math.toRadians(angle.toDouble())) * px * 0.010f).toFloat()
            Canvas(Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height * squash
                drawOval(
                    brush = Brush.radialGradient(
                        listOf(Color.Black.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(w * 0.5f + drift, h * 0.82f),
                        radius = w * 0.5f,
                    ),
                    topLeft = Offset(w * 0.06f + drift, (this.size.height - h) / 2f + h * 0.26f),
                    size = Size(w * 0.88f, h * 0.8f),
                )
            }
            Canvas(
                Modifier.size(size).graphicsLayer {
                    scaleY = squash
                    translationY = px * 0.026f
                },
            ) {
                drawCircle(Color(0xFF050B10), this.size.minDimension / 2f, center)
            }
        }
        Canvas(
            modifier.size(size).graphicsLayer {
                rotationZ = angle
                scaleY = squash
            },
        ) {
            val r = this.size.minDimension / 2f
            val c = center
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF283E48), Color(0xFF15262E), Color(0xFF0B161D)),
                    center = Offset(c.x * 1.06f, c.y * 0.88f),
                    radius = r * 1.18f,
                ),
                radius = r,
                center = c,
            )
            // 同心纹：整圈均匀细环（用透明度表达明暗，不画粗细不一的重环）
            var ring = r * 0.945f
            var i = 0
            while (ring > r * 0.345f) {
                drawCircle(
                    color = Color.White.copy(alpha = if (i % 2 == 0) 0.034f else 0.018f),
                    radius = ring,
                    center = c,
                    style = Stroke(1.2f),
                )
                ring -= r * 0.011f
                i++
            }
            // 两道曲目分隔槽：固定半径的极细暗环（1.8px，克制不突兀）
            drawCircle(Color(0xFF07131A), r * 0.655f, c, style = Stroke(2.4f))
            drawCircle(Color(0xFF07131A), r * 0.478f, c, style = Stroke(2.4f))
            // 镜面反光扇形（两组，随盘旋转）
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.095f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.White.copy(alpha = 0.055f),
                        Color.Transparent,
                    ),
                    center = c,
                ),
                startAngle = 0f, sweepAngle = 360f, useCenter = true,
            )
            // 外沿局部受光：只在一段弧上有冷光，其余是暗边（不再整圈均匀描边）
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        Color.Transparent,
                        Color(0xFFA6F2E6).copy(alpha = 0.55f),
                        Color.Transparent,
                        Color.Transparent,
                        Color(0xFF7FE8D8).copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    center = c,
                ),
                startAngle = 18f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.978f, c.y - r * 0.978f),
                size = Size(r * 1.956f, r * 1.956f),
                style = Stroke(r * 0.011f, cap = StrokeCap.Round),
            )
            // 极细盘沿暗边
            drawCircle(Color(0xFF050C11), r * 0.994f, c, style = Stroke(r * 0.008f))

            // 标签：暗金绿底 + 主色面 + 柔光弧（标签也有体积）
            if (!coverUrl.isNullOrBlank()) {
                drawCircle(Color(0xFF101E25), r * 0.35f, c)
                val bmp = coverBitmap
                if (bmp != null) {
                    val diam = r * 1.42f
                    val path = Path().apply {
                        addOval(androidx.compose.ui.geometry.Rect(center = c, radius = r * 0.35f))
                    }
                    clipPath(path) {
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset((c.x - diam / 2f).roundToInt(), (c.y - diam / 2f).roundToInt()),
                            dstSize = IntSize(diam.roundToInt(), diam.roundToInt()),
                        )
                    }
                    drawCircle(Color.Black.copy(alpha = 0.14f), r * 0.35f, c)
                    drawCircle(Brand.MintDeep.copy(alpha = 0.55f), r * 0.352f, c, style = Stroke(r * 0.012f))
                }
            } else {
                drawCircle(Brand.MintDeep, r * 0.355f, c)
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(labelColor, Brand.Mint.copy(alpha = 0.88f), Brand.MintDeep.copy(alpha = 0.9f)),
                        start = Offset(c.x - r * 0.3f, c.y - r * 0.3f),
                        end = Offset(c.x + r * 0.3f, c.y + r * 0.3f),
                    ),
                    radius = r * 0.30f,
                    center = c,
                )
                drawArc(
                    color = Brand.MintBright.copy(alpha = 0.28f),
                    startAngle = -140f, sweepAngle = 120f, useCenter = false,
                    topLeft = Offset(c.x - r * 0.29f, c.y - r * 0.29f),
                    size = Size(r * 0.58f, r * 0.58f),
                    style = Stroke(r * 0.016f, cap = StrokeCap.Round),
                )
            }
            // 中心金属轴环（无论封面或纯色标签都居中显示）
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(Color(0xFF9FBEC8), Color(0xFF3B5864), Color(0xFFB8D6DF), Color(0xFF2A444E), Color(0xFF9FBEC8)),
                    center = c,
                ),
                radius = r * 0.065f,
                center = c,
            )
            drawCircle(Color(0xFF0A161C), r * 0.042f, c)
        }
    }
}

private val vinylCoverCache = java.util.concurrent.ConcurrentHashMap<String, android.graphics.Bitmap>()

@Composable
private fun rememberVinylCover(coverUrl: String, px: Int): androidx.compose.ui.graphics.ImageBitmap? {
    val bitmap by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = coverUrl,
        key2 = px,
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val key = "${coverUrl}_$px"
            val hit = vinylCoverCache[key]
            if (hit != null) return@withContext hit.asImageBitmap()
            runCatching {
                val raw = com.xune.guesssong.ui.CoverLoader.load(coverUrl) ?: return@runCatching null
                val scaled = android.graphics.Bitmap.createScaledBitmap(raw, px * 2, px * 2, true)
                vinylCoverCache[key] = scaled
                scaled.asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmap
}
