package com.xune.guesssong

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.xune.guesssong.audio.AudioController
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.data.BattleApiException
import com.xune.guesssong.data.BattleClient
import com.xune.guesssong.data.BattleQuestion
import com.xune.guesssong.data.BattleState
import com.xune.guesssong.data.ProfileStore
import com.xune.guesssong.game.RunRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BattleSession(
    private val scope: CoroutineScope,
    private val client: BattleClient,
    private val profile: ProfileStore,
    private val battleSeen: () -> Set<String>,
    private val battleSeenOrdered: () -> List<String> = { emptyList() },
    private val markBattleSeen: (List<String>) -> Unit,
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
    var notice by mutableStateOf<String?>(null)
        private set

    /** 本地是否停留在「等待大厅」视图（false 且 phase==finished 表示正在展示结算成绩单）。 */
    var inWaitingRoom by mutableStateOf(true)
        private set

    var remainMs by mutableLongStateOf(0L)
        private set

    private var clockOffsetMs: Long = 0L
    private var pollJob: Job? = null
    private var clockJob: Job? = null
    private var playedRoundKey: String = ""
    private var revealPlayedKey: String = ""
    private var uploadStartedKey: String = ""
    private var lastFinishedCodeRound: String = ""
    private var lastHealKey: String = ""
    private var justReturnedLobby: Boolean = false
    private var answerSubmitting = false
    private var localConfigVersion = 0L
    private var lastAppliedConfigVersion = 0L

    var localChosen by mutableStateOf<Int?>(null)
        private set

    private fun updateClock(s: BattleState) {
        clockOffsetMs = s.serverNow - System.currentTimeMillis()
    }

    private fun estServerNow(): Long = System.currentTimeMillis() + clockOffsetMs

    fun createRoom(mode: GameMode, categoryKey: String, rounds: Int, artists: List<String> = emptyList()) {
        if (loading) return
        scope.launch {
            loading = true
            try {
                val s = withContext(Dispatchers.IO) {
                    client.create(
                        hostName = profile.nickname.value,
                        avatar = profile.avatarBase64.value,
                        mode = mode.key,
                        categoryKey = categoryKey,
                        rounds = if (rounds == 20) 20 else 10,
                        artists = artists,
                    )
                }
                resetRoundTrackers()
                code = s.code
                token = s.token
                side = s.side ?: "host"
                inWaitingRoom = true
                applyState(s)
                startLoops()
            } catch (e: Exception) {
                notice = e.message ?: "创建房间失败，请确认两台设备都连上了同一个网关"
            } finally {
                loading = false
            }
        }
    }

    fun joinRoom(rawCode: String) {
        val clean = rawCode.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) {
            notice = "请输入 4 位数字房号"
            return
        }
        if (loading) return
        scope.launch {
            loading = true
            try {
                val s = withContext(Dispatchers.IO) {
                    client.join(clean, profile.nickname.value, profile.avatarBase64.value)
                }
                resetRoundTrackers()
                code = s.code
                token = s.token
                side = s.side ?: "guest"
                inWaitingRoom = true
                applyState(s)
                startLoops()
            } catch (e: Exception) {
                notice = e.message ?: "加入失败，请核对房号"
            } finally {
                loading = false
            }
        }
    }

    private fun resetRoundTrackers() {
        playedRoundKey = ""
        revealPlayedKey = ""
        uploadStartedKey = ""
        localConfigVersion = 0
        lastAppliedConfigVersion = 0
        localChosen = null
    }

    private fun startLoops() {
        pollJob?.cancel()
        clockJob?.cancel()
        clockJob = scope.launch {
            while (isActive) {
                val s = state
                remainMs = if (s != null && s.phaseEndsAt > 0) {
                    (s.phaseEndsAt - estServerNow()).coerceAtLeast(0L)
                } else 0L
                delay(80)
            }
        }
        pollJob = scope.launch {
            while (isActive) {
                try {
                    val s = withContext(Dispatchers.IO) { client.poll(code, token) }
                    applyState(s)
                    delay(when (s.phase) {
                        "lobby" -> 800L
                        "playing", "countdown", "reveal" -> 550L
                        else -> 1000L
                    })
                } catch (e: CancellationException) {
                    throw e
                } catch (e: BattleApiException) {
                    when (e.code) {
                        "ROOM_CLOSED", "ROOM_NOT_FOUND" -> { leaveLocal("房主已解散房间"); break }
                        "KICKED" -> { leaveLocal("你已被房主移出房间"); break }
                        else -> delay(1500)
                    }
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
        if (withToken.phase == "uploading" || withToken.phase == "countdown" || withToken.phase == "playing" || withToken.phase == "lobby") {
            // 新一局开始（或已在等待大厅）：清掉上一局的结算标记，否则同房号第二局会误判「已看过结算」而跳过结算页
            if (withToken.phase != "lobby") lastFinishedCodeRound = ""
            inWaitingRoom = true
        } else if (withToken.phase == "finished") {
            // 进入结算页：只有用户点了「返回等待房间」才置 true
            if (lastFinishedCodeRound != "${withToken.code}-${withToken.round}" && !justReturnedLobby) {
                inWaitingRoom = false
                lastFinishedCodeRound = "${withToken.code}-${withToken.round}"
            }
            justReturnedLobby = false
            // 自愈：本地已在大厅视图但服务端仍认为我没返回（例如结算页被跳过），主动补一次 back_lobby，避免双方卡死
            val selfBack = withToken.inLobby[side ?: "host"] ?: false
            if (inWaitingRoom && !selfBack) {
                val healKey = "${withToken.code}-${withToken.round}-heal"
                if (lastHealKey != healKey) {
                    lastHealKey = healKey
                    scope.launch { runCatching { client.backLobby(code, token) } }
                }
            }
        }

        if (withToken.phase == "uploading" && side == "host") {
            val upKey = "upload-${withToken.round}-${withToken.mode}-${withToken.categoryKey}"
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
                }
            }
            "reveal", "finished" -> {
                val key = "${withToken.code}-${withToken.round}-${withToken.phase}"
                if (revealPlayedKey != key) {
                    revealPlayedKey = key
                    localChosen = withToken.roundResult?.get(if (side == "host") "host" else "guest")?.choice
                    if (withToken.phase == "reveal") playChorusOfRound(withToken.round) else audio.stop()
                }
            }
            else -> audio.stop()
        }
    }

    private suspend fun prepareAndUpload() {
        statusText = "正在准备对战题目…"
        try {
            val s0 = state ?: return
            val diff = Difficulty.entries.firstOrNull { it.key == s0.difficulty } ?: Difficulty.EASY
            val mode = GameMode.from(s0.mode)
            // 对战独立已出：优先抽 battleSeen 之外的歌，不足时自动从池内补满，绝不卡开局
            val req = RunRequest(
                categoryKey = s0.categoryKey,
                difficulty = diff,
                artists = s0.artists,
                mode = mode,
                seenOverride = battleSeen(),
                relaxShortage = true,
                seenOrder = battleSeenOrdered(),
                recordSeen = false,
            )
            val run = withContext(Dispatchers.Default) { buildRun(req) { m -> statusText = m } }
            val want = (state?.rounds ?: state?.totalRounds ?: 10).let { if (it >= 20) 20 else 10 }
            val items = run.questions.take(want).map { q ->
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
            markBattleSeen(items.map { it.song.songKey })
            statusText = "正在同步题目给对手…"
            val s = withContext(Dispatchers.IO) { client.uploadQuestions(code, token, items) }
            statusText = ""
            applyState(s)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            statusText = ""
            notice = e.message ?: "备题失败，请重新建房"
        }
    }

    fun updateRoomConfig(mode: GameMode, categoryKey: String, rounds: Int, artists: List<String>) {
        if (side != "host") return
        localConfigVersion++
        val targetVersion = localConfigVersion
        scope.launch {
            try {
                val s = withContext(Dispatchers.IO) {
                    client.config(code, token, mode.key, categoryKey, if (rounds == 20) 20 else 10, artists)
                }
                if (targetVersion == localConfigVersion) applyState(s)
            } catch (_: Exception) {}
        }
    }

    fun kickOpponent() {
        if (side != "host") return
        scope.launch {
            try {
                val s = withContext(Dispatchers.IO) { client.kick(code, token) }
                notice = "已移出对手"
                applyState(s)
            } catch (e: Exception) {
                notice = e.message ?: "操作失败"
            }
        }
    }

    fun startAsHost() {
        val st = state ?: return
        val bothInLobby = (st.inLobby["host"] ?: true) && (st.inLobby["guest"] ?: true)
        if (side != "host" || st.players.guest.joined != true || !bothInLobby) {
            notice = "对手还没返回等待房间，暂时不能开局"
            return
        }
        scope.launch {
            try {
                val s = withContext(Dispatchers.IO) { client.setReady(code, token) }
                applyState(s)
            } catch (e: Exception) {
                notice = e.message ?: "开局失败"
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

    fun rematch() = backToLobby()

    /** 返回等待大厅：先本地切回大厅视图，再通知网关；双方都回来后网关才正式切 lobby 并允许开局 */
    fun backToLobby() {
        inWaitingRoom = true
        justReturnedLobby = true
        scope.launch {
            try {
                val s = withContext(Dispatchers.IO) { client.backLobby(code, token) }
                resetRoundTrackers()
                applyState(s)
            } catch (e: Exception) {
                notice = e.message ?: "返回等待房间失败"
            }
        }
    }

    /** 离开房间（主动退出 / 房主解散）：通知网关、清空本地状态与房间号 */
    fun leave(message: String? = null) {
        val oldCode = code
        val oldToken = token
        leaveLocal(message)
        if (oldCode.isNotBlank()) {
            scope.launch(Dispatchers.IO) { client.leaveRoom(oldCode, oldToken) }
        }
    }

    private fun leaveLocal(message: String?) {
        pollJob?.cancel()
        clockJob?.cancel()
        audio.stop()
        code = ""
        inWaitingRoom = false
        token = ""
        side = null
        state = null
        statusText = ""
        localChosen = null
        remainMs = 0L
        resetRoundTrackers()
        if (message != null) notice = message
    }

    fun clearNotice() { notice = null }
}
