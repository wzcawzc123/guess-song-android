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
        // 试听源只有 30 秒：高潮目标 40 秒，由播放器循环补满
        assertEquals(40.0, easy.chorusSeconds, 0.0001)

        val hard = QuestionPlanner.timing(Difficulty.HARD, false, null, null, null)
        assertEquals(24.0, hard.guessStartSec, 0.0001)
    }

    @Test
    fun fullLengthTimingUsesVerseBeforeChorus() {
        val timing = QuestionPlanner.timing(Difficulty.EASY, true, 277_040L, 46_008L, 106_443L)
        assertEquals(31.008, timing.guessStartSec, 0.0001)
        assertEquals(46.008, timing.chorusStartSec, 0.0001)
        assertEquals(40.0, timing.chorusSeconds, 0.0001)
    }

    @Test
    fun fullLengthTimingFallsBackToAfterChorusWhenVerseTooShort() {
        // 副歌 5 秒开始，前面放不下 12+3 秒的 verse → 取副歌结束（30s）之后
        val timing = QuestionPlanner.timing(Difficulty.EASY, true, 240_000L, 5_000L, 30_000L)
        assertEquals(5.0, timing.chorusStartSec, 0.0001)
        assertEquals(30.0, timing.guessStartSec, 0.0001)
    }

    @Test
    fun fullLengthTimingDefaultsWhenMetadataMissing() {
        val timing = QuestionPlanner.timing(Difficulty.NORMAL, true, null, null, null)
        // dur=240, cStart=100.8, cEnd=130.8; verse = 100.8-8-3 = 89.8
        assertEquals(89.8, timing.guessStartSec, 0.0001)
        assertEquals(100.8, timing.chorusStartSec, 0.0001)
        assertEquals(40.0, timing.chorusSeconds, 0.0001)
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
        val keys = listOf("cantonese", "mandopop", "westpop", "jpop", "kpop")
        val result = QuestionPlanner.allocate(QuestionPlanner.mixWeights(keys), 10)
        assertEquals(listOf("cantonese", "mandopop", "westpop", "jpop", "kpop"), result.keys.toList())
        assertEquals(3, result["cantonese"])
        assertEquals(3, result["mandopop"])
        assertEquals(2, result["westpop"])
        assertEquals(1, result["jpop"])
        assertEquals(1, result["kpop"])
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
