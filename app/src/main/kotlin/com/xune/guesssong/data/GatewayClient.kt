package com.xune.guesssong.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/** /tracks/{id}/sources 的返回：可播音频源 + QQ 音乐歌曲页链接 + 歌词行（均可能为空） */
data class GateSources(
    val sources: List<AudioSource>,
    val qqMusicUrl: String = "",
    val lyrics: List<LyricLine> = emptyList(),
)

class ApiException(
    val code: String,
    message: String,
    val retryable: Boolean = false,
    val httpStatus: Int = 0,
) : Exception(message)

object Http {
    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = true
    }

    fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        // 网关首次冷启动某分类的曲目列表可能要 10 秒以上，读超时放宽
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
}

/**
 * 猜歌网关（guess-song-gateway）客户端。
 * 端点与密钥通过 [endpoint] 实时读取，设置页修改后立即生效。
 */
class GatewayClient(
    private val endpoint: () -> Endpoint,
    private val http: OkHttpClient = Http.defaultClient(),
) {
    private val json = Http.json

    suspend fun health(): HealthDto = request("/health", auth = false, maxAttempts = 1)

    suspend fun categories(): List<CategoryDto> = request<CategoriesDto>("/categories").categories

    suspend fun tracks(
        category: String? = null,
        artist: String? = null,
        limit: Int = 100,
        offset: Int = 0,
        lyrics: Boolean = false,
    ): TracksPageDto {
        val params = buildMap {
            if (!category.isNullOrBlank()) put("category", category)
            if (!artist.isNullOrBlank()) put("artist", artist)
            put("limit", limit.toString())
            put("offset", offset.toString())
            put("audio", "false")
            // 建题库只要元数据：网关默认会逐首抓歌词，混搭 12 分类会被拖到一两分钟
            put("lyrics", lyrics.toString())
        }
        return request("/tracks", params = params)
    }

    suspend fun sources(trackId: String): GateSources {
        val dto: SourcesDto = request("/tracks/$trackId/sources")
        val list = dto.sources
            .filter { it.url.isNotBlank() && it.isFull }
            .sortedBy { it.priority }
            .map { AudioSource(url = it.url, label = sourceLabel(it)) }
        return GateSources(sources = list, qqMusicUrl = dto.qqMusicUrl, lyrics = dto.lyricLines)
    }

    suspend fun artists(search: String): List<ArtistDto> {
        val dto: ArtistsDto = request("/artists", params = mapOf("search" to search, "limit" to "20"))
        return dto.artists
    }

    private suspend inline fun <reified T> request(
        path: String,
        params: Map<String, String> = emptyMap(),
        auth: Boolean = true,
        maxAttempts: Int = 3,
    ): T = requestWithCodec(path, params, auth, maxAttempts) { body ->
        json.decodeFromString<T>(body)
    }

    private suspend fun <T> requestWithCodec(
        path: String,
        params: Map<String, String>,
        auth: Boolean,
        maxAttempts: Int,
        decode: (String) -> T,
    ): T = withContext(Dispatchers.IO) {
        var attempt = 1
        var lastError: ApiException? = null
        while (attempt <= maxAttempts) {
            try {
                return@withContext executeOnce(path, params, auth, decode)
            } catch (e: ApiException) {
                lastError = e
                if (!e.retryable || attempt >= maxAttempts) throw e
            } catch (e: IOException) {
                lastError = ApiException("NETWORK", "无法连接服务器：${e.message ?: "网络错误"}", retryable = true)
                if (attempt >= maxAttempts) throw lastError
            }
            delay(400L * attempt + Random.nextLong(0, 300))
            attempt++
        }
        throw lastError ?: ApiException("UNKNOWN", "请求失败")
    }

    private fun <T> executeOnce(
        path: String,
        params: Map<String, String>,
        auth: Boolean,
        decode: (String) -> T,
    ): T {
        val endpoint = endpoint()
        val url = buildUrl(endpoint.baseUrl, path, params)
            ?: throw ApiException("BAD_URL", "服务器地址无效：${endpoint.baseUrl}")
        val builder = Request.Builder().url(url).header("User-Agent", "XunE-GuessSong-Android")
        if (auth && endpoint.apiKey.isNotBlank()) builder.header("X-API-Key", endpoint.apiKey.trim())
        val response = http.newCall(builder.build()).execute()
        response.use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) {
                val err = runCatching { json.decodeFromString<ErrorEnvelope>(body).error }.getOrNull()
                val retryable = err?.retryable ?: (resp.code == 429 || resp.code >= 500)
                throw ApiException(
                    code = err?.code ?: "HTTP_${resp.code}",
                    message = err?.message?.takeIf { it.isNotBlank() } ?: "服务器返回 HTTP ${resp.code}",
                    retryable = retryable,
                    httpStatus = resp.code,
                )
            }
            return decode(body)
        }
    }

    private fun sourceLabel(source: GatewaySource): String {
        val format = source.format.uppercase()
        val rate = source.bitrateKbps?.let { " ${it}k" }.orEmpty()
        val provider = when (source.provider) {
            "qqmusic" -> "QQ音乐"
            "netease" -> "网易云"
            else -> source.provider.ifBlank { "网易云" }
        }
        return "$provider $format$rate".trim()
    }

    companion object {
        fun buildUrl(baseUrl: String, path: String, params: Map<String, String>): HttpUrl? {
            val base = baseUrl.trim().trimEnd('/')
            if (base.isEmpty()) return null
            val url = (base + path).toHttpUrlOrNull() ?: return null
            return url.newBuilder().apply {
                for ((key, value) in params) addQueryParameter(key, value)
            }.build()
        }
    }
}
