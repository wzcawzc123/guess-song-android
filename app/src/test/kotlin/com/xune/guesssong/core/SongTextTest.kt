package com.xune.guesssong.core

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
}
