package com.xune.guesssong

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.xune.guesssong.audio.AudioController
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.data.BattleClient
import com.xune.guesssong.data.BattleQuestion
import com.xune.guesssong.data.BattleState
import com.xune.guesssong.game.RunRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 局域网双机对战会话：独立于单机开局状态，持有自己的 AudioController 与轮询协程。
 */
class BattleSession(
    private val scope: CoroutineScope,
    private val client: BattleClient,
    private val buildRun: suspend (RunRequest, (String) -> Unit) -> com.xune.guesssong.game.Run,
) {
    val audio = AudioController()

    var code by mutableStateOf("")
        private set
    var token by mutableStateOf("")
        private set
    var side by mutableStateOf<String?>(null)
        private set
    var state by mutableStateOf<BattleState?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var statusText by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var remainMs by mutableLongStateOf(0L)
        private set

    private var clockOffsetMs: Long = 0L
    private var pollJob: Job? = null
    private var clockJob: Job? = null
    private var playedRoundKey: String = ""
    private var revealPlayedKey: String = ""
    private var uploadStartedKey: String = ""
    private var answerSubmitting = false
    var localChosen by mutableStateOf<Int?>(null)
        private set

    private fun updateClock(s: BattleState) {
        clockOffsetMs = s.serverNow - System.currentTimeMillis()
    }

    private fun estServerNow(): Long = System.currentTimeMillis() + clockOffsetMs

    fun createRoom(mode: GameMode) {
        if (loading) return
        scope.launch {
            loading = true
            error = null
            try {
                val s = withContext(Dispatchers.IO) { client.create(hostName = "房主", mode = mode.key) }
                code = s.code
                token = s.token
                side = s.side ?: "host"
                uploadStartedKey = ""
                applyState(s)
                startLoops()
            } catch (e: Exception) {
                error = e.message ?: "创建房间失败，请确认两台设备都连上了同一个网关"
            } finally {
                loading = false
            }
        }
    }

    fun joinRoom(rawCode: String) {
        val clean = rawCode.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) {
            error = "请输入 4 位数字房号"
            return
        }
        if (loading) return
        scope.launch {
            loading = true
            error = null
            try {
                val s = withContext(Dispatchers.IO) { client.join(clean, "挑战者") }
                code = s.code
                token = s.token
                side = s.side ?: "guest"
                applyState(s)
                startLoops()
            } catch (e: Exception) {
                error = e.message ?: "加入失败，请核对房号"
            } finally {
                loading = false
            }
        }
    }

    private fun startLoops() {
        pollJob?.cancel()
        clockJob?.cancel()
        clockJob = scope.launch {
            while (isActive) {
                val s = state
                if (s != null && s.phaseEndsAt > 0) {
                    remainMs = (s.phaseEndsAt - estServerNow()).coerceAtLeast(0L)
                } else {
                    remainMs = 0L
                }
                delay(80)
            }
        }
        pollJob = scope.launch {
            while (isActive) {
                try {
                    val s = withContext(Dispatchers.IO) { client.poll(code, token) }
                    applyState(s)
                    val delayMs = when (s.phase) {
                        "lobby" -> 900L
                        "playing", "countdown", "reveal" -> 600L
                        else -> 1200L
                    }
                    delay(delayMs)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    delay(1500)
                }
            }
        }
    }

    private suspend fun applyState(s: BattleState) {
        val prevToken = token
        val withToken = if (s.token.isBlank() && prevToken.isNotBlank()) s.copy(token = prevToken) else s
        updateClock(withToken)
        state = withToken

        if (withToken.phase == "uploading" && side == "host" && s.questions.isEmpty()) {
            val upKey = "upload-${withToken.players.guest.joined}"
            if (uploadStartedKey != upKey) {
                uploadStartedKey = upKey
                scope.launch { prepareAndUpload() }
            }
        }

        when (withToken.phase) {
            "playing" -> {
                val key = "${withToken.code}-${withToken.round}-${withToken.phaseEndsAt}"
                if (playedRoundKey != key) {
                    playedRoundKey = key
                    localChosen = null
                    answerSubmitting = false
                    playClipOfRound(withToken.round)
                }
                if (withToken.answeredSelf) {
                    answerSubmitting = true
                    withToken.answers?.get(if (side == "host") "host" else "guest")?.let { localChosen = it.choice }
                }
            }
            "reveal", "finished" -> {
                val key = "${withToken.code}-${withToken.round}-${withToken.phase}"
                if (revealPlayedKey != key) {
                    revealPlayedKey = key
                    localChosen = withToken.roundResult?.get(if (side == "host") "host" else "guest")?.choice
                    if (withToken.phase == "reveal") playChorusOfRound(withToken.round)
                    else audio.stop()
                }
            }
            else -> {
                audio.stop()
            }
        }
    }

    private suspend fun prepareAndUpload() {
        statusText = "正在准备对战题目…"
        error = null
        try {
            val s0 = state ?: return
            val diff = when (s0.difficulty) {
                "普通" -> Difficulty.NORMAL
                "困难" -> Difficulty.HARD
                else -> Difficulty.EASY
            }
            val mode = when (s0.mode) {
                "artist" -> GameMode.ARTIST
                "era" -> GameMode.ERA
                else -> GameMode.TITLE
            }
            val req = RunRequest(
                categoryKey = s0.categoryKey,
                difficulty = diff,
                artists = emptyList(),
                mode = mode,
            )
            val run = withContext(Dispatchers.Default) {
                buildRun(req) { m -> statusText = m }
            }
            val items = run.questions.take(10).map { q ->
                BattleQuestion(
                    song = q.song,
                    sources = q.sources,
                    lyrics = q.lyrics,
                    options = q.options,
                    correctIndex = q.correctIndex,
                    mode = q.mode.key,
                    guessStartSec = q.guessStartSec,
                    clipSeconds = q.clipSeconds,
                    chorusStartSec = q.chorusStartSec,
                    chorusSeconds = q.chorusSeconds,
                    fullLength = q.fullLength,
                )
            }
            statusText = "正在同步题目给对手…"
            val s = withContext(Dispatchers.IO) { client.uploadQuestions(code, token, items) }
            statusText = ""
            applyState(s)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            statusText = ""
            error = e.message ?: "备题失败，请重新建房"
        }
    }

    fun startAsHost() {
        if (side != "host" || state?.players?.guest?.joined != true) return
        scope.launch {
            try {
                val s = withContext(Dispatchers.IO) { client.setReady(code, token) }
                applyState(s)
            } catch (e: Exception) {
                error = e.message ?: "开局失败"
            }
        }
    }

    private fun playClipOfRound(round: Int) {
        val q = state?.questions?.getOrNull(round) ?: return
        val src = q.sources.firstOrNull() ?: return
        val startMs = (q.guessStartSec * 1000).toLong().coerceAtLeast(0L)
        val lenMs = (q.clipSeconds * 1000L).coerceAtLeast(1000L)
        audio.play(src.url, startMs, lenMs, 0L)
    }

    private fun playChorusOfRound(round: Int) {
        val q = state?.questions?.getOrNull(round) ?: return
        val src = q.sources.firstOrNull() ?: return
        val startMs = (q.chorusStartSec * 1000).toLong().coerceAtLeast(0L)
        val lenMs = (q.chorusSeconds * 1000.0).toLong().coerceAtLeast(5000L)
        audio.play(src.url, startMs, lenMs, 0L)
    }

    fun choose(index: Int) {
        val s = state ?: return
        if (s.phase != "playing" || answerSubmitting || remainMs <= 0) return
        if (index !in 0..3) return
        answerSubmitting = true
        localChosen = index
        val elapsed = (20000L - remainMs).coerceIn(0L, 20000L)
        scope.launch {
            try {
                val next = withContext(Dispatchers.IO) {
                    client.answer(code, token, s.round, index, elapsed)
                }
                applyState(next)
            } catch (_: Exception) {
                answerSubmitting = false
            }
        }
    }

    fun rematch() {
        scope.launch {
            try {
                val s = withContext(Dispatchers.IO) { client.rematch(code, token) }
                playedRoundKey = ""
                revealPlayedKey = ""
                uploadStartedKey = ""
                localChosen = null
                applyState(s)
            } catch (e: Exception) {
                error = e.message ?: "操作失败"
            }
        }
    }

    fun leave() {
        pollJob?.cancel()
        clockJob?.cancel()
        audio.stop()
    }

    fun clearError() { error = null }
}
