package com.xune.guesssong.core

import com.xune.guesssong.data.CategoriesDto
import com.xune.guesssong.data.ErrorEnvelope
import com.xune.guesssong.data.GatewayClient
import com.xune.guesssong.data.HealthDto
import com.xune.guesssong.data.Http
import com.xune.guesssong.data.Song
import com.xune.guesssong.data.SourcesDto
import com.xune.guesssong.data.TracksPageDto
import com.xune.guesssong.data.toSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    private val json = Http.json

    @Test
    fun parsesHealth() {
        val health = json.decodeFromString<HealthDto>("""{"status":"ok","service":"guess-song-gateway","version":"1.0.2","cookie_configured":false,"extra":1}""")
        assertTrue(health.ok)
        assertEquals("1.0.2", health.version)
        assertFalse(health.cookieConfigured)
    }

    @Test
    fun parsesCategories() {
        val dto = json.decodeFromString<CategoriesDto>(
            """{"categories":[{"key":"cantonese","label":"粤语金曲","language":"cantonese","artists":["陈奕迅","Beyond"]}]}""",
        )
        assertEquals(1, dto.categories.size)
        assertEquals("粤语金曲", dto.categories[0].label)
        assertEquals(2, dto.categories[0].artists.size)
    }

    @Test
    fun parsesTracksPageAndMapsToSong() {
        val page = json.decodeFromString<TracksPageDto>(
            """
            {"total":1,"offset":0,"has_more":true,"tracks":[{
              "id":"ne_66285","title":"葡萄成熟时","artist":"陈奕迅","album":"U87",
              "duration_ms":277040,"language":"cantonese","category":"cantonese",
              "cover_url":"https://p3.music.126.net/a.jpg","audio_sources":[],
              "chorus_start_ms":46008,"chorus_end_ms":106443,"chorus_method":"lyrics",
              "external_url":"https://music.163.com/#/song?id=66285","fee":1
            }]}
            """.trimIndent(),
        )
        assertTrue(page.hasMore)
        val song = page.tracks[0].toSong("cantonese")
        assertEquals("ne_66285", song.id)
        assertEquals("葡萄成熟时", song.title)
        assertEquals("陈奕迅", song.artist)
        assertEquals(277_040L, song.durationMs)
        assertEquals(46_008L, song.chorusStartMs)
        assertEquals("cantonese", song.category)
        assertEquals(Song.PROVIDER_GATEWAY, song.provider)
        assertFalse(song.isPreviewOnly)
    }

    @Test
    fun parsesErrorEnvelope() {
        val err = json.decodeFromString<ErrorEnvelope>(
            """{"error":{"code":"NO_PLAYABLE_SOURCE","message":"无可用完整音源","retryable":false}}""",
        )
        assertEquals("NO_PLAYABLE_SOURCE", err.error.code)
        assertFalse(err.error.retryable)
        assertTrue(err.error.message.contains("完整音源"))
    }

    @Test
    fun parsesSources() {
        val dto = json.decodeFromString<SourcesDto>(
            """{"sources":[{"url":"https://a/b.mp3","format":"mp3","bitrate_kbps":320,"is_full":true,"priority":1},{"url":"https://a/c.mp3","format":"mp3","is_full":false,"priority":0}]}""",
        )
        assertEquals(2, dto.sources.size)
        assertEquals(320, dto.sources[0].bitrateKbps)
        assertFalse(dto.sources[1].isFull)
    }

    @Test
    fun buildsGatewayUrls() {
        val url = GatewayClient.buildUrl("http://127.0.0.1:9101/", "/tracks", mapOf("category" to "cantonese", "limit" to "100"))
        assertEquals("http://127.0.0.1:9101/tracks?category=cantonese&limit=100", url.toString())
        assertEquals(null, GatewayClient.buildUrl("not a url", "/tracks", emptyMap()))
    }
}
