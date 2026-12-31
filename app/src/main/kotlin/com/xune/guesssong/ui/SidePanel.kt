package com.xune.guesssong.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.R
import com.xune.guesssong.ui.design.Gloss
import top.yukonga.miuix.kmp.basic.Text
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 从屏幕左边缘右滑，滑出「退出侧栏」。
 *
 * 手势要点（踩过的坑）：
 * 1. 必须用 `awaitFirstDown(requireUnconsumed = false)`——页面主体是 verticalScroll，
 *    down 事件会被滚动容器抢先消费，用默认参数就永远等不到 down（这正是进度条拖不动的根因）。
 * 2. 只在左边缘 36dp 内按下才起手，避免和页面内其他横滑/滚动冲突。
 * 3. 松手按位移判定展开/收起；展开后再次左滑或点遮罩关闭。
 */
class SidePanelState {
    /** 面板当前位移（0 = 收起，panelWidth = 完全展开） */
    var offset by mutableFloatStateOf(0f)
    var open by mutableStateOf(false)
    /** 面板实际宽度（布局后由 onSizeChanged 写入；未测量前用兜底值） */
    var panelWidthPx by mutableFloatStateOf(0f)

    /** 有效宽度：没测量到就用 292dp 的近似值，避免手势永远算不出比例 */
    val effectiveWidth: Float
        get() = if (panelWidthPx > 1f) panelWidthPx else 900f

    val progress: Float
        get() = if (effectiveWidth > 0f) (offset / effectiveWidth).coerceIn(0f, 1f) else 0f
}

/** 记住一个侧栏状态（面板宽度按密度预置，首次打开即可正确展开） */
@Composable
fun rememberSidePanelState(): SidePanelState {
    val density = LocalDensity.current
    return remember {
        SidePanelState().apply {
            panelWidthPx = with(density) { PANEL_WIDTH.toPx() }
        }
    }
}

/** 侧栏宽度 */
val PANEL_WIDTH = 292.dp

/** 收起侧栏（返回键用） */
fun SidePanelState.close() {
    open = false
    offset = 0f
}

/** 展开侧栏 */
fun SidePanelState.show() {
    open = true
    offset = effectiveWidth
}

/** 返回键 / 系统返回手势：没开就开，已开就关 */
fun SidePanelState.toggle() {
    if (open) close() else show()
}

/**
 * 边缘滑出侧栏的手势修饰符。挂在页面根 Box 上。
 *
 * @param state 侧栏状态（由 rememberSidePanelState 创建）
 * @param edgeWidth 允许起手的左边缘宽度
 */
fun Modifier.edgeSwipeToPanel(
    state: SidePanelState,
    edgeWidth: Dp = 44.dp,
    onOpened: () -> Unit = {},
): Modifier = this.then(
    Modifier.pointerInput(state) {
        val edge = edgeWidth.toPx()
        val density = this
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // 只在左边缘起手（已展开时任何位置都可左滑关闭）
            if (!state.open && down.position.x > edge) return@awaitEachGesture
            var total = 0f
            var lastX = down.position.x
            var started = state.open
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val dx = change.position.x - lastX
                lastX = change.position.x
                total += dx
                if (!started && abs(total) > 12f) started = true
                if (started) {
                    val next = (state.offset + dx).coerceIn(0f, state.effectiveWidth)
                    state.offset = next
                    change.consume()
                }
            }
            if (!started) return@awaitEachGesture
            val threshold = state.effectiveWidth * 0.38f
            val shouldOpen = if (state.open) total < -threshold || state.offset < threshold else state.offset > threshold
            if (shouldOpen) {
                state.open = true
                state.offset = state.effectiveWidth
                onOpened()
            } else {
                state.open = false
                state.offset = 0f
            }
        }
    }
)

/** 动画把侧栏滑到展开位置 */
suspend fun SidePanelState.animateTo(open: Boolean) {
    val target = if (open) effectiveWidth else 0f
    val anim = Animatable(offset)
    anim.animateTo(target, tween(if (open) 260 else 200, easing = FastOutSlowInEasing)) {
        offset = value
    }
    this.open = open
}

/**
 * 退出侧栏内容：继续游戏 / 返回大厅 / 退出本局。
 *
 * @param title 侧栏顶部标题
 * @param subtitle 副标题（当前局信息）
 * @param onContinue 继续游戏（收起侧栏）
 * @param onHome 返回大厅
 * @param onQuit 退出本局（红色，会再弹确认框）
 */
@Composable
fun SideExitPanel(
    state: SidePanelState,
    title: String,
    subtitle: String,
    onContinue: () -> Unit,
    onHome: () -> Unit,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    Box(modifier.fillMaxSize()) {
        // 遮罩
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = state.progress * 0.55f }
                .background(Color(0xFF06171C))
                .clickable(enabled = state.open) {
                    scope.launch {
                        state.animateTo(false)
                        onContinue()
                    }
                }
        )
        // 面板
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(292.dp)
                .fillMaxHeight()
                .onSizeChanged { state.panelWidthPx = it.width.toFloat() }
                .graphicsLayer { translationX = state.offset - state.panelWidthPx }
                .clip(RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF10808F), Color(0xFF0A5464), Color(0xFF073C4A)),
                    ),
                )
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp))
                .padding(horizontal = 18.dp, vertical = 26.dp),
        ) {
            // 顶部：角色 + 标题
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.character_07_chibi_sitting_transparent),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(22.dp))

            // 主操作：继续游戏
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF7DEFDA), Color(0xFF1FBBA2))))
                    .stageClickable(scaleTo = 0.97f) {
                        scope.launch {
                            state.animateTo(false)
                            onContinue()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("继续游戏", color = Color(0xFF043D37), fontSize = 17.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(10.dp))

            // 次操作：返回大厅
            SidePanelItem("返回大厅", R.drawable.icon_01_home, Color.White) {
                scope.launch {
                    state.animateTo(false)
                    onHome()
                }
            }
            Spacer(Modifier.height(10.dp))

            // 危险操作：退出本局
            SidePanelItem("退出本局", R.drawable.icon_23_close, Color(0xFFFF9AA6), danger = true) {
                scope.launch {
                    state.animateTo(false)
                    onQuit()
                }
            }

            Spacer(Modifier.weight(1f))
            // 底部提示
            Text(
                "从屏幕左边缘右滑可再次呼出",
                color = Color.White.copy(alpha = 0.42f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SidePanelItem(
    label: String,
    iconRes: Int,
    tint: Color,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (danger) Color(0x26FF8FA0) else Color(0x1FFFFFFF))
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(18.dp))
            .stageClickable(scaleTo = 0.97f) { onClick() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(label, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
