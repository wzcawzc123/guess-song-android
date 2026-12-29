package com.xune.guesssong.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScoringTest {
    @Test
    fun levelsFollowThresholds() {
        assertEquals("新手听众", Scoring.levelOf(0))
        assertEquals("新手听众", Scoring.levelOf(999))
        assertEquals("入门歌迷", Scoring.levelOf(1000))
        assertEquals("金曲达人", Scoring.levelOf(6000))
        assertEquals("歌名大师", Scoring.levelOf(20000))
        assertEquals("歌名大师", Scoring.levelOf(99999))
        assertNull(Scoring.nextLevel(20000))
        assertEquals(1000 to "入门歌迷", Scoring.nextLevel(0))
    }

    @Test
    fun timeBonusRoundsSecondsDownToEvenPerSecond() {
        assertEquals(0, Scoring.timeBonus(0))
        assertEquals(60, Scoring.timeBonus(30_000))
        assertEquals(60, Scoring.timeBonus(29_500))
        assertEquals(50, Scoring.timeBonus(25_000))
        assertEquals(80, Scoring.timeBonus(99_000)) // clamp 到 40 秒上限
        assertEquals(0, Scoring.timeBonus(-500))
    }

    @Test
    fun scoreDeltaMatchesWebRules() {
        // 简单 100 + 时间奖励 60 + 无连击 - 0 = 160
        assertEquals(160, Scoring.scoreDelta(true, Difficulty.EASY, 30_000, 1, 0))
        // 普通 150 + 20 + 连击第 3 题 (3-1)*10=20 - 重听 2 次 30 = 160
        assertEquals(160, Scoring.scoreDelta(true, Difficulty.NORMAL, 10_000, 3, 2))
        // 答错 0 分
        assertEquals(0, Scoring.scoreDelta(false, Difficulty.HARD, 30_000, 5, 0))
        // 保底 10 分
        assertEquals(10, Scoring.scoreDelta(true, Difficulty.EASY, 0, 1, 20))
    }

    @Test
    fun breakdownIncludesItemPenaltyAndKeepsFloor() {
        val bd = Scoring.breakdown(true, Difficulty.EASY, 30_000, 1, 1, itemPenalty = 30)
        assertEquals(100, bd.base)
        assertEquals(60, bd.timeBonus)
        assertEquals(0, bd.streakBonus)
        assertEquals(15, bd.replayPenalty)
        assertEquals(30, bd.itemPenalty)
        assertEquals(115, bd.total)
        assertEquals(bd.total, Scoring.scoreDelta(true, Difficulty.EASY, 30_000, 1, 1, 30))

        val floor = Scoring.breakdown(true, Difficulty.EASY, 0, 1, 30, itemPenalty = 90)
        assertEquals(10, floor.total)

        val wrong = Scoring.breakdown(false, Difficulty.HARD, 30_000, 4, 2, itemPenalty = 40)
        assertEquals(0, wrong.total)
        assertEquals(40, wrong.itemPenalty)
        assertEquals(0, wrong.base)
    }

    @Test
    fun clipLengthShrinksEveryThreeQuestions() {
        assertEquals(12, Scoring.clipLength(12, 0))
        assertEquals(12, Scoring.clipLength(12, 2))
        assertEquals(11, Scoring.clipLength(12, 3))
        assertEquals(10, Scoring.clipLength(12, 6))
        assertEquals(2, Scoring.clipLength(4, 9))
        assertEquals(2, Scoring.clipLength(4, 30))
    }

    @Test
    fun accuracyAndProgress() {
        assertEquals(0, Scoring.accuracy(0, 0))
        assertEquals(70, Scoring.accuracy(7, 10))
        assertEquals(0f, Scoring.levelProgress(0), 0.0001f)
        assertEquals(0.5f, Scoring.levelProgress(500), 0.0001f)
        assertEquals(1f, Scoring.levelProgress(25000), 0.0001f)
    }
}
