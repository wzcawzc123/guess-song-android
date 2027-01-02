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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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

private val OPEN_ORDER = listOf(1, 2, 0, 3, 5, 6, 4, 7)

/**
 * 表情面板（布局流内组件）：调用方把它放在选项区下方。
 *
 * 为什么不再用全屏浮层：浮层往上展开会直接压在 C / D 选项上（实测截图反馈）。
 * 放进正常布局流后，展开时面板把自己的高度从 0 撑到 148dp，把上方内容整体往上顶，
 * 结构上不可能遮挡选项；同时不再拦截全屏点击，面板开着也能直接点选项作答。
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
    val scope = rememberCoroutineScope()

    val progress = remember { List(BATTLE_REACTIONS.size) { Animatable(0f) } }
    val kicks = remember { List(BATTLE_REACTIONS.size) { Animatable(0f) } }
    var lastSentIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(expanded) {
        coroutineScope {
            if (expanded) {
                OPEN_ORDER.forEachIndexed { rank, idx ->
                    launch {
                        delay(rank * 22L)
                        progress[idx].animateTo(
                            1f,
                            spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                        )
                    }
                }
            } else {
                OPEN_ORDER.asReversed().forEachIndexed { rank, idx ->
                    launch {
                        delay(rank * 8L)
                        progress[idx].animateTo(0f, tween(110, easing = LinearEasing))
                    }
                }
            }
        }
    }

    val panelHeight by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (expanded) 148.dp else 0.dp,
        animationSpec = tween(if (expanded) 240 else 160),
        label = "reactionPanelHeight",
    )

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(panelHeight)
                .clipToBounds(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(0, 1).forEach { rowIdx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        for (col in 0 until 4) {
                            val index = rowIdx * 4 + col
                            val spec = BATTLE_REACTIONS[index]
                            val p = progress[index].value
                            val kick = kicks[index].value
                            val kickWave = if (kick in 0.001f..0.999f) sin(kick * PI.toFloat()) else 0f
                            val enabled = left > 0
                            Column(
                                modifier = Modifier
                                    .width(64.dp)
                                    .graphicsLayer {
                                        alpha = p.coerceIn(0f, 1f)
                                        val sc = (0.4f + 0.6f * p + 0.08f * kickWave).coerceIn(0.2f, 1.12f)
                                        scaleX = sc
                                        scaleY = sc
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xF214232A))
                                        .border(
                                            1.dp,
                                            if (index == lastSentIndex && enabled) Brand.Mint.copy(alpha = 0.85f)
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
                                            .size(24.dp)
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
                                    modifier = Modifier.padding(top = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier.size(58.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xB814232A))
                    .border(0.6.dp, if (expanded) Brand.Mint.copy(alpha = 0.65f) else Color(0x2BFFFFFF), CircleShape)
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
            if (left < 5 || expanded) {
                Canvas(Modifier.size(54.dp)) {
                    val r = size.minDimension / 2f - 1.5f
                    val topLeft = Offset(center.x - r, center.y - r)
                    val arcSize = Size(r * 2, r * 2)
                    repeat(5) { i ->
                        drawArc(
                            color = if (i < left) Brand.MintBright.copy(alpha = 0.85f) else Color(0x26FFFFFF),
                            startAngle = -90f + i * 72f - 24f,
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
