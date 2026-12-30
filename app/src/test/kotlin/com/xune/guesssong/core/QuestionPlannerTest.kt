package com.xune.guesssong.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuestionPlannerTest {
    @Test
    fun makeOptionsPicksFourUniqueTitles() {
        val pool = listOf("光辉岁月", "海阔天空", "真的爱你", "大地", "喜欢你", "岁月如歌", "葡萄成熟时")
        val (options, correctIndex) = QuestionPlanner.makeOptions("光辉岁月", pool, Random(1))
        assertEquals(4, options.size)
        assertEquals(4, options.toSet().size)
        assertEquals("光辉岁月", options[correctIndex])
    }

    @Test
    fun makeOptionsSkipsSameSongVariants() {
        val pool = listOf("光辉岁月 (Live)", "光輝歲月", "海阔天空", "大地", "喜欢你")
        val (options, correctIndex) = QuestionPlanner.makeOptions("光辉岁月", pool, Random(7))
        assertEquals("光辉岁月", options[correctIndex])
        assertEquals(4, options.size)
        assertFalse(options.any { it.contains("Live") })
        assertFalse(options.any { it == "光輝歲月" })
    }

    @Test
    fun makeOptionsToleratesSmallPools() {
        val (options, correctIndex) = QuestionPlanner.makeOptions("A Song", listOf("A Song", "Another"), Random(3))
        assertEquals(2, options.size)
        assertEquals("A Song", options[correctIndex])
    }

    @Test
    fun previewTimingStartsNearEndOfThirtySecondClip() {
        val easy = QuestionPlanner.timing(Difficulty.EASY, false, 277_040L, 46_008L, 106_443L)
        assertEquals(16.0, easy.guessStartSec, 0.0001)
        assertEquals(0.0, easy.chorusStartSec, 0.0001)
        // 试听源只有 30 秒：高潮目标 60 秒，由播放器循环补满
        assertEquals(60.0, easy.chorusSeconds, 0.0001)

        val hard = QuestionPlanner.timing(Difficulty.HARD, false, null, null, null)
        assertEquals(24.0, hard.guessStartSec, 0.0001)
    }

    @Test
    fun fullLengthTimingStartsFromSongBeginning() {
        // 猜题片段从歌曲开头取（听前奏），高潮目标 60 秒；
        // 歌词估出的高潮段 60.4s 略长于 60 → 自动加长到 60.435 保证整段覆盖
        val timing = QuestionPlanner.timing(Difficulty.EASY, true, 277_040L, 46_008L, 106_443L)
        assertEquals(0.0, timing.guessStartSec, 0.0001)
        assertEquals(46.008, timing.chorusStartSec, 0.0001)
        assertEquals(60.435, timing.chorusSeconds, 0.0001)
    }

    @Test
    fun fullLengthChorusCapsAtTwoMinutes() {
        // 高潮段异常长（估测 200 秒）也只回放 120 秒
        val timing = QuestionPlanner.timing(Difficulty.EASY, true, 300_000L, 60_000L, 260_000L)
        assertEquals(120.0, timing.chorusSeconds, 0.0001)
    }

    @Test
    fun fullLengthChorusClampsToSongEnd() {
        // 副歌起点太靠尾：回放收到歌曲结束，至少 10 秒
        val timing = QuestionPlanner.timing(Difficulty.EASY, true, 60_000L, 55_000L, 59_000L)
        assertEquals(0.0, timing.guessStartSec, 0.0001)
        assertEquals(45.0, timing.chorusStartSec, 0.0001) // duration-15=45 的上限
        assertEquals(15.0, timing.chorusSeconds, 0.0001) // 60s 播不满，收到 duration-chorusStart
    }

    @Test
    fun fullLengthTimingDefaultsWhenMetadataMissing() {
        val timing = QuestionPlanner.timing(Difficulty.NORMAL, true, null, null, null)
        // dur=240, cStart=100.8
        assertEquals(0.0, timing.guessStartSec, 0.0001)
        assertEquals(100.8, timing.chorusStartSec, 0.0001)
        assertEquals(60.0, timing.chorusSeconds, 0.0001)
    }

    @Test
    fun clipSecondsShrinksWithQuestionIndex() {
        assertEquals(12, QuestionPlanner.clipSeconds(Difficulty.EASY, 0))
        assertEquals(11, QuestionPlanner.clipSeconds(Difficulty.EASY, 3))
        assertEquals(4, QuestionPlanner.clipSeconds(Difficulty.HARD, 0))
        assertEquals(2, QuestionPlanner.clipSeconds(Difficulty.HARD, 6))
    }

    @Test
    fun allocateSplitsTenQuestionsByMixWeights() {
        val keys = listOf("huayu-classic", "yueyu-classic", "huayu-00s", "huayu-90s", "westpop-classic", "jpop-classic", "kpop-classic")
        val result = QuestionPlanner.allocate(QuestionPlanner.mixWeights(keys), 10)
        // 权重 4/3/2/2/1/1/1（和=14），10 个名额按最大余数法分：
        // 理论份额 2.86/2.14/1.43/1.43/0.71x3 → 取整 2/2/1/1/0/0/0 = 6，余 4 个按小数部分补
        // → 3/2/1/1/1/1/1（和=10）
        assertEquals(3, result["huayu-classic"])
        assertEquals(2, result["yueyu-classic"])
        assertEquals(1, result["huayu-00s"])
        assertEquals(1, result["huayu-90s"])
        assertEquals(1, result["westpop-classic"])
        assertEquals(1, result["jpop-classic"])
        assertEquals(1, result["kpop-classic"])
        assertEquals(10, result.values.sum())
    }

    @Test
    fun allocateHandlesEmptyAndTinyTotals() {
        assertTrue(QuestionPlanner.allocate(emptyList(), 10).isEmpty())
        assertTrue(QuestionPlanner.allocate(listOf("a" to 0), 10).isEmpty())
        val tiny = QuestionPlanner.allocate(listOf("a" to 5, "b" to 4, "c" to 1), 2)
        assertEquals(2, tiny.values.sum())
        assertEquals(1, tiny["a"])
        assertEquals(1, tiny["b"])
    }
}
