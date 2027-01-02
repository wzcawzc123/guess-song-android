package com.xune.guesssong.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import com.xune.guesssong.BattleSession
import com.xune.guesssong.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Smile
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import com.xune.guesssong.ui.design.Brand
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** 一个对战表情：服务端只认 key，展示靠本地资源 */
data class ReactionSpec(val key: String, val label: String, val res: Int)

/** 8 个年轻化情绪词：前 4 个放近排（顺手），后 4 个放远排 */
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

/**
 * 双层微弧扇面的槽位坐标（相对按钮中心，单位 dp，y 向上为正）。
 *
 * 为什么不用单道半圆：8 枚 40dp 圆片排在一条弧上，弦距只有 ~46dp，圆片几乎贴上，
 * 也塞不下「牛啊」这类词标签。改成 2×4 的浅弧扇面后：
 * - 列距 78dp，圆片之间留近 40dp 空白，每枚下方都有词；
 * - 两行各自微弯（中间高两端低），保留「扇面展开」的弧线感；
 * - 面板最高点在按钮上方 156dp，配合按钮贴近底部，不会压到上面的选项。
 */
private val SLOT_DX = listOf(-117f, -39f, 39f, 117f, -117f, -39f, 39f, 117f)
private val SLOT_DY = listOf(66f, 72f, 72f, 66f, 122f, 128f, 128f, 122f)

/** 展开顺序：近排中间两枚先绽开 → 近排两侧 → 远排中间 → 远排两侧；收起时倒序 */
private val OPEN_ORDER = listOf(1, 2, 0, 3, 5, 6, 4, 7)

/**
 * 表情坞：底部猫脸按钮，点开沿双层浅弧扇面展开，再点（或点空白）收起。
 * 发送后不收起，方便在揭晓窗口里连续表达。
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
    val scope = rememberCoroutineScope()
    val bottomInset = WindowInsets.navigationBars.getBottom(density).toFloat()

    val progress = remember { List(BATTLE_REACTIONS.size) { Animatable(0f) } }
    val kicks = remember { List(BATTLE_REACTIONS.size) { Animatable(0f) } }
    var lastSentIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(expanded) {
        coroutineScope {
            if (expanded) {
                OPEN_ORDER.forEachIndexed { rank, idx ->
                    launch {
                        delay(rank * 24L)
                        progress[idx].animateTo(
                            1f,
                            spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
                        )
                    }
                }
            } else {
                // 外排先收、近排后收，像扇子合拢
                OPEN_ORDER.asReversed().forEachIndexed { rank, idx ->
                    launch {
                        delay(rank * 12L)
                        progress[idx].animateTo(0f, tween(120, easing = LinearEasing))
                    }
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val cx = wPx / 2f
        // 按钮放在手势导航区上方，整个扇面往下落，远离选项区
        val cy = hPx - bottomInset - with(density) { 44.dp.toPx() }

        // 展开时点空白处收起（透明层拦截点击，不压暗背景，也防止误点下面的选项）
        if (expanded) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggle,
                    ),
            )
        }

        // 8 枚表情（槽位 → 词）
        BATTLE_REACTIONS.forEachIndexed { index, spec ->
            val p = progress[index].value
            if (p <= 0.01f) return@forEachIndexed
            val kick = kicks[index].value
            val kickWave = if (kick in 0.001f..0.999f) sin(kick * PI.toFloat()) else 0f

            val dx = with(density) { SLOT_DX[index].dp.toPx() } * p
            val dyUp = with(density) { SLOT_DY[index].dp.toPx() } * p
            // 发射反馈：圆片沿自己所在方向向外轻轻一顶再弹回
            val len = kotlin.math.hypot(dx, dyUp).coerceAtLeast(1f)
            val extra = with(density) { 12.dp.toPx() } * kickWave
            val ox = cx + dx + dx / len * extra
            val oy = cy - dyUp - dyUp / len * extra

            val alpha = p.coerceIn(0f, 1f)
            val scale = (0.35f + 0.65f * p).coerceIn(0.2f, 1.15f)
            val enabled = left > 0
            val unitW = with(density) { 64.dp.toPx() }
            val unitTop = oy - with(density) { 20.dp.toPx() }

            Column(
                modifier = Modifier
                    .offset { IntOffset((ox - unitW / 2).toInt(), unitTop.toInt()) }
                    .width(64.dp)
                    .graphicsLayer {
                        this.alpha = alpha
                        scaleX = scale
                        scaleY = scale
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xF214232A))
                        .border(
                            1.dp,
                            if (index == lastSentIndex && left > 0) Brand.Mint.copy(alpha = 0.8f)
                            else Color(0x2EFFFFFF),
                            CircleShape,
                        )
                        .stageClickable(scaleTo = 0.86f) {
                            if (!enabled) return@stageClickable
                            lastSentIndex = index
                            scope.launch {
                                kicks[index].snapTo(0f)
                                kicks[index].animateTo(1f, tween(280))
                            }
                            onSend(spec.key)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(spec.res),
                        contentDescription = spec.label,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer { this.alpha = if (enabled) 1f else 0.4f },
                    )
                }
                Text(
                    text = spec.label,
                    color = if (enabled) Color(0xD9FFFFFF) else Color(0x55FFFFFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        // 按钮：miuix 线性 Smile 矢量图标 + 极细圆环，贴合「字与线」
        val btnPx = with(density) { 44.dp.toPx() }
        Box(
            modifier = Modifier
                .offset { IntOffset((cx - btnPx / 2).toInt(), (cy - btnPx / 2).toInt()) }
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xB814232A))
                .border(0.6.dp, if (expanded) Brand.Mint.copy(alpha = 0.65f) else Color(0x2BFFFFFF), CircleShape)
                .graphicsLayer {
                    scaleX = if (expanded) 0.94f else 1f
                    scaleY = scaleX
                }
                .stageClickable(scaleTo = 0.92f) { onToggle() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.Smile),
                contentDescription = "表情",
                tint = Brand.MintBright.copy(alpha = if (left > 0) 0.95f else 0.4f),
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = if (expanded) 180f else 0f },
            )
        }

        // 刻度环：只在展开或有剩余次数变化时显示一圈极细的弧段
        val ringSize = with(density) { 62.dp.toPx() }
        Canvas(
            modifier = Modifier
                .offset { IntOffset((cx - ringSize / 2).toInt(), (cy - ringSize / 2).toInt()) }
                .size(62.dp)
                .graphicsLayer { this.alpha = if (left < 5 || expanded) 1f else 0f },
        ) {
            val r = size.minDimension / 2f - 1.5f
            val topLeft = Offset(center.x - r, center.y - r)
            val arcSize = Size(r * 2, r * 2)
            repeat(5) { i ->
                val start = -90f + i * 72f - 24f
                drawArc(
                    color = if (i < left) Brand.MintBright.copy(alpha = 0.85f) else Color(0x26FFFFFF),
                    startAngle = start,
                    sweepAngle = 48f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2f, cap = StrokeCap.Round),
                )
            }
        }
    }
}

/**
 * 表情飞行层。
 *
 * 轨迹是一条严格经过「头像与黑胶中点」的二次贝塞尔抛物线：
 * 由目标顶点反推控制点 c = 2*apex − 0.5*(start + end)，保证曲线中点正好落在 apex，
 * 不再有中途硬停的卡点感；飞行中带三层残影拖尾与自转，命中时头像回弹（由外部驱动）、
 * 双环扩散，表情化作小贴纸在头像上方停留片刻再上浮消散。
 */
