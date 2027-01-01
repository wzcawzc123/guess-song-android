package com.xune.guesssong.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@Serializable
data class BattlePlayer(
    val joined: Boolean = false,
    val name: String = "",
    val score: Int = 0,
    val online: Boolean = false,
)

@Serializable
data class BattlePlayers(
    val host: BattlePlayer = BattlePlayer(),
    val guest: BattlePlayer = BattlePlayer(),
)

@Serializable
data class BattleAnswerEntry(
    val choice: Int = -1,
    val elapsedMs: Long = 0L,
    val correct: Boolean? = null,
    val points: Int = 0,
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

@Serializable
data class BattleState(
    val ok: Boolean = false,
    val code: String = "",
    val side: String? = null,
    val phase: String = "lobby",   // lobby / uploading / countdown / playing / reveal / finished
    @SerialName("serverNow") val serverNow: Long = 0L,
    @SerialName("phaseEndsAt") val phaseEndsAt: Long = 0L,
    val round: Int = 0,
    @SerialName("totalRounds") val totalRounds: Int = 10,
    val mode: String = "title",
    val difficulty: String = "简单",
    @SerialName("categoryKey") val categoryKey: String = "mix",
    val players: BattlePlayers = BattlePlayers(),
    @SerialName("answeredSelf") val answeredSelf: Boolean = false,
    @SerialName("opponentAnswered") val opponentAnswered: Boolean = false,
    val answers: Map<String, BattleAnswerEntry>? = null,
    @SerialName("roundResult") val roundResult: Map<String, BattleSideResult>? = null,
    @SerialName("allResults") val allResults: Map<Int, Map<String, BattleSideResult>>? = null,
    val questions: List<BattleQuestion> = emptyList(),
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
                val msg = runCatching { json.decodeFromString<ErrorEnvelope>(body).error.message }.getOrNull()
                throw Exception(msg ?: "服务器返回 HTTP ${resp.code}")
            }
            json.decodeFromString<BattleState>(body)
        }
    }

    suspend fun create(hostName: String, mode: String = "title"): BattleState =
        post("/battle/create", json.encodeToString(mapOf("hostName" to hostName, "mode" to mode)))

    suspend fun join(code: String, name: String, token: String = ""): BattleState =
        post("/battle/join", json.encodeToString(mapOf("code" to code.trim(), "name" to name, "token" to token)))

    suspend fun poll(code: String, token: String): BattleState =
        post("/battle/poll", json.encodeToString(mapOf("code" to code, "token" to token)))

    suspend fun setReady(code: String, token: String): BattleState =
        post("/battle/ready", json.encodeToString(mapOf("code" to code, "token" to token)))

    suspend fun uploadQuestions(code: String, token: String, questions: List<BattleQuestion>): BattleState {
        val arr = json.encodeToString(questions)
        // 小工具拼顶层 JSON，避免再造一个 wrapper 类
        return post("/battle/questions", "{\"code\":\"$code\",\"token\":\"$token\",\"questions\":$arr}")
    }

    suspend fun answer(code: String, token: String, round: Int, choice: Int, elapsedMs: Long): BattleState =
        post("/battle/answer", kotlinx.serialization.json.buildJsonObject {
            put("code", kotlinx.serialization.json.JsonPrimitive(code))
            put("token", kotlinx.serialization.json.JsonPrimitive(token))
            put("round", kotlinx.serialization.json.JsonPrimitive(round))
            put("choice", kotlinx.serialization.json.JsonPrimitive(choice))
            put("elapsedMs", kotlinx.serialization.json.JsonPrimitive(elapsedMs))
        }.toString())

    suspend fun rematch(code: String, token: String): BattleState =
        post("/battle/rematch", kotlinx.serialization.json.buildJsonObject {
            put("code", kotlinx.serialization.json.JsonPrimitive(code))
            put("token", kotlinx.serialization.json.JsonPrimitive(token))
        }.toString())
}
