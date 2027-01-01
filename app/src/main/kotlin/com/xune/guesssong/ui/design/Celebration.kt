package com.xune.guesssong.ui.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import io.github.vinceglb.confettikit.compose.ConfettiKit
import io.github.vinceglb.confettikit.core.Party
import io.github.vinceglb.confettikit.core.Angle
import io.github.vinceglb.confettikit.core.Spread
import io.github.vinceglb.confettikit.core.Position
import io.github.vinceglb.confettikit.core.models.Shape
import io.github.vinceglb.confettikit.core.emitter.Emitter
import kotlin.time.Duration.Companion.seconds

/**
 * 游戏庆祝动画（ConfettiKit 封装）。
 *
 * 三种场景对应三种撒法：
 * - [CelebrateType.Correct]：答对，底部中央上抛（彩带落下）
 * - [CelebrateType.Milestone]：连击里程碑，两侧对冲喷射（强调累积感）
 * - [CelebrateType.Victory]：胜利结算，顶部齐射落雨（盛大）
 *
 * 用法：页面顶层放 [CelebrationHost]，事件触发时调 `state.celebrate(CelebrateType.Correct)`。
 */
enum class CelebrateType { Correct, Milestone, Victory }

@Stable
class CelebrationState {
    var current by mutableStateOf<CelebrateType?>(null)
        private set
    var key by mutableStateOf(0)
        private set

    fun celebrate(type: CelebrateType) {
        current = type
        key++
    }

    fun clear() {
        current = null
    }
}

@Composable
fun rememberCelebrationState(): CelebrationState = remember { CelebrationState() }

/**
 * 庆祝动画宿主：放在页面顶层（覆盖全屏，不影响触摸）。
 *
 * 每次 [CelebrationState.celebrate] 触发会换一批 parties（key 变化），让 ConfettiKit 重播。
 */
@Composable
fun CelebrationHost(
    state: CelebrationState,
    modifier: Modifier = Modifier,
) {
    val type = state.current ?: return
    val colors = celebrateColors(type)
    val parties = remember(type, state.key) { partiesFor(type, colors) }

    Box(modifier.fillMaxSize()) {
        ConfettiKit(
            modifier = Modifier.fillMaxSize(),
            parties = parties,
        )
    }
}

/** 庆祝配色：跟随莫奈强调色（[accentArgb]），三场景色彩渐浓。 */
@Composable
private fun celebrateColors(type: CelebrateType): List<Int> {
    val accent = Tokens.accent.toArgb()
    return when (type) {
        CelebrateType.Correct -> listOf(accent, 0xFFFFD54F.toInt(), 0xFFFFB74D.toInt())
        CelebrateType.Milestone -> listOf(accent, 0xFFFF7043.toInt(), 0xFFFFD54F.toInt(), 0xFFFFB74D.toInt())
        CelebrateType.Victory -> listOf(accent, 0xFFFF7043.toInt(), 0xFFFFD54F.toInt(), 0xFF81C784.toInt(), 0xFF64B5F6.toInt())
    }
}

/** 三种撒花配方。 */
private fun partiesFor(type: CelebrateType, colors: List<Int>): List<Party> = when (type) {
    // 答对：底部中央上抛，彩带散开落下
    CelebrateType.Correct -> listOf(
        Party(
            angle = Angle.TOP,
            spread = Spread.SMALL,
            speed = 22f,
            maxSpeed = 34f,
            damping = 0.92f,
            colors = colors,
            shapes = listOf(Shape.Square, Shape.Circle),
            timeToLive = 1800,
            position = Position.Relative(0.5, 0.85),
            emitter = Emitter(duration = 0.6.seconds).max(28),
        ),
    )

    // 里程碑：两侧对冲喷射，像两条彩带相撞
    CelebrateType.Milestone -> listOf(
        Party(
            angle = Angle.RIGHT,
            spread = Spread.SMALL,
            speed = 26f,
            maxSpeed = 40f,
            damping = 0.93f,
            colors = colors,
            timeToLive = 2000,
            position = Position.Relative(0.12, 0.6),
            emitter = Emitter(duration = 0.8.seconds).max(24),
        ),
        Party(
            angle = Angle.LEFT,
            spread = Spread.SMALL,
            speed = 26f,
            maxSpeed = 40f,
            damping = 0.93f,
            colors = colors,
            timeToLive = 2000,
            position = Position.Relative(0.88, 0.6),
            emitter = Emitter(duration = 0.8.seconds).max(24),
        ),
    )

    // 胜利：顶部 360° 齐射落雨，盛大
    CelebrateType.Victory -> listOf(
        Party(
            angle = Angle.BOTTOM,
            spread = Spread.ROUND,
            speed = 18f,
            maxSpeed = 30f,
            damping = 0.96f,
            colors = colors,
            timeToLive = 2800,
            position = Position.Relative(0.5, 0.0),
            emitter = Emitter(duration = 1.5.seconds).max(90),
        ),
    )
}
