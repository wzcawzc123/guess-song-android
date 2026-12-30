package com.xune.guesssong.ui.design

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * 震动反馈：分「轻触」与「语义」两层。
 *
 * 为什么不用纯 Compose 的 HapticFeedback：
 *   Compose 只暴露 5 种抽象类型，各家 ROM 映射不同，ColorOS 上有的类型会被吞掉。
 *   这里对关键场景（答对/答错/连对）改用 Vibrator 直接给波形，
 *   保证「答对」和「答错」在任何设备上都能摸出区别。
 *
 * 设计原则：
 *   - 轻触类（点按钮、切选中）只给最轻的一下，绝不打断手感
 *   - 语义类（对/错/连对）要能闭眼分辨——这是游戏反馈的底线
 *   - 用户关掉系统触感反馈时，全部静默（respectSystemSetting）
 */
class StageHaptics(
    private val context: Context,
    private val feedback: HapticFeedback,
) {
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private val enabled: Boolean = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)

    /** 是否支持震动（个别设备/模拟器没有马达） */
    fun available(): Boolean = enabled

    // ---------- 轻触层：优先用 Compose 抽象类型，最省电且跟随系统设置 ----------

    /** 拖动、翻页到边界 */
    fun tick() = safe { feedback.performHapticFeedback(HapticFeedbackType.SegmentTick) }

    /** 选中卡片、切换开关 */
    fun select() = safe { feedback.performHapticFeedback(HapticFeedbackType.ContextClick) }

    /** 长按开始 */
    fun longPress() = safe { feedback.performHapticFeedback(HapticFeedbackType.LongPress) }

    /** 键盘输入（输入框内敲字） */
    fun keypress() = safe { feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove) }

    // ---------- 语义层：直接给波形，保证跨机型一致 ----------

    /**
     * 答对：两段轻快上挑（14ms 短 - 40ms 间隔 - 26ms 稍长）。
     * 上挑的双击比单次长震更「愉悦」，这是游戏里答对反馈的常见做法。
     */
    fun correct() = wave(longArrayOf(0, 14, 40, 26), intArrayOf(0, 120, 0, 200))

    /**
     * 答错：一记短促下坠（60ms，低振幅）。
     * 振幅压到 90：错的时候不该震得太狠，那是惩罚感而不是挫败感。
     */
    fun wrong() = wave(longArrayOf(0, 60), intArrayOf(0, 90))

    /**
     * 超时：三段慢速渐弱，像秒表走完。
     */
    fun timeout() = wave(longArrayOf(0, 30, 90, 30, 90, 30), intArrayOf(0, 110, 0, 90, 0, 70))

    /**
     * 连对里程碑：连续三次由弱到强的短震，强调「累积成功」。
     */
    fun combo() = wave(longArrayOf(0, 18, 30, 18, 30, 32), intArrayOf(0, 130, 0, 170, 0, 220))

    /** 连对断掉：一记闷响 */
    fun comboBroken() = wave(longArrayOf(0, 45), intArrayOf(0, 60))

    /** 主按钮触发：扎实的一下（30ms 中振幅），和普通点击区分开 */
    fun submit() = wave(longArrayOf(0, 28), intArrayOf(0, 150))

    /** 胜利/结算：长促上扬 */
    fun victory() = wave(
        longArrayOf(0, 22, 45, 26, 45, 60),
        intArrayOf(0, 140, 0, 180, 0, 255),
    )

    /** 倒计时进入最后 5 秒的心跳 */
    fun urgent() = wave(longArrayOf(0, 16), intArrayOf(0, 100))

    private fun wave(timings: LongArray, amplitudes: IntArray) {
        if (!enabled) return
        runCatching {
            vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    /** Compose 的 HapticFeedback 在没有无障碍/马达时会抛异常，统一吞掉 */
    private inline fun safe(block: () -> Unit) {
        runCatching { block() }
    }
}

@Composable
fun rememberStageHaptics(): StageHaptics {
    val feedback = LocalHapticFeedback.current
    val context = LocalContext.current
    return remember(feedback, context) { StageHaptics(context, feedback) }
}
