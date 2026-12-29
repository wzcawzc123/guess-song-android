package com.xune.guesssong

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xune.guesssong.audio.AudioController
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.data.ApiException
import com.xune.guesssong.data.AudioSource
import com.xune.guesssong.data.Endpoint
import com.xune.guesssong.data.Endpoints
import com.xune.guesssong.data.GameStore
import com.xune.guesssong.data.GatewayClient
import com.xune.guesssong.data.Http
import com.xune.guesssong.data.PersistedGame
import com.xune.guesssong.data.PreviewClient
import com.xune.guesssong.data.SettingsRepository
import com.xune.guesssong.game.Categories
import com.xune.guesssong.game.CategoryInfo
import com.xune.guesssong.game.GameEngine
import com.xune.guesssong.game.GameException
import com.xune.guesssong.game.Question
import com.xune.guesssong.game.Run
import com.xune.guesssong.game.RunRequest
import com.xune.guesssong.game.RunSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Home : Screen
    data object Game : Screen
    data object Settings : Screen
    data object History : Screen
}

data class GatewayStatus(
    val reachable: Boolean,
    val version: String = "",
    val cookieConfigured: Boolean = false,
    val message: String = "",
)

data class CheckResult(val ok: Boolean, val title: String, val detail: String)

enum class PlayMode { NONE, CLIP, CHORUS }

class GameViewModel(app: Application) : AndroidViewModel(app) {
    val settings = SettingsRepository(app)
    val store = GameStore(app)
    private val http = Http.defaultClient()
    private val gateway = GatewayClient({ settings.endpointValue() }, http)
    private val previews = PreviewClient(http)
    private val engine = GameEngine(gateway, previews, store)
    val audio = AudioController()

    val gameState: StateFlow<PersistedGame> = store.state

    // ---------- 导航 ----------
    var screen by mutableStateOf<Screen>(Screen.Home)
        private set

    fun navigate(target: Screen) {
        if (target != Screen.Game) {
            stopCountdown()
            audio.stop()
        }
        screen = target
    }

    // ---------- 首页 ----------
    var categories by mutableStateOf(Categories.FALLBACK)
        private set
    var selectedCategory by mutableStateOf(Categories.MIX)
        private set
    var difficulty by mutableStateOf(Difficulty.EASY)
        private set
    var customArtists by mutableStateOf<List<String>>(emptyList())
        private set
    var comboName by mutableStateOf("")
    var starting by mutableStateOf(false)
        private set
    var startStatus by mutableStateOf("")
        private set
    var startError by mutableStateOf<String?>(null)
        private set
    var gatewayStatus by mutableStateOf<GatewayStatus?>(null)
        private set

    fun selectCategory(key: String) {
        selectedCategory = key
        startError = null
    }

    fun selectDifficulty(value: Difficulty) {
        difficulty = value
    }

