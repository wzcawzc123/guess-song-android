package com.xune.guesssong.core

import com.xune.guesssong.data.Song
import com.xune.guesssong.game.Categories
import com.xune.guesssong.game.Item
import com.xune.guesssong.game.ReviewMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameModelsTest {
    @Test
    fun songReleaseYearIsOptionalAndBackwardCompatible() {
        val legacy = com.xune.guesssong.data.Http.json.decodeFromString<Song>("{\"id\":\"a\",\"title\":\"t\",\"artist\":\"b\"}")
        assertNull(legacy.releaseYear)
        val newer = Song(id = "x", title = "Lover", artist = "Taylor Swift", releaseYear = 2019)
        assertEquals(2019, newer.releaseYear)
    }

    @Test
    fun itemsMatchWebCosts() {
        assertEquals(30, Item.FIFTY.cost)
        assertEquals(20, Item.HINT.cost)
        assertEquals(40, Item.EXTEND.cost)
        assertEquals(90, Item.entries.sumOf { it.cost })
        assertEquals(Item.FIFTY, Item.from("fifty"))
        assertNull(Item.from("nope"))
    }

    @Test
    fun reviewModesCoverThreeSources() {
        assertEquals(listOf("wrong", "favorites", "mix"), ReviewMode.entries.map { it.key })
        assertEquals(ReviewMode.FAVORITES, ReviewMode.from("favorites"))
        assertTrue(ReviewMode.WRONG.label == "错题复习")
    }

    @Test
    fun categoryDescriptionsExist() {
        assertTrue(Categories.descOf(Categories.MIX).contains("12 个分类"))
        assertTrue(Categories.descOf("yueyu-classic").isNotEmpty())
        assertTrue(Categories.descOf(Categories.CUSTOM).isNotEmpty())
        // 兜底分类表必须与网关的 12 个分类一一对齐，且每个都有描述
        assertEquals(12, Categories.FALLBACK.size)
        for (info in Categories.FALLBACK) {
            assertTrue("分类 ${info.key} 缺描述", Categories.descOf(info.key).isNotEmpty())
        }
        assertTrue(QuestionPlannerWeightsCoverCore())
    }

    private fun QuestionPlannerWeightsCoverCore(): Boolean {
        val w = com.xune.guesssong.core.QuestionPlanner.MIX_WEIGHTS
        return w["huayu-classic"] == 4 && w["yueyu-classic"] == 3
    }
}
