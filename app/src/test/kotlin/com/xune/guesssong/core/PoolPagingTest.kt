package com.xune.guesssong.core

import com.xune.guesssong.data.Http
import com.xune.guesssong.data.TracksPageDto
import com.xune.guesssong.game.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 曲库分页换算的单测（纯计算，不碰网络）。
 *
 * 这层算法负责「网关池子有 N 首 → 客户端翻几页」，算错会直接表现为
 * 「曲库明明很大却总在打同几十首歌」或者「开局狂发几百个请求」。
 */
class PoolPagingTest {
    private val pageSize = GameEngine.POOL_PAGE_SIZE
    private val maxPages = GameEngine.POOL_PAGES_PER_CATEGORY

    @Test
    fun `按池子规模精确算页数`() {
        // 1514 首 / 每页 200 → 8 页（最后一页只有 114 首，仍要翻）
        assertEquals(8, GameEngine.pagesNeeded(1514, pageSize, maxPages))
        // 刚好整除
        assertEquals(5, GameEngine.pagesNeeded(1000, pageSize, maxPages))
        // 1 首也至少翻 1 页
        assertEquals(1, GameEngine.pagesNeeded(1, pageSize, maxPages))
    }

    @Test
    fun `池子未知时按上限翻`() {
        // 老网关不返回 pool_total（=0），宁可多翻也不能截断
        assertEquals(maxPages, GameEngine.pagesNeeded(0, pageSize, maxPages))
        assertEquals(maxPages, GameEngine.pagesNeeded(-5, pageSize, maxPages))
    }

    @Test
    fun `超过上限按上限截断（失败用例：不能让页数无限涨）`() {
        assertEquals(maxPages, GameEngine.pagesNeeded(50_000, pageSize, maxPages))
    }

    @Test
    fun `非法参数返回_0_页而不是崩掉（失败用例）`() {
        assertEquals(0, GameEngine.pagesNeeded(1000, 0, maxPages))
        assertEquals(0, GameEngine.pagesNeeded(1000, pageSize, 0))
        assertEquals(0, GameEngine.pagesNeeded(1000, -1, -1))
    }

    @Test
    fun `一页能装下整个池时只翻一页`() {
        assertEquals(1, GameEngine.pagesNeeded(120, pageSize, maxPages))
    }

    @Test
    fun `pool_total_能被正确解析（老网关缺字段时回落_0）`() {
        val withPool = Http.json.decodeFromString<TracksPageDto>(
            """{"total":2,"offset":0,"has_more":true,"pool_total":1514,"tracks":[]}""",
        )
        assertEquals(1514, withPool.poolTotal)
        assertTrue(withPool.hasMore)

        val noPool = Http.json.decodeFromString<TracksPageDto>(
            """{"total":2,"offset":0,"has_more":false,"tracks":[]}""",
        )
        assertEquals(0, noPool.poolTotal)
    }
}
