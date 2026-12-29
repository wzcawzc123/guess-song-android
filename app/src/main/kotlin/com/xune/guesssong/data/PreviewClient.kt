package com.xune.guesssong.data

import com.xune.guesssong.core.SongText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * 公开试听兜底：iTunes Search API 与 Deezer 公开接口的 30 秒试听。
 * 网关未登录 VIP（或完整音源不可用）时，App 用这里的试听继续出题。
 */
class PreviewClient(private val http: OkHttpClient = Http.defaultClient()) {
    private val json: Json = Http.json

    @Serializable
    private data class ItunesEnvelope(val results: List<ItunesTrack> = emptyList())

    @Serializable
    private data class ItunesTrack(
        val trackId: Long? = null,
        val trackName: String? = null,
        val artistName: String? = null,
        val collectionName: String? = null,
        val artworkUrl100: String? = null,
        val previewUrl: String? = null,
        val trackViewUrl: String? = null,
        val trackTimeMillis: Long? = null,
        val releaseDate: String? = null,
    )

    @Serializable
    private data class DeezerEnvelope(val data: List<DeezerTrack> = emptyList())

    @Serializable
    private data class DeezerTrack(
        val title: String? = null,
        val preview: String? = null,
    )

    /** 给指定歌曲找可用的试听源（iTunes 优先，Deezer 兜底），按可信度排序 */
    suspend fun previewSources(song: Song): List<AudioSource> {
        val out = mutableListOf<AudioSource>()
        fun add(url: String?, label: String) {
            if (!url.isNullOrBlank() && out.none { it.url == url }) out += AudioSource(url, label)
        }
        add(song.previewUrl, "Apple 试听")

        val cjk = SongText.hasCJK(song.title)
        if (out.isEmpty()) {
            val results = runCatching { search("${song.artist} ${song.title}", if (cjk) "tw" else "us", 8) }
                .getOrDefault(emptyList())
            val best = results
                .filter { !it.previewUrl.isNullOrBlank() && SongText.simScore(song.title, it.trackName) >= 0.7 }
                .maxByOrNull { SongText.simScore(song.title, it.trackName) }
            add(best?.previewUrl, "Apple 试听")
        }
        if (out.isEmpty()) {
            // 按歌名在多个商店区搜同名曲（简繁差异用相似度容忍）
            for (country in listOf("hk", "tw", "cn", "us", "gb")) {
                val results = runCatching { search(song.title, country, 10) }.getOrDefault(emptyList())
                val hit = results.firstOrNull {
                    !it.previewUrl.isNullOrBlank() && SongText.simScore(it.trackName, song.title) >= 0.7
                }
                if (hit != null) {
                    add(hit.previewUrl, "Apple ${country.uppercase()} 区")
                    break
                }
            }
        }
        if (out.size < 2) {
            val results = runCatching { deezerSearch("${song.artist} ${song.title}") }.getOrDefault(emptyList())
            val hit = results.firstOrNull {
                !it.preview.isNullOrBlank() && (
                    SongText.normalize(it.title) == SongText.normalize(song.title) ||
                        SongText.sameSongTitle(it.title, song.title)
                    )
            }
            add(hit?.preview, "Deezer 试听")
        }
        return out.take(4)
    }

    /** 自选歌手：按歌手名搜公开试听曲目（网关查不到该歌手时使用） */
    suspend fun artistSongs(artist: String, limit: Int = 50): List<Song> {
        val cjkArtist = SongText.hasCJK(artist)
        val results = search(artist, if (cjkArtist) "tw" else "us", limit.coerceIn(10, 200))
        val byKey = LinkedHashMap<String, Song>()
        for (track in results) {
            val title = track.trackName ?: continue
            val artistName = track.artistName ?: continue
            val preview = track.previewUrl ?: continue
            if (cjkArtist && !SongText.hasCJK(title)) continue
            val song = Song(
                id = "it_${track.trackId ?: SongText.songKey(title, artistName)}",
                title = title,
                artist = artistName,
                album = track.collectionName.orEmpty(),
                coverUrl = (track.artworkUrl100 ?: "").replace("100x100", "600x600"),
                externalUrl = track.trackViewUrl.orEmpty(),
                durationMs = track.trackTimeMillis,
                provider = Song.PROVIDER_ITUNES,
                previewUrl = preview,
                releaseYear = track.releaseDate?.take(4)?.toIntOrNull(),
            )
            byKey.putIfAbsent(song.songKey, song)
        }
        return byKey.values.toList()
    }

    private suspend fun search(term: String, country: String, limit: Int): List<ItunesTrack> = withContext(Dispatchers.IO) {
        val url = "https://itunes.apple.com/search".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("term", term)
            .addQueryParameter("media", "music")
            .addQueryParameter("entity", "song")
            .addQueryParameter("limit", limit.toString())
            .addQueryParameter("country", country)
            .build()
        val request = Request.Builder().url(url).header("User-Agent", "XunE-GuessSong-Android").build()
        val response = http.newCall(request).execute()
        response.use {
            if (!it.isSuccessful) throw IOException("iTunes HTTP ${it.code}")
            json.decodeFromString<ItunesEnvelope>(it.body.string()).results
        }
    }

    private suspend fun deezerSearch(term: String): List<DeezerTrack> = withContext(Dispatchers.IO) {
        val url = "https://api.deezer.com/search".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("q", term)
            .addQueryParameter("limit", "5")
            .build()
        val request = Request.Builder().url(url).header("User-Agent", "XunE-GuessSong-Android").build()
        val response = http.newCall(request).execute()
        response.use {
            if (!it.isSuccessful) throw IOException("Deezer HTTP ${it.code}")
            json.decodeFromString<DeezerEnvelope>(it.body.string()).data
        }
    }
}
