package com.xune.guesssong.core

import com.xune.guesssong.data.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameModeTest {

    private fun song(title: String, artist: String, year: Int? = null) = Song(
        id = "ne_${title.hashCode()}",
        title = title,
        artist = artist,
        releaseYear = year,
    )

    @Test
    fun modesHaveDistinctKeysAndHints() {
        assertEquals(listOf("title", "artist", "era", "intro", "lyric"), GameMode.entries.map { it.key })
        assertEquals(GameMode.TITLE, GameMode.from("title"))
        assertEquals(GameMode.ARTIST, GameMode.from("artist"))
        assertEquals(GameMode.ERA, GameMode.from("era"))
        // 未知 key 回落猜歌名，老配置不会因为新枚举炸掉
        assertEquals(GameMode.TITLE, GameMode.from("nope"))
        assertEquals(GameMode.TITLE, GameMode.from(null))
    }

    @Test
    fun hintsFollowModeNoun() {
        assertTrue(GameMode.TITLE.playHint().contains("歌名"))
        assertTrue(GameMode.ARTIST.playHint().contains("歌手"))
        assertTrue(GameMode.ERA.playHint().contains("年代"))
        // 四句提示都要带上对应名词，避免「选项已揭示，选一个歌名吧」出现在猜年代局里
        for (m in GameMode.entries) {
            assertTrue(m.playingHint(), m.playingHint().contains(m.optionNoun))
            assertTrue(m.endedHint(), m.endedHint().contains(m.optionNoun))
            assertTrue(m.revealedHint(), m.revealedHint().contains(m.optionNoun))
        }
    }

    // ---------- 猜年代 ----------

    @Test
    fun eraBucketLookup() {
        assertEquals("90 年代", EraPlanner.bucketOf(1993)?.short)
        assertEquals("00 年代", EraPlanner.bucketOf(2003)?.short)
        assertEquals("70 年代及以前", EraPlanner.bucketOf(1975)?.short)
        // 1960 也落在「70 年代及以前」桶里（from=1900），不是 null
        assertEquals("70 年代及以前", EraPlanner.bucketOf(1960)?.short)
        assertEquals("2020 年代", EraPlanner.bucketOf(2021)?.short)
        assertNull("没有年份出不了年代题", EraPlanner.bucketOf(null))
        // 超出桶范围的历史年份（早于 1900）才算超纲
        assertNull(EraPlanner.bucketOf(1850))
    }

    @Test
    fun eraOptionsAlwaysFourAndContainCorrect() {
        val rnd = Random(42)
        for (bucket in EraPlanner.BUCKETS) {
            repeat(30) {
                val (options, idx) = EraPlanner.makeOptions(bucket, rnd)
                assertEquals(4, options.size)
                assertEquals(4, options.toSet().size)
                assertTrue(options[idx] == bucket.short)
            }
        }
    }

    @Test
    fun eraDistractorsAreNeighboursFirst() {
        // 90 年代的正确项：干扰项应是 80、00（相邻）全取 + 一个远端（70 或 2020）。
        // 正确做法就是「相邻全取」，这样相邻项稳定占干扰项的 2/3。
        val bucket = EraPlanner.BUCKETS.first { it.short == "90 年代" }
        val rnd = Random(7)
        repeat(100) {
            val (options, idx) = EraPlanner.makeOptions(bucket, rnd)
            val others = options.filterIndexed { i, _ -> i != idx }
            assertTrue("相邻年代应全在干扰项里: $others", "80 年代" in others)
            assertTrue("相邻年代应全在干扰项里: $others", "00 年代" in others)
            // 第三个干扰必须是远端年代（90 的 ±2 = 70 年代及以前 / 10 年代），不能是别的桶
            val third = others.first { it != "80 年代" && it != "00 年代" }
            assertTrue("第三个干扰应为远端年代: $third", third == "70 年代及以前" || third == "10 年代")
        }
    }

    @Test
    fun eraOptionsHandlesBucketEdges() {
        // 最早的桶没有 idx-1 / idx-2，只能往后取，仍要凑满 4 个不重复选项
        val first = EraPlanner.BUCKETS.first()
        repeat(30) {
            val (options, idx) = EraPlanner.makeOptions(first, Random(it))
            assertEquals(4, options.size)
            assertEquals(4, options.toSet().size)
            assertEquals(first.short, options[idx])
        }
        val last = EraPlanner.BUCKETS.last()
        repeat(30) {
            val (options, idx) = EraPlanner.makeOptions(last, Random(it))
            assertEquals(4, options.size)
            assertEquals(4, options.toSet().size)
            assertEquals(last.short, options[idx])
        }
    }

    @Test
    fun eraCanQuizOnlyWhenYearKnown() {
        assertTrue(EraPlanner.canQuiz(song("海阔天空", "Beyond", 1993)))
        assertFalse(EraPlanner.canQuiz(song("无年份", "某人", null)))
    }

    // ---------- 猜歌手 ----------

    @Test
    fun artistOptionsAvoidSameAndCollaborators() {
        val correct = song("小酒窝", "林俊杰 / 蔡卓妍", 2008)
        val pool = listOf(
            correct,
            song("江南", "林俊杰"),            // 同一歌手 → 必须排除
            song("下一站天后", "Twins"),        // 合法干扰项
            song("富士山下", "陈奕迅"),
            song("千千阕歌", "陈慧娴"),
            song("海阔天空", "Beyond"),
        )
        repeat(40) { seed ->
            val (options, idx) = ArtistPlanner.makeOptions(correct, pool, Random(seed))
            assertEquals(4, options.size)
            assertTrue("正确项应在选项内", options[idx] == "林俊杰")
            assertFalse("合作者不应作为干扰项", "蔡卓妍" in options)
            assertEquals(4, options.toSet().size)
        }
    }

    @Test
    fun artistOptionsFailWhenPoolTooSmall() {
        val correct = song("甲", "歌手A")
        val pool = listOf(correct, song("乙", "歌手A"))
        val (options, idx) = ArtistPlanner.makeOptions(correct, pool, Random(1))
        assertTrue(options.isEmpty())
        assertEquals(-1, idx)
    }

    @Test
    fun artistSplitAndDisplay() {
        assertEquals(listOf("周杰伦", "费玉清"), ArtistPlanner.splitArtists("周杰伦 / 费玉清"))
        assertEquals(listOf("A", "B", "C"), ArtistPlanner.splitArtists("A、B、C"))
        assertEquals("周杰伦", ArtistPlanner.displayArtist("周杰伦 / 费玉清"))
        assertEquals("", ArtistPlanner.displayArtist("  "))
        assertTrue(ArtistPlanner.canQuiz(song("x", "某人")))
        assertFalse(ArtistPlanner.canQuiz(song("x", "")))
    }

    @Test
    fun questionCorrectAnswerFollowsMode() {
        // 猜歌名：正确答案就是歌名
        val titleQ = com.xune.guesssong.game.Question(
            song = song("海阔天空", "Beyond", 1993),
            sources = emptyList(),
            options = listOf("海阔天空", "光辉岁月", "真的爱你", "喜欢你"),
            correctIndex = 0,
            mode = GameMode.TITLE,
            guessStartSec = 0.0,
            clipSeconds = 8,
            chorusStartSec = 0.0,
            chorusSeconds = 60.0,
            fullLength = true,
        )
        assertEquals("海阔天空", titleQ.correctAnswer)

        // 猜歌手：正确答案是歌手，不是歌名
        val artistQ = titleQ.copy(
            options = listOf("Beyond", "张国荣", "李克勤", "陈慧娴"),
            correctIndex = 0,
            mode = GameMode.ARTIST,
        )
        assertEquals("Beyond", artistQ.correctAnswer)

        // 猜年代：正确答案是年代区间
        val eraQ = titleQ.copy(
            options = listOf("90 年代", "80 年代", "00 年代", "70 年代及以前"),
            correctIndex = 0,
            mode = GameMode.ERA,
        )
        assertEquals("90 年代", eraQ.correctAnswer)
        assertNotNull(eraQ.correctAnswer)
    }
}
