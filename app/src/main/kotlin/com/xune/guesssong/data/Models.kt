package com.xune.guesssong.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 歌曲（App 内部统一模型，网关曲目与 iTunes 试听曲目都归到这里） */
@Serializable
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val coverUrl: String = "",
    val externalUrl: String = "",
    /** QQ 音乐歌曲页外链（网关匹配到 QQ 曲库时才有） */
    val qqMusicUrl: String = "",
    val durationMs: Long? = null,
    val chorusStartMs: Long? = null,
    val chorusEndMs: Long? = null,
    /** "gateway"（网易云元数据 + 完整音源）或 "itunes"（公开试听） */
    val provider: String = PROVIDER_GATEWAY,
    val previewUrl: String? = null,
    val category: String? = null,
    /** 发行年份（iTunes 提供；网关曲目暂无） */
    val releaseYear: Int? = null,
) {
    val songKey: String get() = com.xune.guesssong.core.SongText.canonicalKey(title, artist)
    val isPreviewOnly: Boolean get() = provider == PROVIDER_ITUNES

    companion object {
        const val PROVIDER_GATEWAY = "gateway"
        const val PROVIDER_ITUNES = "itunes"
    }
}

/** 一行歌词（带绝对时间戳，揭晓卡卡拉OK滚动用） */
@Serializable
data class LyricLine(
    val ms: Long = 0L,
    val text: String = "",
)

/** 一个可播音频源 */
@Serializable
data class AudioSource(
    val url: String,
    val label: String,
)

@Serializable
data class Endpoint(
    val baseUrl: String = "",
    val apiKey: String = "",
)

// ---------- 网关 DTO ----------

@Serializable
data class HealthDto(
    val status: String = "",
    val version: String = "",
    @SerialName("cookie_configured") val cookieConfigured: Boolean = false,
    @SerialName("qq_configured") val qqConfigured: Boolean = false,
    @SerialName("ephemeral_key") val ephemeralKey: Boolean = false,
) {
    val ok: Boolean get() = status == "ok"
}

@Serializable
data class CategoryDto(
    val key: String,
    val label: String,
    val language: String = "",
    val artists: List<String> = emptyList(),
)

@Serializable
data class CategoriesDto(
    val categories: List<CategoryDto> = emptyList(),
)

@Serializable
data class GatewayTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    @SerialName("duration_ms") val durationMs: Long? = null,
    /** 发行年份：网关 /tracks 会带上（猜年代玩法必需） */
    @SerialName("release_year") val releaseYear: Int? = null,
    val language: String = "",
    val category: String = "",
    @SerialName("cover_url") val coverUrl: String = "",
    @SerialName("chorus_start_ms") val chorusStartMs: Long? = null,
    @SerialName("chorus_end_ms") val chorusEndMs: Long? = null,
    @SerialName("external_url") val externalUrl: String = "",
    @SerialName("qq_music_url") val qqMusicUrl: String = "",
    val fee: Int = 0,
)

@Serializable
data class TracksPageDto(
    /** 本页返回的曲目数（不是曲池总量） */
    val total: Int = 0,
    val offset: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    /** 曲池总规模（网关给歌单驱动分类附带的字段，用于决定要翻几页） */
    @SerialName("pool_total") val poolTotal: Int = 0,
    val tracks: List<GatewayTrack> = emptyList(),
)

@Serializable
data class GatewaySource(
    val url: String,
    val format: String = "",
    @SerialName("bitrate_kbps") val bitrateKbps: Int? = null,
    @SerialName("is_full") val isFull: Boolean = true,
    val priority: Int = 99,
    /** 音频源提供方：netease / qqmusic */
    val provider: String = "netease",
    @SerialName("expires_at") val expiresAt: String? = null,
)

@Serializable
data class SourcesDto(
    val sources: List<GatewaySource> = emptyList(),
    @SerialName("qq_music_url") val qqMusicUrl: String = "",
    @SerialName("lyric_lines") val lyricLines: List<LyricLine> = emptyList(),
)

@Serializable
data class ArtistDto(
    val id: String = "",
    val name: String = "",
    val aliases: List<String> = emptyList(),
    val categories: List<String> = emptyList(),
)

@Serializable
data class ArtistsDto(
    val total: Int = 0,
    val artists: List<ArtistDto> = emptyList(),
)

@Serializable
data class ErrorBody(
    val code: String = "UNKNOWN",
    val message: String = "",
    val retryable: Boolean = false,
)

@Serializable
data class ErrorEnvelope(
    val error: ErrorBody = ErrorBody(),
)

fun GatewayTrack.toSong(fallbackCategory: String? = null): Song = Song(
    id = id,
    title = title,
    artist = artist,
    album = album,
    coverUrl = coverUrl,
    externalUrl = externalUrl,
    qqMusicUrl = qqMusicUrl,
    durationMs = durationMs,
    releaseYear = releaseYear,
    chorusStartMs = chorusStartMs,
    chorusEndMs = chorusEndMs,
    provider = Song.PROVIDER_GATEWAY,
    category = category.ifEmpty { fallbackCategory.orEmpty() }.ifEmpty { null },
)
