package com.xune.guesssong.core

import com.xune.guesssong.data.GameStats
import com.xune.guesssong.data.HistoryEntry
import com.xune.guesssong.data.PersistedGame
import com.xune.guesssong.data.SavedSong
import com.xune.guesssong.data.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 成就全部由 PersistedGame 现算：这里锁住每条的阈值边界。 */
class AchievementsTest {

    private fun state(
        stats: GameStats = GameStats(),
        history: List<HistoryEntry> = emptyList(),
        favorites: List<SavedSong> = emptyList(),
    ) = PersistedGame(stats = stats, history = history, favorites = favorites)

    private fun fav(n: Int) = List(n) { i ->
        SavedSong(key = "k$i", song = Song(id = "s$i", title = "标题$i", artist = "歌手$i"))
    }

    private fun entry(total: Int, correct: Int) = HistoryEntry(
        at = 0L, label = "测试", difficulty = "简单", score = 0, correct = correct, total = total,
    )

    private fun ach(id: String) = Achievements.ALL.first { it.id == id }

    @Test fun `十条成就 id 唯一`() {
        assertEquals(10, Achievements.ALL.size)
        assertEquals(10, Achievements.ALL.map { it.id }.toSet().size)
    }

    @Test fun `空存档没有任何成就解锁`() {
        assertEquals(0, Achievements.unlockedCount(state()))
        assertTrue(Achievements.ALL.none { it.unlocked(state()) })
    }

    @Test fun `首局与十局阈值`() {
        assertTrue(ach("first_run").unlocked(state(stats = GameStats(runs = 1))))
        assertFalse(ach("runs_10").unlocked(state(stats = GameStats(runs = 9))))
        assertTrue(ach("runs_10").unlocked(state(stats = GameStats(runs = 10))))
    }

    @Test fun `累计积分两条线与进度截断`() {
        assertFalse(ach("score_1000").unlocked(state(stats = GameStats(totalScore = 999))))
        assertTrue(ach("score_1000").unlocked(state(stats = GameStats(totalScore = 1000))))
        assertFalse(ach("score_5000").unlocked(state(stats = GameStats(totalScore = 4999))))

        // progress 截断到 goal，不溢出
        val big = state(stats = GameStats(totalScore = 99999))
        assertEquals(1000, ach("score_1000").progress(big))
        assertEquals(5000, ach("score_5000").progress(big))
    }

    @Test fun `连击与无尽最高`() {
        assertTrue(ach("streak_5").unlocked(state(stats = GameStats(bestStreak = 5))))
        assertFalse(ach("streak_5").unlocked(state(stats = GameStats(bestStreak = 4))))
        assertTrue(ach("endless_10").unlocked(state(stats = GameStats(endlessBest = 10))))
    }

    @Test fun `满分时刻要求整局十题全对`() {
        assertFalse(ach("perfect").unlocked(state(history = listOf(entry(total = 10, correct = 9)))))
        assertFalse(ach("perfect").unlocked(state(history = listOf(entry(total = 5, correct = 5)))))
        assertTrue(ach("perfect").unlocked(state(history = listOf(entry(total = 10, correct = 10)))))
    }

    @Test fun `每日与复习移出`() {
        assertTrue(ach("daily_1").unlocked(state(stats = GameStats(dailyRuns = 1))))
        assertTrue(ach("moved_out_10").unlocked(state(stats = GameStats(movedOut = 10))))
    }

    @Test fun `收藏五首`() {
        assertFalse(ach("fav_5").unlocked(state(favorites = fav(4))))
        assertTrue(ach("fav_5").unlocked(state(favorites = fav(5))))
        assertEquals(5, ach("fav_5").progress(state(favorites = fav(9))))
    }

    @Test fun `多项达标时解锁数累加`() {
        val s = state(
            stats = GameStats(runs = 10, totalScore = 1200, bestStreak = 5, dailyRuns = 1),
            history = listOf(entry(total = 10, correct = 10)),
            favorites = fav(5),
        )
        // first_run + runs_10 + score_1000 + streak_5 + perfect + daily_1 + fav_5
        assertEquals(7, Achievements.unlockedCount(s))
    }
}
