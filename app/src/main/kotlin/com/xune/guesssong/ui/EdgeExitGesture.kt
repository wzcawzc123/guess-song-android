package com.xune.guesssong.ui

import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * 屏幕边缘横滑手势：从左边缘向右滑（或从右边缘向左滑）触发回调。
 *
 * 用法：挂在页面根 Box 上，回调里弹「退出本局？」确认框。
 *
 * 实现要点（三条都是踩坑踩出来的，别改）：
 * 1. **必须在 Initial pass 读事件**：Initial pass 最先执行，能拿到未被子节点
 *    消费/修改的原始坐标；页面主体是 verticalScroll，Main pass 里 move 已被滚动抢走。
 * 2. **绝对不能消费任何事件**（尤其不能 consume down/up）：页面内的 clickable 依赖
 *    up 事件，被抢走就会出现「全部点击失效」的回归。
 *    之前用 `awaitEachGesture` + `awaitFirstDown()` 就会挂起并吞掉 up，务必避免。
 * 3. 不能用 `detectDragGestures`：它要求 drag 未被消费，滚动容器抢走 move 后手势直接放弃。
 */
fun Modifier.edgeSwipeToExit(
    edgeWidth: Dp = 44.dp,
    onTrigger: () -> Unit,
): Modifier = this.then(
    Modifier.pointerInput(Unit) {
        val edge = edgeWidth.toPx()
        awaitPointerEventScope {
            while (true) {
                // requireUnconsumed=false：down 可能已被滚动容器消费
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val startX = down.position.x
                val width = size.width.toFloat()
                var lastX = startX
                // 左侧 44dp 内右滑，或右侧 44dp 内左滑，都算「从边缘滑入」
                val fromLeft = startX <= edge
                val fromRight = startX >= width - edge
                var tracking = false
                // 方向许可：左边缘只允许右滑，右边缘只允许左滑。
                // 一旦方向不符就永久放弃（之前复用 tracking 标记，方向错了下一帧又会被设回 true，
                // 导致屏幕中间任意位置滑够距离都会误触发退出）。
                var directionOk = fromLeft || fromRight

                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break // up：直接结束，不消费
                    val dx = change.position.x - lastX
                    lastX = change.position.x
                    if (!tracking && abs(dx) > 8f) tracking = true
                    // 注意：这里不调用 change.consume()，保证页面内点击与滚动完全不受影响
                    if (tracking && directionOk) {
                        val rightward = dx > 0
                        if (fromLeft && !rightward) directionOk = false
                        if (fromRight && rightward) directionOk = false
                    }
                }

                if (!tracking || !directionOk) continue
                val total = lastX - startX
                val triggered = if (fromLeft) total > edge * 1.6f else total < -edge * 1.6f
                if (triggered) onTrigger()
            }
        }
    }
)
