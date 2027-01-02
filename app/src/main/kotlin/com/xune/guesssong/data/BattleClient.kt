package com.xune.guesssong.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@Serializable
data class BattlePlayer(
    val joined: Boolean = false,
    val name: String = "",
    val avatar: String = "",
    val score: Int = 0,
    val online: Boolean = false,
)

@Serializable
data class BattlePlayers(
    val host: BattlePlayer = BattlePlayer(),
    val guest: BattlePlayer = BattlePlayer(),
)

@Serializable
data class BattleSideResult(
    val choice: Int = -1,
    val elapsedMs: Long = 0L,
    val correct: Boolean = false,
    val points: Int = 0,
)

@Serializable
data class BattleQuestion(
    val song: Song,
    val sources: List<AudioSource> = emptyList(),
    val lyrics: List<LyricLine> = emptyList(),
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val mode: String = "title",
    val guessStartSec: Double = 0.0,
    val clipSeconds: Int = 12,
    val chorusStartSec: Double = 0.0,
    val chorusSeconds: Double = 60.0,
    val fullLength: Boolean = true,
)

/** 对战表情（服务端只存 emotion key，不接受自由文字） */
@Serializable
data class BattleReaction(
    val id: Long = 0L,
    val side: String = "",
    val kind: String = "",
    val round: Int = 0,
)

@Serializable
data class BattleState(
    val ok: Boolean = false,
    val code: String = "",
    val side: String? = null,
    val phase: String = "lobby",
    @SerialName("inLobby") val inLobby: Map<String, Boolean> = emptyMap(),
    @SerialName("serverNow") val serverNow: Long = 0L,
    @SerialName("phaseEndsAt") val phaseEndsAt: Long = 0L,
    val round: Int = 0,
    @SerialName("totalRounds") val totalRounds: Int = 10,
    val rounds: Int = 10,
    val mode: String = "title",
    val difficulty: String = "easy",
    @SerialName("categoryKey") val categoryKey: String = "mix",
    val artists: List<String> = emptyList(),
    val players: BattlePlayers = BattlePlayers(),
    @SerialName("answeredSelf") val answeredSelf: Boolean = false,
    @SerialName("opponentAnswered") val opponentAnswered: Boolean = false,
    @SerialName("roundResult") val roundResult: Map<String, BattleSideResult>? = null,
    @SerialName("allResults") val allResults: Map<Int, Map<String, BattleSideResult>>? = null,
    val questions: List<BattleQuestion> = emptyList(),
    /** 最近的表情（按 id 游标消费，避免轮询重复播放） */
    val reactions: List<BattleReaction> = emptyList(),
    val token: String = "",
)

class BattleClient(
    private val endpoint: () -> Endpoint,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Http.json
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    private suspend fun post(path: String, payload: String): BattleState = withContext(Dispatchers.IO) {
        val ep = endpoint()
        val base = ep.baseUrl.trimEnd('/')
        val req = Request.Builder()
            .url("$base$path")
            .header("X-API-Key", ep.apiKey.trim())
            .post(payload.toRequestBody(mediaType))
            .build()
        http.newCall(req).execute().use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) {
                val err = runCatching { json.decodeFromString<ErrorEnvelope>(body).error }.getOrNull()
                throw BattleApiException(err?.code ?: "HTTP_${resp.code}", err?.message ?: "服务器返回 HTTP ${resp.code}")
            }
            json.decodeFromString<BattleState>(body)
        }
    }

    private fun obj(vararg pairs: Pair<String, Any>): String = buildJsonObject {
        for ((k, v) in pairs) {
            when (v) {
                is String -> put(k, JsonPrimitive(v))
                is Int -> put(k, JsonPrimitive(v))
                is Long -> put(k, JsonPrimitive(v))
            }
        }
    }.toString()

    suspend fun create(hostName: String, avatar: String, mode: String, categoryKey: String, rounds: Int, artists: List<String>): BattleState {
        val arr = json.encodeToString(artists)
        return post("/battle/create", """{"hostName":${JsonPrimitive(hostName)},"avatar":${JsonPrimitive(avatar)},"mode":${JsonPrimitive(mode)},"categoryKey":${JsonPrimitive(categoryKey)},"rounds":$rounds,"artists":$arr}""")
    }

    suspend fun join(code: String, name: String, avatar: String, token: String = ""): BattleState =
        post("/battle/join", obj("code" to code.trim(), "name" to name, "avatar" to avatar, "token" to token))

    suspend fun poll(code: String, token: String): BattleState =
        post("/battle/poll", obj("code" to code, "token" to token))

    suspend fun setReady(code: String, token: String): BattleState =
        post("/battle/ready", obj("code" to code, "token" to token))

    suspend fun config(code: String, token: String, mode: String, categoryKey: String, rounds: Int, artists: List<String>): BattleState {
        val arr = json.encodeToString(artists)
        return post("/battle/config", """{"code":${JsonPrimitive(code)},"token":${JsonPrimitive(token)},"mode":${JsonPrimitive(mode)},"categoryKey":${JsonPrimitive(categoryKey)},"rounds":$rounds,"artists":$arr}""")
    }

    suspend fun uploadQuestions(code: String, token: String, questions: List<BattleQuestion>): BattleState {
        val arr = json.encodeToString(questions)
        return post("/battle/questions", """{"code":${JsonPrimitive(code)},"token":${JsonPrimitive(token)},"questions":$arr}""")
    }

    suspend fun answer(code: String, token: String, round: Int, choice: Int, elapsedMs: Long): BattleState =
        post("/battle/answer", obj("code" to code, "token" to token, "round" to round, "choice" to choice, "elapsedMs" to elapsedMs))

    suspend fun rematch(code: String, token: String): BattleState =
        post("/battle/rematch", obj("code" to code, "token" to token))

    suspend fun reaction(code: String, token: String, kind: String): BattleState =
        post("/battle/reaction", obj("code" to code, "token" to token, "kind" to kind))

    suspend fun backLobby(code: String, token: String): BattleState =
        post("/battle/back_lobby", obj("code" to code, "token" to token))

    suspend fun kick(code: String, token: String): BattleState =
        post("/battle/kick", obj("code" to code, "token" to token))

    suspend fun leaveRoom(code: String, token: String) {
        runCatching { post("/battle/leave", obj("code" to code, "token" to token)) }
    }
}

class BattleApiException(val code: String, override val message: String) : Exception(message)
