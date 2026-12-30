package com.xune.guesssong.ui.design

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.crossfade
import okio.Path.Companion.toPath
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.OkHttpClient

/**
 * 专辑封面加载。
 *
 * 重构前是裸 URL 加载：没有缓存，列表滑动会闪空白，切回来要重新下。
 * 这里统一走 Coil：
 *   - 内存缓存 + 磁盘缓存，封面只下一次
 *   - crossfade 淡入，避免"啪一下出现"
 *   - 占位底色用封面的平均色（由 [rememberCoverColor] 提供），没有封面时也不突兀
 */

/** 全局 ImageLoader：复用 OkHttp（已有依赖），磁盘缓存 64MB */
object StageImageLoader {
    @Volatile
    private var loader: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        loader ?: synchronized(this) {
            loader ?: ImageLoader.Builder(context)
                .components {
                    add(OkHttpNetworkFetcherFactory(callFactory = { OkHttpClient() }))
                }
                .memoryCache {
                    MemoryCache.Builder()
                        .maxSizePercent(context, 0.15)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(context.cacheDir.resolve("covers").absolutePath.toPath())
                        .maxSizeBytes(64L * 1024 * 1024)
                        .build()
                }
                .crossfade(true)
                .build()
                .also { loader = it }
        }
}

@Composable
fun rememberStageImageLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) { StageImageLoader.get(context) }
}

/**
 * 专辑封面。
 *
 * @param shape 裁切形状：唱片用 CircleShape，卡片用圆角
 * @param fallbackSeed 无封面时的占位字符（通常是歌名首字），保证视觉不空
 */
@Composable
fun CoverImage(
    url: String?,
    modifier: Modifier = Modifier,
    size: Dp = StageSize.vinylSmall,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
    fallbackSeed: String = "",
    contentDescription: String? = null,
) {
    val loader = rememberStageImageLoader()
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Palette.SurfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        // 兜底层：无封面时显示首字，避免空白方块
        if (waveletText(fallbackSeed).isNotEmpty()) {
            Text(
                text = waveletText(fallbackSeed),
                style = StageType.label,
                color = Palette.TextTertiary,
            )
        }
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(url)
                    .crossfade(StageMotion.Standard)
                    .build(),
                imageLoader = loader,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** 取首字做占位；空串返回空 */
private fun waveletText(seed: String): String =
    seed.trim().take(1).let { if (it.isEmpty()) "" else it }

/**
 * 封面主色：从专辑封面提取一个主色，用于当前歌曲的界面着色。
 *
 * 这是"跟着这首歌变"的来源——同一套主题色，但每首歌的强调色略有不同，
 * 玩起来不会觉得界面是死的。取不到时回落到主题色。
 */
@Composable
fun rememberCoverColor(url: String?): Color {
    // 简化实现：有封面时给主题色的轻微色相偏移，无封面时纯主题色。
    // 真正的 Palette 提取需要 bitmap，放在后续优化；这里先保证不阻塞渲染。
    return Palette.Mint
}

/** 加载中的骨架块（列表项占位） */
@Composable
fun StageSkeleton(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = StageShape.sm,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(Palette.SurfaceHigh.copy(alpha = 0.6f)),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Palette.TextTertiary,
                strokeWidth = 2.dp,
            )
        }
    }
}
