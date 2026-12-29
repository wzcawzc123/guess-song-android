package com.xune.guesssong.core

import kotlin.math.floor
import kotlin.math.min
import kotlin.random.Random

data class QuestionTiming(
    val guessStartSec: Double,
    val chorusStartSec: Double,
    val chorusSeconds: Double,
)

/** 出题的纯逻辑：选项生成、片段/副歌定位、混搭配额。 */
object QuestionPlanner {
    const val PREVIEW_SECONDS = 30.0

    /**
     * 以正确歌名为题干，从干扰池里挑 3 个不重复（简繁/后缀变体也算同曲）的干扰项，打乱后返回。
     * @return options 与正确项下标
     */
    fun makeOptions(correctTitle: String, distractTitles: List<String>, random: Random = Random.Default): Pair<List<String>, Int> {
        val picked = mutableListOf(correctTitle)
        val normalized = mutableSetOf(SongText.normalize(correctTitle))
        for (title in distractTitles.shuffled(random)) {
            val key = SongText.normalize(title)
            if (key.isEmpty() || key in normalized) continue
            if (picked.any { SongText.sameSongTitle(title, it) }) continue
            normalized += key
            picked += title
            if (picked.size == 4) break
        }
        val options = picked.shuffled(random)
        return options to options.indexOf(correctTitle)
    }

    /**
     * 完整曲：猜题片段取副歌之前的 verse（避免与高潮重叠），放不下就取副歌之后；
     * 试听源（30 秒）：片段取试听后段，揭晓后整段试听即「高潮」。
     */
    fun timing(
        difficulty: Difficulty,
        fullLength: Boolean,
        durationMs: Long?,
        chorusStartMs: Long?,
        chorusEndMs: Long?,
    ): QuestionTiming {
        val clip = difficulty.clipSeconds.toDouble()
        if (!fullLength) {
            // 试听源只有 30 秒：高潮目标 40 秒，由播放器循环补满
            return QuestionTiming(
                guessStartSec = maxOf(0.0, PREVIEW_SECONDS - clip - 2),
                chorusStartSec = 0.0,
                chorusSeconds = 40.0,
            )
        }
        val duration = maxOf(30.0, (durationMs ?: 240_000L) / 1000.0)
        val cStart = chorusStartMs?.let { it / 1000.0 } ?: (duration * 0.42)
        val cEnd = chorusEndMs?.let { it / 1000.0 } ?: (cStart + 20)
        val chorusStart = maxOf(0.0, min(cStart, maxOf(0.0, duration - 15)))
        val chorusSeconds = maxOf(10.0, min(40.0, duration - chorusStart))
        val verse = chorusStart - clip - 3
        val guessStart = if (verse >= 0) verse else min(maxOf(cEnd, 0.0), maxOf(0.0, duration - clip - 2))
        return QuestionTiming(guessStart, chorusStart, chorusSeconds)
    }

    /** 片段实际播放时长（秒）：基础值随题号递减 */
    fun clipSeconds(difficulty: Difficulty, questionIndex: Int): Int =
        Scoring.clipLength(difficulty.clipSeconds, questionIndex)

    /**
     * 按权重把 total 个名额分给各类别（最大余数法）。
     * @return 保持入参顺序的 map，只含分到名额的类别
     */
    fun allocate(weights: List<Pair<String, Int>>, total: Int): Map<String, Int> {
        if (total <= 0 || weights.isEmpty()) return emptyMap()
        val positive = weights.filter { it.second > 0 }
        val sum = positive.sumOf { it.second }
        if (sum <= 0) return emptyMap()
        val quotas = positive.map { (key, weight) -> key to (weight * total.toDouble() / sum) }
        val base = LinkedHashMap<String, Int>()
        for ((key, quota) in quotas) base[key] = floor(quota).toInt()
        var left = total - base.values.sum()
        val byRemainder = quotas.sortedWith(
            compareByDescending<Pair<String, Double>> { it.second - floor(it.second) }.thenByDescending { it.second },
        )
        for ((key, _) in byRemainder) {
            if (left <= 0) break
            base[key] = (base[key] ?: 0) + 1
            left -= 1
        }
        return base.filterValues { it > 0 }
    }

    /** 全曲库混搭的默认权重（按分类 key，未知分类按 1 计） */
    val MIX_WEIGHTS: Map<String, Int> = mapOf(
        "cantonese" to 3,
        "mandopop" to 4,
        "westpop" to 2,
        "jpop" to 1,
        "kpop" to 1,
    )

    fun mixWeights(categoryKeys: List<String>): List<Pair<String, Int>> =
        categoryKeys.map { it to (MIX_WEIGHTS[it] ?: 1) }
}
