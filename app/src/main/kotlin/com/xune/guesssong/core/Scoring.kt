package com.xune.guesssong.core

import kotlin.math.floor
import kotlin.math.roundToInt

enum class Difficulty(val key: String, val label: String, val clipSeconds: Int, val baseScore: Int, val description: String) {
    EASY("easy", "简单", 12, 100, "听 12 秒 · 每题 100 分"),
    NORMAL("normal", "普通", 8, 150, "听 8 秒 · 每题 150 分"),
    HARD("hard", "困难", 4, 250, "听 4 秒 · 每题 250 分");

    companion object {
        fun from(key: String?): Difficulty = entries.firstOrNull { it.key == key } ?: EASY
    }
}

/** 计分规则（与 Web 版 server.js submitAnswer 一致） */
object Scoring {
    const val QUESTION_TIME_MS = 40_000L
    const val OPTIONS_REVEAL_MS = 8_000L
    const val REPLAY_PENALTY = 15
    const val STREAK_BONUS_STEP = 10
    const val MIN_DELTA = 10

    private val LEVELS = listOf(
        0 to "新手听众",
        1000 to "入门歌迷",
        3000 to "资深歌迷",
        6000 to "金曲达人",
        10000 to "听歌高手",
        20000 to "歌名大师",
    )

    fun levelOf(totalScore: Int): String = LEVELS.lastOrNull { totalScore >= it.first }?.second ?: LEVELS.first().second

    /** 等级序号（1 起）：0 分=1 级、1000 分=2 级……大厅「Lv.N」用 */
    fun levelNumber(totalScore: Int): Int = LEVELS.count { totalScore >= it.first }.coerceAtLeast(1)

    /** 下一等级门槛（满级返回当前等级门槛），大厅「320 / 1000」用 */
    fun nextLevelAt(totalScore: Int): Int = nextLevel(totalScore)?.first ?: LEVELS.last().first

    /** 下一等级：返回 (所需总分, 名称)，已满级返回 null */
    fun nextLevel(totalScore: Int): Pair<Int, String>? = LEVELS.firstOrNull { it.first > totalScore }

    fun timeBonus(remainingMs: Long): Int {
        val clamped = remainingMs.coerceIn(0L, QUESTION_TIME_MS)
        val seconds = floor((clamped + 500) / 1000.0).toInt()
        return seconds * 2
    }

    fun scoreDelta(
        correct: Boolean,
        difficulty: Difficulty,
        remainingMs: Long,
        streakAfterCorrect: Int,
        replays: Int,
        itemPenalty: Int = 0,
    ): Int = breakdown(correct, difficulty, remainingMs, streakAfterCorrect, replays, itemPenalty).total

    /** 逐项得分明细（揭晓面板展示：基础分 / 时间奖励 / 连对加分 / 重听扣分 / 道具扣分） */
    fun breakdown(
        correct: Boolean,
        difficulty: Difficulty,
        remainingMs: Long,
        streakAfterCorrect: Int,
        replays: Int,
        itemPenalty: Int = 0,
    ): ScoreBreakdown {
        if (!correct) {
            return ScoreBreakdown(base = 0, timeBonus = 0, streakBonus = 0, replayPenalty = 0, itemPenalty = itemPenalty, total = 0)
        }
        val bonus = timeBonus(remainingMs)
        val streakBonus = (streakAfterCorrect - 1).coerceAtLeast(0) * STREAK_BONUS_STEP
        val replayPenalty = replays * REPLAY_PENALTY
        val raw = difficulty.baseScore + bonus + streakBonus - replayPenalty - itemPenalty
        val total = maxOf(MIN_DELTA, raw)
        return ScoreBreakdown(
            base = difficulty.baseScore,
            timeBonus = bonus,
            streakBonus = streakBonus,
            replayPenalty = replayPenalty,
            itemPenalty = itemPenalty,
            total = total,
        )
    }

    fun accuracy(correct: Int, answered: Int): Int =
        if (answered <= 0) 0 else (correct * 100.0 / answered).roundToInt()

    /** 越往后的题目片段越短：max(2, base - floor(index / 3)) */
    fun clipLength(baseSeconds: Int, questionIndex: Int): Int = maxOf(2, baseSeconds - questionIndex / 3)

    /** 等级进度：当前等级区间内已完成比例 0..1 */
    fun levelProgress(totalScore: Int): Float {
        val current = LEVELS.lastOrNull { totalScore >= it.first } ?: LEVELS.first()
        val next = LEVELS.firstOrNull { it.first > totalScore } ?: return 1f
        val span = (next.first - current.first).coerceAtLeast(1)
        return ((totalScore - current.first).toFloat() / span).coerceIn(0f, 1f)
    }
}

/** 单题得分拆解（total 为保底后的最终得分） */
data class ScoreBreakdown(
    val base: Int,
    val timeBonus: Int,
    val streakBonus: Int,
    val replayPenalty: Int,
    val itemPenalty: Int,
    val total: Int,
)
