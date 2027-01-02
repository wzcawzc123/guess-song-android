package com.xune.guesssong.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.BattleSession
import com.xune.guesssong.R
import com.xune.guesssong.ui.design.Brand
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** 一个对战表情：服务端只认 key，展示靠本地资源 */
data class ReactionSpec(val key: String, val label: String, val res: Int)

/** 8 个年轻化情绪词（全部两字，点位整齐） */
val BATTLE_REACTIONS = listOf(
    ReactionSpec("niua", "牛啊", R.drawable.emoji_niua),
    ReactionSpec("jile", "寄了", R.drawable.emoji_jile),
    ReactionSpec("wenle", "稳了", R.drawable.emoji_wenle),
    ReactionSpec("laowo", "捞我", R.drawable.emoji_laowo),
    ReactionSpec("mansi", "慢死", R.drawable.emoji_mansi),
    ReactionSpec("miaole", "秒了", R.drawable.emoji_miaole),
    ReactionSpec("pofang", "破防", R.drawable.emoji_pofang),
    ReactionSpec("male", "麻了", R.drawable.emoji_male),
)

fun reactionResOf(kind: String): Int =
    BATTLE_REACTIONS.firstOrNull { it.key == kind }?.res ?: R.drawable.emoji_niua

/** 线描笑眼图标：两条上弯弧 + 一条嘴弧，和「字与线」同语言 */
@Composable
fun SmileyGlyph(color: Color = Brand.MintBright, enabled: Boolean = true, size: Int = 22) {
    val alpha = if (enabled) 1f else 0.35f
    Canvas(Modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        val c = color.copy(alpha = alpha)
        // 左眼、右眼：上弯的短弧
        drawArc(
            color = c, startAngle = 200f, sweepAngle = 140f, useCenter = false, style = stroke,
            topLeft = Offset(w * 0.10f, h * 0.22f), size = androidx.compose.ui.geometry.Size(w * 0.26f, h * 0.22f),
        )
        drawArc(
            color = c, startAngle = 200f, sweepAngle = 140f, useCenter = false, style = stroke,
            topLeft = Offset(w * 0.62f, h * 0.22f), size = androidx.compose.ui.geometry.Size(w * 0.26f, h * 0.22f),
        )
        // 嘴：下弯弧
        drawArc(
            color = c, startAngle = 20f, sweepAngle = 140f, useCenter = false, style = stroke,
            topLeft = Offset(w * 0.26f, h * 0.46f), size = androidx.compose.ui.geometry.Size(w * 0.48f, h * 0.30f),
        )
    }
}

/**
 * 表情坞：底部一个笑眼按钮，点开沿半圆展开 8 枚表情，再点收起。
 *
 * @param left 本题剩余次数（0 时按钮置灰，仍可展开查看）
 * @param visible 对局阶段是否显示（大厅/结算不显示）
 */