    fun addCustomArtists(raw: String) {
        val names = raw.split('、', ',', '，', ';', '；', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        if (names.isEmpty()) return
        customArtists = (customArtists + names).distinct()
    }

    fun removeCustomArtist(name: String) {
        customArtists = customArtists.filterNot { it == name }
    }

    fun applyCombo(combo: com.xune.guesssong.data.Combo) {
        customArtists = combo.artists
        comboName = combo.name
        selectedCategory = Categories.CUSTOM
    }

    fun saveCurrentCombo() {
        val artists = customArtists
        if (artists.isEmpty()) return
        val defaultName = if (artists.size <= 3) artists.joinToString("、") else "${artists.first()} 等 ${artists.size} 位歌手混搭"
        store.saveCombo(artists, comboName, defaultName)
    }

    fun deleteCombo(id: String) {
        store.deleteCombo(id)
    }

    fun refreshHome() {
        viewModelScope.launch {
            categories = engine.categories()
            gatewayStatus = checkHealth()
        }
    }

    private suspend fun checkHealth(): GatewayStatus {
        return try {
            val health = gateway.health()
            GatewayStatus(
                reachable = health.ok,
                version = health.version,
                cookieConfigured = health.cookieConfigured,
                message = if (health.ok) "在线" else "网关返回异常状态",
            )
        } catch (e: Exception) {
            GatewayStatus(reachable = false, message = e.message ?: "无法连接")
        }
    }

    // ---------- 实验连接 ----------
    var connectionResult by mutableStateOf<CheckResult?>(null)
        private set
    var testing by mutableStateOf(false)
        private set

    fun clearConnectionResult() {
        connectionResult = null
    }

    /** Android 17 本地网络权限被拒绝时给出提示 */
    fun reportPermissionDenied() {
        connectionResult = CheckResult(
            false,
            "需要本地网络权限",
            "访问本机或局域网网关需要「附近设备」权限，请在系统设置中允许后再试",
        )
    }

    fun resetSeen() {
        store.resetSeen()
    }

    fun testConnection(baseUrlInput: String, apiKeyInput: String) {
        val normalized = Endpoints.normalizeBaseUrl(baseUrlInput)
        if (normalized == null) {
            connectionResult = CheckResult(false, "服务器地址格式不对", "示例：http://127.0.0.1:9101")
            return
        }
        val candidate = GatewayClient({ Endpoint(normalized, apiKeyInput.trim()) }, http)
        viewModelScope.launch {
            testing = true
            connectionResult = null
            connectionResult = try {
                val health = candidate.health()
                if (!health.ok) {
                    CheckResult(false, "连接失败", "网关返回异常状态：${health.status}")
                } else {
                    val cats = withContext(Dispatchers.IO) { runCatching { candidate.categories() } }
                    val error = cats.exceptionOrNull()
                    if (error != null) {
                        val api = error as? ApiException
                        CheckResult(false, "已连通，但鉴权或分类接口失败", api?.let { "${it.message}（${it.code}）" } ?: (error.message ?: "未知错误"))
                    } else {
                        val cookie = if (health.cookieConfigured) "VIP 已登录，可播放完整曲" else "VIP 未登录，将使用 30 秒试听兜底"
                        CheckResult(
                            true,
                            "连接成功 · 网关 v${health.version}",
                            "$cookie · ${cats.getOrDefault(emptyList()).size} 个分类",
                        )
                    }
                }
            } catch (e: Exception) {
                val api = e as? ApiException
                CheckResult(false, "连接失败", api?.let { "${it.message}（${it.code}）" } ?: (e.message ?: "未知错误"))
            }
            testing = false
        }
    }

    /** 保存设置，地址非法返回 false */
    fun saveSettings(baseUrlInput: String, apiKeyInput: String): Boolean {
        val ok = settings.save(baseUrlInput, apiKeyInput)
        if (ok) {
            connectionResult = null
            refreshHome()
        }
        return ok
    }

    // ---------- 开局 ----------
    var run by mutableStateOf<Run?>(null)
        private set
    var showSummary by mutableStateOf(false)
        private set
    private var lastRequest: RunRequest? = null

    val currentQuestion: Question?
        get() = run?.let { r -> r.questions.getOrNull(r.index) }

    fun startRun() {
        if (starting) return
        if (selectedCategory == Categories.CUSTOM && customArtists.isEmpty()) {
            startError = "请先添加至少一位歌手"
            return
        }
        val request = RunRequest(
            categoryKey = selectedCategory,
            difficulty = difficulty,
            artists = customArtists,
            comboName = comboName.trim().takeIf { it.isNotEmpty() },
        )
        lastRequest = request
        viewModelScope.launch {
            starting = true
            startError = null
            startStatus = "正在备题…"
            try {
                val newRun = engine.buildRun(request) { message -> startStatus = message }
                run = newRun
                showSummary = false
                screen = Screen.Game
                prepareQuestionUi()
            } catch (e: Exception) {
                startError = (e as? GameException)?.message
                    ?: (e as? ApiException)?.let { "${it.message}（${it.code}）" }
                    ?: e.message
                    ?: "开局失败"
                screen = Screen.Home
            } finally {
                starting = false
                startStatus = ""
            }
        }
    }

    fun playAgain() {
        val request = lastRequest ?: return
        selectedCategory = request.categoryKey
        difficulty = request.difficulty
        if (request.categoryKey == Categories.CUSTOM) {
            customArtists = request.artists
            comboName = request.comboName.orEmpty()
        }
        quitToHome()
        startRun()
    }

    fun quitRun() {
        stopCountdown()
        audio.stop()
        run = null
        showSummary = false
        playMode = PlayMode.NONE
        screen = Screen.Home
        refreshHome()
    }

    private fun quitToHome() {
        stopCountdown()
        audio.stop()
        run = null
        showSummary = false
        playMode = PlayMode.NONE
        screen = Screen.Home
    }

    // ---------- 答题 ----------
    var countdownMs by mutableStateOf<Long?>(null)
        private set
    var countdownStarted by mutableStateOf(false)
        private set
    var optionsRevealed by mutableStateOf(false)
        private set
    var replays by mutableStateOf(0)
        private set
    var playMode by mutableStateOf(PlayMode.NONE)
        private set
    var sourceLabel by mutableStateOf("")
        private set
    var playbackError by mutableStateOf<String?>(null)
        private set
    var audioNotice by mutableStateOf("")
        private set

    private var deadline = 0L
    private var countdownJob: Job? = null
    private var activeSources: List<AudioSource> = emptyList()
    private var sourceIndex = 0
    private var failoverCount = 0

    init {
        audio.onError = { message -> handleAudioError(message) }
    }

    private fun prepareQuestionUi() {
        stopCountdown()
        audio.stop()
        countdownMs = null
        countdownStarted = false
        optionsRevealed = false
        replays = 0
        playMode = PlayMode.NONE
        playbackError = null
        audioNotice = "点「播放片段」听一段，猜歌名"
        sourceLabel = ""
        activeSources = emptyList()
        sourceIndex = 0
        failoverCount = 0
    }

    /** 播放片段：第一次播放开始 30 秒倒计时，再次点击视为重听（每次 -15 分） */
    fun playClip() {
        val question = currentQuestion ?: return
        if (question.answered || playbackError != null) return
        if (!countdownStarted) {
            startCountdown()
            audioNotice = "听片段猜歌名，选项稍后自动显示"
        } else {
            replays++
        }
        playClipInternal()
    }

    private fun playClipInternal() {
        val question = currentQuestion ?: return
        activeSources = question.sources
        sourceIndex = 0
        failoverCount = 0
        playMode = PlayMode.CLIP
        startSource(question.guessStartSec * 1000, question.clipSeconds * 1000L)
    }

    private fun startSource(startMs: Double, lengthMs: Long) {
        val source = activeSources.getOrNull(sourceIndex) ?: return
        sourceLabel = "${source.label} · 音源 ${sourceIndex + 1}/${activeSources.size}"
        audio.play(source.url, startMs.toLong().coerceAtLeast(0), lengthMs.coerceAtLeast(1000))
    }

    private fun startChorus() {
        val question = currentQuestion ?: return
        if (!question.answered) return
        activeSources = question.sources
        sourceIndex = 0
        failoverCount = 0
        playMode = PlayMode.CHORUS
        startSource(question.chorusStartSec * 1000, (question.chorusSeconds * 1000).toLong())
    }

    fun toggleChorus() {
        if (playMode != PlayMode.CHORUS) return
        audio.toggle()
    }

    fun seekChorus(fraction: Float) {
        val question = currentQuestion ?: return
        if (playMode != PlayMode.CHORUS) return
        audio.seekToOffset((question.chorusSeconds * 1000 * fraction.coerceIn(0f, 1f)).toLong())
    }

    fun nudgeChorus(deltaSeconds: Int) {
        if (playMode != PlayMode.CHORUS) return
        audio.seekToOffset(audio.state.value.positionMs + deltaSeconds * 1000L)
    }

    private fun handleAudioError(message: String) {
        val sources = activeSources
        if (sources.size > 1 && failoverCount < sources.size) {
            failoverCount++
            sourceIndex = (sourceIndex + 1) % sources.size
            val question = currentQuestion
            if (question != null && playMode == PlayMode.CLIP) {
                startSource(question.guessStartSec * 1000, question.clipSeconds * 1000L)
            } else if (question != null && playMode == PlayMode.CHORUS) {
                startSource(question.chorusStartSec * 1000, (question.chorusSeconds * 1000).toLong())
            }
            audioNotice = "音源加载失败，已自动切换备用音源"
        } else {
            failoverCount = 0
            playMode = PlayMode.NONE
            playbackError = message
        }
    }

    fun dismissPlaybackError() {
        playbackError = null
    }

    /** 所有音源都失败后的手动重试（不计重听扣分） */
    fun retryPlayback() {
        playbackError = null
        if (!countdownStarted) startCountdown()
        playClipInternal()
    }

    private fun startCountdown() {
        countdownStarted = true
        deadline = SystemClock.elapsedRealtime() + Scoring.QUESTION_TIME_MS
        countdownMs = Scoring.QUESTION_TIME_MS
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (isActive) {
                val remain = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                countdownMs = remain
                if (remain <= Scoring.OPTIONS_REVEAL_MS) optionsRevealed = true
                if (remain <= 0L) {
                    val q = currentQuestion
                    if (q != null && !q.answered) answerWith(-1, 0L)
                    break
                }
                delay(50)
            }
        }
    }

