package com.xune.guesssong.core

import com.xune.guesssong.data.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongTextTest {
    @Test
    fun normalizeStripsPunctuationAndSpaces() {
        assertEquals("光辉岁月", SongText.normalize(" 光辉-岁月！"))
        assertEquals("taylorswift", SongText.normalize("Taylor Swift"))
        assertEquals("", SongText.normalize(null))
    }

    @Test
    fun songKeyCombinesTitleAndArtist() {
        assertEquals("葡萄成熟时|陈奕迅", SongText.songKey("葡萄成熟时", "陈奕迅"))
        assertTrue(SongText.songKey("A", "B") != SongText.songKey("A", "C"))
    }

    @Test
    fun simScoreHandlesTraditionalAndPunctuation() {
        assertTrue(SongText.simScore("光辉岁月", "光輝歲月") >= 0.5)
        assertEquals(1.0, SongText.simScore("Hello!", "hello"), 0.0001)
        assertEquals(0.0, SongText.simScore("", "hello"), 0.0001)
    }

    @Test
    fun sameSongTitleMatchesVariantsButNotDifferentSongs() {
        assertTrue(SongText.sameSongTitle("光辉岁月", "光辉岁月 (Live)"))
        assertTrue(SongText.sameSongTitle("Hello", "hello"))
        assertFalse(SongText.sameSongTitle("光辉岁月", "海阔天空"))
        assertFalse(SongText.sameSongTitle("", "海阔天空"))
    }

    @Test
    fun artistMatchesSplitsCollaborators() {
        assertTrue(SongText.artistMatches("周杰伦/Jay Chou", "周杰伦"))
        assertTrue(SongText.artistMatches("陈奕迅、杨千嬅", "杨千嬅"))
        assertFalse(SongText.artistMatches("林俊杰", "周杰伦"))
    }

    @Test
    fun hasCjkDetectsChinese() {
        assertTrue(SongText.hasCJK("葡萄成熟时"))
        assertFalse(SongText.hasCJK("Taylor Swift"))
    }

    @Test
    fun canonicalTitleStripsVariantSuffixes() {
        assertEquals("后来", SongText.canonicalTitle("后来 (Live)"))
        assertEquals("海阔天空", SongText.canonicalTitle("海阔天空-现场版"))
        assertEquals("平凡之路", SongText.canonicalTitle("平凡之路live"))
        assertEquals("暧昧", SongText.canonicalTitle("暧昧 (钢琴版)"))
        assertEquals("朋友", SongText.canonicalTitle("朋友 (Live版)"))
        assertEquals("约定", SongText.canonicalTitle("约定 (粤语版)"))
    }

    @Test
    fun canonicalTitleKeepsRealTitles() {
        // 恰好含关键词的英文歌名不能被剥空
        assertEquals("Alive", SongText.canonicalTitle("Alive"))
        assertEquals("Demon", SongText.canonicalTitle("Demon"))
        // 无版本修饰的原名原样保留
        assertEquals("红豆", SongText.canonicalTitle("红豆"))
        // 年份后缀不是版本修饰
        assertEquals("光辉岁月2013", SongText.canonicalTitle("光辉岁月2013"))
        // 括号里没有版本词时不剥
        assertEquals("孤勇者 (英雄联盟动画)", SongText.canonicalTitle("孤勇者 (英雄联盟动画)"))
    }

    @Test
    fun canonicalKeyMergesVariants() {
        assertEquals(
            SongText.canonicalKey("后来 (Live)", "陈奕迅"),
            SongText.canonicalKey("后来", "陈奕迅"),
        )
        assertEquals(
            SongText.canonicalKey("海阔天空-现场版", "Beyond"),
            SongText.canonicalKey("海阔天空", "Beyond"),
        )
    }

    @Test
    fun songKeyPropertyUsesCanonicalKey() {
        // Song.songKey 已切换到同曲键：变体与原版归并成同一个 key
        val a = Song(id = "t1", title = "后来 (Live)", artist = "陈奕迅")
        val b = Song(id = "t2", title = "后来", artist = "陈奕迅")
        assertEquals(a.songKey, b.songKey)
    }

    /** 合作曲换个歌手顺序必须仍是同一首，否则一局里会各抽一次 → 看起来就是重复。 */
    @Test
    fun canonicalKeyIgnoresArtistOrder() {
        assertEquals(
            SongText.canonicalKey("好心分手", "卢巧音 / 王力宏"),
            SongText.canonicalKey("好心分手", "王力宏 / 卢巧音"),
        )
        assertEquals(
            SongText.canonicalKey("今天你要嫁给我", "陶喆/蔡依林"),
            SongText.canonicalKey("今天你要嫁给我", "蔡依林、陶喆"),
        )
    }
}