@Composable
fun ReactionDock(
    expanded: Boolean,
    onToggle: () -> Unit,
    left: Int,
    visible: Boolean,
    onSend: (String) -> Unit,
) {
    if (!visible) return
    val density = LocalDensity.current
    val radius = 108.dp
    val itemSize = 42.dp
    val progress = remember { Animatable(0f) }
    LaunchedEffect(expanded) {
        progress.animateTo(if (expanded) 1f else 0f, tween(if (expanded) 220 else 140, easing = LinearEasing))
    }
    val p = progress.value

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val cx = wPx / 2f
        // 按钮贴近底部：保证半圆展开后不会压到上面的选项区
        val cy = hPx - with(density) { 96.dp.toPx() }

        // 展开的表情：180° → 0° 的上半圆（从左水平扫到右水平）
        BATTLE_REACTIONS.forEachIndexed { index, spec ->
            val start = index / BATTLE_REACTIONS.size.toFloat()
            val itemP = ((p - start * 0.45f) / 0.55f).coerceIn(0f, 1f)
            if (itemP <= 0.01f) return@forEachIndexed
            val angle = Math.toRadians((180.0 - index * (180.0 / (BATTLE_REACTIONS.size - 1))))
            val r = with(density) { (radius * itemP).toPx() }
            val x = cx + cos(angle).toFloat() * r
            val y = cy - sin(angle).toFloat() * r
            val sz = with(density) { itemSize.toPx() }
            Box(
                modifier = Modifier
                    .offset { IntOffset((x - sz / 2).toInt(), (y - sz / 2).toInt()) }
                    .size(itemSize)
                    .scale(0.6f + 0.4f * itemP)
                    .graphicsLayer { alpha = itemP }
                    .clip(CircleShape)
                    .background(Color(0xF21A2A31))
                    .border(1.dp, Color(0x33FFFFFF), CircleShape)
                    .stageClickable(scaleTo = 0.92f) {
                        if (left > 0) onSend(spec.key)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(spec.res),
                    contentDescription = spec.label,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // 按钮本体
        Box(
            modifier = Modifier
                .offset { IntOffset((cx - with(density) { 26.dp.toPx() }).toInt(), (cy - with(density) { 26.dp.toPx() }).toInt()) }
                .size(52.dp)
                .graphicsLayer { alpha = if (expanded) 0.55f else 1f }
                .clip(CircleShape)
                .background(Color(0xA6121E24))
                .border(1.dp, if (expanded) Brand.Mint.copy(alpha = 0.6f) else Color(0x26FFFFFF), CircleShape)
                .stageClickable(scaleTo = 0.94f) { onToggle() },
            contentAlignment = Alignment.Center,
        ) {
            SmileyGlyph(enabled = left > 0)
        }

        // 剩余次数：按钮下方 5 个小点
        Box(Modifier.offset { IntOffset((cx - with(density) { 26.dp.toPx() }).toInt(), (cy + with(density) { 34.dp.toPx() }).toInt()) }) {
            Row {
                repeat(5) { i ->
                    Box(
                        Modifier
                            .size(4.dp)
                            .padding(0.5.dp)
                            .clip(CircleShape)
                            .background(if (i < left) Brand.Mint.copy(alpha = 0.85f) else Color(0x33FFFFFF)),
                    )
                }
            }
        }
    }
}

/**
 * 表情飞行层：我方发出时从「头像与唱片的中间」弹入，再沿抛物弧命中对方头像。
 * 对手发来的反向播放。坐标用根视图坐标，调用方需传入三个锚点。
 */
@Composable
fun ReactionFlightLayer(
    events: List<BattleSession.ReactionFx>,
    myAvatar: Offset,
    oppAvatar: Offset,
    vinylCenter: Offset,
    onDone: (Long) -> Unit,
) {
    if (events.isEmpty()) return
    Box(Modifier.fillMaxSize()) {
        events.forEach { ev ->
            key(ev.key) {
                ReactionFlight(ev, myAvatar, oppAvatar, vinylCenter) { onDone(ev.key) }
            }
        }
    }
}

@Composable
private fun ReactionFlight(
    ev: BattleSession.ReactionFx,
    myAvatar: Offset,
    oppAvatar: Offset,
    vinylCenter: Offset,
    onDone: () -> Unit,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        anim.animateTo(1f, tween(1500, easing = LinearEasing))
        onDone()
    }
    val t = anim.value
    if (myAvatar == Offset.Zero || oppAvatar == Offset.Zero) return

    // 起点 / 终点：自己发出 → 头像与唱片中间弹入 → 飞向对手；对手发来 → 反向
    val start = if (ev.mine) myAvatar else oppAvatar
    val mid = if (ev.mine) Offset((myAvatar.x + vinylCenter.x) / 2f, (myAvatar.y + vinylCenter.y) / 2f)
    else Offset((oppAvatar.x + vinylCenter.x) / 2f, (oppAvatar.y + vinylCenter.y) / 2f)
    val end = if (ev.mine) oppAvatar else myAvatar

    var pos = mid
    var scale = 1f
    var alpha = 1f
    var ringProgress = -1f

    when {
        t < 0.12f -> {
            pos = start
            val k = t / 0.12f
            scale = 0.5f + 0.65f * k
            alpha = k
        }
        t < 0.24f -> {
            pos = mid
            val k = (t - 0.12f) / 0.12f
            scale = 1.15f - 0.15f * k
        }
        t < 0.78f -> {
            val k = (t - 0.24f) / 0.54f
            val control = Offset((mid.x + end.x) / 2f, minOf(mid.y, end.y) - 260f)
            pos = quadratic(mid, control, end, k)
            scale = 1f - 0.08f * k
        }
        else -> {
            pos = end
            val k = (t - 0.78f) / 0.22f
            ringProgress = ((t - 0.78f) / 0.12f).coerceIn(0f, 1f)
            alpha = 1f - k
            pos = Offset(end.x, end.y - 28f * k)
        }
    }

    val density = LocalDensity.current
    val sizePx = with(density) { 44.dp.toPx() }

    // 命中环
    if (ringProgress >= 0f) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = Brand.MintBright.copy(alpha = (1f - ringProgress) * 0.55f),
                radius = sizePx * (0.5f + 1.1f * ringProgress),
                center = end,
                style = Stroke(width = 2f),
            )
        }
    }

    Box(
        modifier = Modifier
            .offset { IntOffset((pos.x - sizePx / 2).toInt(), (pos.y - sizePx / 2).toInt()) }
            .size(44.dp)
            .scale(scale)
            .graphicsLayer { this.alpha = alpha }
            .clip(CircleShape)
            .background(Color(0xE61A2A31))
            .border(1.dp, Color(0x33FFFFFF), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(reactionResOf(ev.kind)),
            contentDescription = null,
            modifier = Modifier.size(26.dp),
        )
    }
}

private fun quadratic(a: Offset, control: Offset, b: Offset, t: Float): Offset {
    val u = 1f - t
    val x = u.pow(2) * a.x + 2f * u * t * control.x + t.pow(2) * b.x
    val y = u.pow(2) * a.y + 2f * u * t * control.y + t.pow(2) * b.y
    return Offset(x, y)
}