    private fun stopCountdown() {
        countdownJob?.cancel()
        countdownJob = null
    }

    fun chooseOption(index: Int) {
        val q = currentQuestion ?: return
        if (q.answered) return
        val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        answerWith(index, remaining)
    }

    private fun answerWith(optionIndex: Int, remainingMs: Long) {
        val currentRun = run ?: return
        stopCountdown()
        audio.stop()
        val outcome = try {
            engine.submitAnswer(currentRun, optionIndex, remainingMs, replays)
        } catch (_: GameException) {
            return
        }
        run = outcome.run
        audioNotice = when {
            outcome.timedOut -> "时间到，答案已揭晓"
            outcome.correct -> "答对了！可回放高潮片段"
            else -> "答错了，看看正确答案"
        }
        // 揭晓后自动播放高潮片段
        startChorus()
    }

    fun next() {
        val currentRun = run ?: return
        audio.stop()
        if (currentRun.isLast) {
            showSummary = true
            playMode = PlayMode.NONE
            return
        }
        run = engine.advance(currentRun)
        prepareQuestionUi()
    }

    fun summary(): RunSummary? {
        val currentRun = run ?: return null
        if (!currentRun.finished) return null
        return RunSummary(
            runId = currentRun.id,
            label = currentRun.label,
            difficulty = currentRun.difficulty,
            score = currentRun.score,
            correct = currentRun.correct,
            total = currentRun.total,
            songs = currentRun.questions.map { it.song },
        )
    }

    override fun onCleared() {
        stopCountdown()
        audio.release()
        super.onCleared()
    }
}