@Composable
fun ReactionFlightLayer(
    events: List<BattleSession.ReactionFx>,
    myAvatar: Offset,
    oppAvatar: Offset,
    vinylCenter: Offset,
    onImpact: (BattleSession.ReactionFx) -> Unit,
    onDone: (Long) -> Unit,
) {
    if (events.isEmpty()) return
    Box(Modifier.fillMaxSize()) {
        events.forEach { ev ->
            key(ev.key) {
                ReactionFlight(ev, myAvatar, oppAvatar, vinylCenter, onImpact) { onDone(ev.key) }
            }
        }
    }
}

private const val FLIGHT_TOTAL_MS = 1280L
private const val IMPACT_AT_MS = 700L // 抛物飞行结束、命中的时刻

@Composable
private fun ReactionFlight(
    ev: BattleSession.ReactionFx,
    myAvatar: Offset,
    oppAvatar: Offset,
    vinylCenter: Offset,
    onImpact: (BattleSession.ReactionFx) -> Unit,
    onDone: () -> Unit,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        coroutineScope {
            launch {
                delay(IMPACT_AT_MS)
                onImpact(ev)
            }
            launch {
                anim.animateTo(1f, tween(FLIGHT_TOTAL_MS.toInt(), easing = LinearEasing))
            }
        }
        onDone()
    }
    if (myAvatar == Offset.Zero || oppAvatar == Offset.Zero) return

    val density = LocalDensity.current
    val ms = anim.value * FLIGHT_TOTAL_MS
    val sizePx = with(density) { 42.dp.toPx() }

    val start = if (ev.mine) myAvatar else oppAvatar
    val targetAvatar = if (ev.mine) oppAvatar else myAvatar
    // 顶点：横坐标在双方中间，纵坐标在「头像与黑胶唱片的中点」
    val topAvatarY = min(myAvatar.y, oppAvatar.y)
    val apexY = if (vinylCenter.y > 0f) (topAvatarY + vinylCenter.y) / 2f else topAvatarY - 120f
    val apex = Offset((start.x + targetAvatar.x) / 2f, apexY)
    // 二次贝塞尔在 t=0.5 经过 apex ⇒ 控制点 c = 2*apex − 0.5*(start + end)
    val control = Offset(
        2f * apex.x - 0.5f * (start.x + targetAvatar.x),
        2f * apex.y - 0.5f * (start.y + targetAvatar.y),
    )

    // 贴纸槽位（-1/0/1 三档横移，连发不重叠）
    val slotOffset = (((ev.key % 3) - 1).toFloat()) * with(density) { 40.dp.toPx() }
    val restPos = Offset(
        targetAvatar.x + slotOffset * 0.7f,
        targetAvatar.y - with(density) { 34.dp.toPx() },
    )

    fun posAt(msValue: Float): Offset {
        return when {
            msValue < 120f -> start
            msValue < IMPACT_AT_MS -> {
                val k = ((msValue - 120f) / (IMPACT_AT_MS - 120f)).coerceIn(0f, 1f)
                quadratic(start, control, targetAvatar, k)
            }
            else -> restPos
        }
    }

    var pos = posAt(ms)
    var scale = 1f
    var alpha = 1f
    var rot = 0f
    var ringMs = -1f

    when {
        ms < 120f -> {
            val k = (ms / 120f).coerceIn(0f, 1f)
            scale = 0.5f + 0.65f * k
            alpha = k
            pos = start
        }
        ms < IMPACT_AT_MS -> {
            val k = ((ms - 120f) / (IMPACT_AT_MS - 120f)).coerceIn(0f, 1f)
            scale = 1.15f - 0.1f * k
            rot = if (ev.mine) -16f + 32f * k else 16f - 32f * k
        }
        else -> {
            val k = ((ms - IMPACT_AT_MS) / (FLIGHT_TOTAL_MS - IMPACT_AT_MS)).coerceIn(0f, 1f)
            ringMs = ms - IMPACT_AT_MS
            // 前 55% 稳稳停在头像上方，之后上浮淡出
            val fadeK = ((k - 0.45f) / 0.55f).coerceIn(0f, 1f)
            alpha = 1f - fadeK
            pos = Offset(restPos.x, restPos.y - with(density) { 18.dp.toPx() } * fadeK)
            scale = 1.05f - 0.25f * fadeK
            rot = 0f
        }
    }

    Box(Modifier.fillMaxSize()) {
        // 双环扩散（命中瞬间）
        if (ringMs >= 0f) {
            Canvas(Modifier.fillMaxSize()) {
                val k1 = (ringMs / 360f).coerceIn(0f, 1f)
                val k2 = (ringMs / 520f).coerceIn(0f, 1f)
                if (k1 < 1f) {
                    drawCircle(
                        color = Brand.MintBright.copy(alpha = (1f - k1) * 0.7f),
                        radius = sizePx * (0.6f + 1.2f * k1),
                        center = targetAvatar,
                        style = Stroke(width = 2.5f),
                    )
                }
                if (k2 < 1f) {
                    drawCircle(
                        color = Brand.Mint.copy(alpha = (1f - k2) * 0.4f),
                        radius = sizePx * (0.8f + 2.2f * k2),
                        center = targetAvatar,
                        style = Stroke(width = 1.5f),
                    )
                }
            }
        }

        // 飞行拖尾：三枚渐淡缩小的残影（不带圆底，纯表情拖影）
        if (ms > 160f && ms < IMPACT_AT_MS) {
            val trails = listOf(60f to 0.22f, 120f to 0.13f, 180f to 0.06f)
            trails.forEach { (lag, a) ->
                val tPos = posAt(ms - lag)
                val tScale = scale * (1f - lag / 420f)
                Box(
                    modifier = Modifier
                        .offset { IntOffset((tPos.x - sizePx / 2).toInt(), (tPos.y - sizePx / 2).toInt()) }
                        .size(42.dp)
                        .graphicsLayer {
                            this.alpha = a
                            scaleX = tScale
                            scaleY = tScale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(reactionResOf(ev.kind)),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }

        // 主体
        Box(
            modifier = Modifier
                .offset { IntOffset((pos.x - sizePx / 2).toInt(), (pos.y - sizePx / 2).toInt()) }
                .size(42.dp)
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = scale
                    scaleY = scale
                    rotationZ = rot
                }
                .clip(CircleShape)
                .background(Color(0xF214232A))
                .border(1.dp, Color(0x3DFFFFFF), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(reactionResOf(ev.kind)),
                contentDescription = null,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

private fun quadratic(a: Offset, control: Offset, b: Offset, t: Float): Offset {
    val u = 1f - t
    val x = u * u * a.x + 2f * u * t * control.x + t * t * b.x
    val y = u * u * a.y + 2f * u * t * control.y + t * t * b.y
    return Offset(x, y)
}
