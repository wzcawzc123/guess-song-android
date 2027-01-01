package com.xune.guesssong

import android.app.Application
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xune.guesssong.audio.AudioController
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.data.ApiException
import com.xune.guesssong.data.AudioSource
import com.xune.guesssong.data.Combo
import com.xune.guesssong.data.Endpoint
import com.xune.guesssong.data.Endpoints
import com.xune.guesssong.data.GameStore
import com.xune.guesssong.data.GatewayClient
import com.xune.guesssong.data.Http
import com.xune.guesssong.data.PersistedGame
import com.xune.guesssong.data.PreviewClient
import com.xune.guesssong.data.SettingsRepository
import com.xune.guesssong.data.Song
import com.xune.guesssong.game.AnswerOutcome
import com.xune.guesssong.game.Categories
import com.xune.guesssong.game.CategoryInfo
import com.xune.guesssong.game.GameEngine
import com.xune.guesssong.game.GameException
import com.xune.guesssong.game.Item
import com.xune.guesssong.game.Question
import com.xune.guesssong.game.ReviewMode
import com.xune.guesssong.game.Run
import com.xune.guesssong.game.RunRequest
import com.xune.guesssong.game.RunSummary
import com.xune.guesssong.ui.CoverLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

sealed interface Screen {
    data object Home : Screen
    data object Setup : Screen
    data object Lists : Screen
    data object Game : Screen
    data object Settings : Screen
    data object History : Screen
    data object Leaderboard : Screen
    data object Achievements : Screen
    data object ServerSettings : Screen
    data object Battle : Screen
}

enum class ListTab { WRONG, FAVORITES }
enum class PlayMode { NONE, CLIP, CHORUS, PREVIEW }
enum class GamePhase { IDLE, PLAYING, MASKED, REVEALED, ANSWERED }

data class GatewayStatus(
    val reachable: Boolean,
    val version: String = "",
    val cookieConfigured: Boolean = false,
    val qqConfigured: Boolean = false,
    val message: String = "",
)

data class CheckResult(val ok: Boolean, val title: String, val detail: String)

/** 道具「歌手年份」提示内容 */
data class HintInfo(val artist: String, val year: Int?, val album: String)

data class LastRequest(
    val categoryKey: String,
    val diff: Difficulty,
    val artists: List<String>,
    val comboName: String,
    val gameMode: GameMode,
    val daily: Boolean = false,
    val endless: Boolean = false,
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    val settings = SettingsRepository(app)
    val battleClient = com.xune.guesssong.data.BattleClient({ settings.endpointValue() })
    val profileStore = com.xune.guesssong.data.ProfileStore(app)
    val battleSession: BattleSession by lazy {
        BattleSession(
            scope = viewModelScope,
            client = battleClient,
            profile = profileStore,
            battleSeen = { store.state.value.battleSeen.toSet() },
            battleSeenOrdered = { store.state.value.battleSeen },
            markBattleSeen = { keys -> store.markBattleSeen(keys) },
        ) { req, cb ->
            engine.buildRun(req, cb)
        }
    }

    // 版本更新检查：冷启动只静默查一次；仅首页/我的页弹窗
    var updateResult by mutableStateOf<com.xune.guesssong.data.UpdateCheckResult?>(null)
        private set
    var updateChecking by mutableStateOf(false)
        private set
    private var coldStartChecked = false
    private val ignoredUpdateTag = androidx.compose.runtime.mutableStateOf<String?>(null)

    fun runUpdateCheck(manual: Boolean = false) {
        if (updateChecking) return
        if (!manual) {
            if (coldStartChecked) return
            coldStartChecked = true
        }
        updateChecking = true
        viewModelScope.launch {
            val r = com.xune.guesssong.data.UpdateChecker.check()
            updateChecking = false
            if (manual) {
                when (r) {
                    is com.xune.guesssong.data.UpdateCheckResult.Available -> updateResult = r
                    is com.xune.guesssong.data.UpdateCheckResult.UpToDate -> toast("已是最新版本 v${r.currentVersion}")
                    com.xune.guesssong.data.UpdateCheckResult.Failed -> toast("检查更新失败：请检查网络（访问 GitHub 需联网通畅）")
                }
            } else if (r is com.xune.guesssong.data.UpdateCheckResult.Available && r.tag != ignoredUpdateTag.value) {
                updateResult = r
            }
        }
    }

    fun dismissUpdate(ignoreThisVersion: Boolean = false) {
        val cur = updateResult
        if (ignoreThisVersion && cur is com.xune.guesssong.data.UpdateCheckResult.Available) {
            ignoredUpdateTag.value = cur.tag
        }
        updateResult = null
    }
    val theme = com.xune.guesssong.ui.themekit.ThemeStore(app)
    val store = GameStore(app)
    private val http = Http.defaultClient()
    private val gateway = GatewayClient({ settings.endpointValue() }, http)
    private val previews = PreviewClient(http)
    private val engine = GameEngine(gateway, previews, store)
    val audio = AudioController()

    val gameState: StateFlow<PersistedGame> = store.state

    /** 系统关闭动画（开发者选项动画缩放为 0）时降级动效 */
    var reduceMotion by mutableStateOf(false)
        private set

    // ---------- 导航与提示 ----------
    var screen by mutableStateOf<Screen>(Screen.Home)
        private set
    var toastMessage by mutableStateOf<String?>(null)
        private set

    fun consumeToast() { toastMessage = null }
    fun toast(msg: String) { toastMessage = msg }

    /**
     * 导航栈：记录从哪儿来的，返回时回到「上一级」而不是一律回首页。
     * 例：首页 → 个人中心 → 服务器设置，返回键逐级往回退。
     */
    private val backStack = mutableStateListOf<Screen>()

    fun navigate(target: Screen) {
        if (target != Screen.Game) {
            if (target != Screen.Lists) stopPreview()
        }
        // 同页不重复入栈；进游戏局不记录（返回是「退出本局」而不是回上一页）
        if (target != screen && target != Screen.Game) {
            backStack.add(screen)
        }
        screen = target
    }

    /**
     * 返回上一级：栈里有就回退，没有就回首页。
     * 返回首页时由调用方决定要不要弹「退出应用？」确认。
     */
    fun goBack(): Boolean {
        val prev = backStack.removeLastOrNull()
        if (prev == null) {
            screen = Screen.Home
            return false
        }
        if (prev != Screen.Game && prev != Screen.Lists) stopPreview()
        screen = prev
        return true
    }

    // ---------- 首页 ----------
    var categories by mutableStateOf(Categories.FALLBACK)
        private set
    var selectedCategory by mutableStateOf(Categories.MIX)
        private set
    var difficulty by mutableStateOf(Difficulty.EASY)
        private set
    /** 本局玩法：猜歌名 / 猜歌手 / 猜年代 */
    var gameMode by mutableStateOf(GameMode.TITLE)
        private set
    var customArtists by mutableStateOf<List<String>>(emptyList())
        private set
    var comboName by mutableStateOf("")
    var preparing by mutableStateOf(false)
        private set
    var prepText by mutableStateOf("")
    var startError by mutableStateOf<String?>(null)
        private set
    var gatewayStatus by mutableStateOf<GatewayStatus?>(null)
        private set
    private var lastRequest: LastRequest? = null

    fun selectCategory(key: String) {
        selectedCategory = key
        startError = null
    }

    fun selectDifficulty(value: Difficulty) {
        difficulty = value
    }

    fun selectGameMode(value: GameMode) {
        gameMode = value
        startError = null
    }

    fun addCustomArtists(raw: String): Int {
        val names = raw.split('、', ',', '，', ';', '；', '\n', '\t').map { it.trim() }.filter { it.isNotEmpty() }
        if (names.isEmpty()) return 0
        var added = 0
        var dup = 0
        val next = customArtists.toMutableList()
        for (n in names) {
            if (n in next) { dup++; continue }
            if (next.size >= 24) { toast("最多添加 24 位歌手"); break }
            next += n
            added++
        }
        if (added > 0) customArtists = next
        if (added == 0 && dup > 0) toast("这些歌手已经在列表里了")
        return added
    }

    fun removeCustomArtist(name: String) {
        customArtists = customArtists.filterNot { it == name }
    }

    fun applyCombo(combo: Combo) {
        customArtists = combo.artists
        comboName = combo.name
        selectedCategory = Categories.CUSTOM
        toast("已载入组合「${combo.name}」")
    }

    fun saveCurrentCombo(name: String? = null) {
        val artists = customArtists
        if (artists.isEmpty()) { toast("请先添加至少一位歌手"); return }
        val finalName = name?.trim()?.takeIf { it.isNotEmpty() } ?: comboName.trim().takeIf { it.isNotEmpty() }
        val defaultName = if (artists.size <= 3) artists.joinToString("、") else "${artists.first()} 等 ${artists.size} 位歌手混搭"
        store.saveCombo(artists, finalName, defaultName)
        if (!finalName.isNullOrBlank()) comboName = finalName
        toast("组合已保存")
    }

    fun renameCombo(id: String, name: String) {
        store.renameCombo(id, name)
        toast("已重命名")
    }

    fun deleteCombo(id: String) {
        store.deleteCombo(id)
        toast("已删除组合")
    }

    fun clearStartError() { startError = null }

    fun refreshHome() {
        viewModelScope.launch {
            categories = engine.categories()
            gatewayStatus = checkHealth()
        }
    }

    private suspend fun checkHealth(): GatewayStatus = try {
        val health = gateway.health()
        GatewayStatus(
            reachable = health.ok,
            version = health.version,
            cookieConfigured = health.cookieConfigured,
            qqConfigured = health.qqConfigured,
            message = if (health.ok) "在线" else "网关返回异常状态",
        )
    } catch (e: Exception) {
        GatewayStatus(reachable = false, message = e.message ?: "无法连接")
    }

    // ---------- 设置：连接测试 ----------
    var connectionResult by mutableStateOf<CheckResult?>(null)
        private set
    var testing by mutableStateOf(false)
        private set

    fun clearConnectionResult() { connectionResult = null }

    fun reportPermissionDenied() {
        connectionResult = CheckResult(
            false,
            "需要本地网络权限",
            "访问本机或局域网网关需要「附近设备」权限，请在系统设置中允许后再试",
        )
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
                        val cookie = when {
                            health.cookieConfigured && health.qqConfigured -> "网易云 + QQ 音乐 VIP 均就绪，可播放完整曲"
                            health.cookieConfigured -> "网易云 VIP 已登录，可播放完整曲"
                            health.qqConfigured -> "QQ 音乐已登录，可播放完整曲"
                            else -> "VIP 未登录，将使用 30 秒试听兜底"
                        }
                        CheckResult(true, "连接成功 · 网关 v${health.version}", "$cookie · ${cats.getOrDefault(emptyList()).size} 个分类")
                    }
                }
            } catch (e: Exception) {
                val api = e as? ApiException
                CheckResult(false, "连接失败", api?.let { "${it.message}（${it.code}）" } ?: (e.message ?: "未知错误"))
            }
            testing = false
        }
    }

    fun saveSettings(baseUrlInput: String, apiKeyInput: String): Boolean {
        val ok = settings.save(baseUrlInput, apiKeyInput)
        if (ok) {
            connectionResult = null
            refreshHome()
        }
        return ok
    }

    fun resetSeen() {
        store.resetSeen()
        toast("已重置单机与对战的出歌记录")
    }

    // ---------- 错题本 / 收藏 / 复习 ----------
    var listTab by mutableStateOf(ListTab.WRONG)

    fun selectListTab(tab: ListTab) { listTab = tab }

    fun openLists(tab: ListTab = ListTab.WRONG) {
        listTab = tab
        navigate(Screen.Lists)
    }

    fun toggleFavorite(song: Song): Boolean {
        val on = store.toggleFavorite(song)
        toast(if (on) "已收藏 ♥" else "已取消收藏")
        return on
    }

    fun removeFromList(tab: ListTab, key: String) {
        if (tab == ListTab.WRONG) { store.removeWrong(key); toast("已从错题本移除") }
        else { store.removeFavorite(key); toast("已取消收藏") }
    }

    fun startReview(mode: ReviewMode) {
        if (preparing) return
        viewModelScope.launch {
            preparing = true
            prepText = "正在准备${mode.label}题…"
            try {
                // 复习局沿用当前玩法（猜歌名/猜歌手/猜年代），不能一律按猜歌名出题
                val run = engine.buildReviewRun(mode, gameMode) { msg -> prepText = msg }
                preparing = false
                enterRun(run)
            } catch (e: Exception) {
                preparing = false
                toast((e as? GameException)?.message ?: e.message ?: "复习开局失败")
            }
        }
    }

    // ---------- 游戏状态 ----------
    var run by mutableStateOf<Run?>(null)
        private set
    var started by mutableStateOf(false)
        private set
    var revealed by mutableStateOf(false)
        private set
    var clipPlaying by mutableStateOf(false)
        private set
    var answered by mutableStateOf(false)
        private set
    var replays by mutableStateOf(0)
        private set
    var countdownMs by mutableStateOf(Scoring.QUESTION_TIME_MS)
        private set
    var eliminated by mutableStateOf<Set<Int>>(emptySet())
        private set
    var itemsUsed by mutableStateOf<Set<Item>>(emptySet())
        private set
    var hintInfo by mutableStateOf<HintInfo?>(null)
        private set
    var chosenIndex by mutableStateOf<Int?>(null)

    /** 揭晓卡用：本题实际提交的选项（不受 QA 开关影响） */
    var questionChosenIndex by mutableStateOf<Int?>(null)
        private set
    var outcome by mutableStateOf<AnswerOutcome?>(null)
        private set
    var summary by mutableStateOf<RunSummary?>(null)
        private set
    var showSummary by mutableStateOf(false)
        private set
    var playbackError by mutableStateOf<String?>(null)
        private set
    var stageHint by mutableStateOf(GameMode.TITLE.playHint())
    var sourceLine by mutableStateOf("")
        private set
    var coverColor by mutableStateOf<Color?>(null)
        private set
    var playMode by mutableStateOf(PlayMode.NONE)
        private set
    /** 连对里程碑（3/5/8/10）触发一次粒子爆发的序号 */
    var streakBurst by mutableIntStateOf(0)
        private set
    /** 超时信号：每次超时递增，UI 层监听它触发「时间到」震动 */
    var timeoutSignal by mutableIntStateOf(0)
        private set
    var quitDialog by mutableStateOf(false)
        private set
    var isPaused by mutableStateOf(false)
        private set
    private var resumeAudioAfterPause = false
    private var quitDialogWasPaused = false

    private var questionItems by mutableStateOf<List<Item>>(emptyList())

    // 试听（列表 / 结算）
    var previewKey by mutableStateOf<String?>(null)
        private set
    var previewLoadingKey by mutableStateOf<String?>(null)
        private set

    val currentQuestion: Question?
        get() = run?.let { r -> r.questions.getOrNull(r.index) }

    val phase: GamePhase
        get() = when {
            answered -> GamePhase.ANSWERED
            revealed -> GamePhase.REVEALED
            clipPlaying -> GamePhase.PLAYING
            started -> GamePhase.MASKED
            else -> GamePhase.IDLE
        }

    private var countdownJob: Job? = null
    private var deadline = 0L
    private var timerPausedRemain = 0L
    private var timerPaused = false

    private var activeSources: List<AudioSource> = emptyList()
    private var sourceIdx = 0
    private var failCount = 0

    init {
        reduceMotion = runCatching {
            Settings.Global.getFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
        audio.onError = { message -> handleAudioError(message) }
        viewModelScope.launch {
            audio.state.collect { st ->
                // 若用户在音源缓冲期间暂停，等播放器真正进入 PLAYING 后立即暂停，避免音乐在遮罩下继续播放。
                if (isPaused && playMode == PlayMode.CLIP && st.phase == AudioController.Phase.PLAYING) {
                    resumeAudioAfterPause = true
                    audio.toggle()
                }
                when (playMode) {
                    PlayMode.CLIP -> if (st.phase == AudioController.Phase.ENDED && clipPlaying) {
                        clipPlaying = false
                        stageHint = (currentQuestion?.mode ?: GameMode.TITLE).endedHint()
                    }
                    PlayMode.PREVIEW -> if (st.phase == AudioController.Phase.ENDED || st.phase == AudioController.Phase.ERROR) {
                        clearPreviewState()
                    }
                    else -> Unit
                }
            }
        }
    }

    // ---------- 开局 ----------
    fun startRun() {
        if (preparing) return
        if (selectedCategory == Categories.CUSTOM) {
            if (customArtists.isEmpty()) { startError = "请先添加至少一位歌手"; return }
        }
        val request = RunRequest(
            categoryKey = selectedCategory,
            difficulty = difficulty,
            artists = customArtists,
            comboName = comboName.trim().takeIf { it.isNotEmpty() },
            mode = gameMode,
        )
        lastRequest = LastRequest(selectedCategory, difficulty, customArtists.toList(), comboName.trim(), gameMode)
        launchRun(request)
    }

    /**
     * 每日挑战：固定「全曲库混搭 + 普通难度 + 猜歌名」，用当天日期当随机种子。
     * 同一天所有人抽到同一套题（种子只跟日期走，不跟设备走）。
     */
    fun startDaily() {
        if (preparing) return
        val seed = java.time.LocalDate.now().toEpochDay()
        val request = RunRequest(
            categoryKey = Categories.MIX,
            difficulty = Difficulty.NORMAL,
            mode = GameMode.TITLE,
            dailySeed = seed,
        )
        lastRequest = LastRequest(Categories.MIX, Difficulty.NORMAL, emptyList(), "", GameMode.TITLE, daily = true)
        launchRun(request, label = "每日挑战")
    }

    /** 无尽模式：一路答下去，答错 / 超时结束；题目快用完时自动续题 */
    fun startEndless() {
        if (preparing) return
        if (selectedCategory == Categories.CUSTOM) {
            toast("无尽模式暂不支持自选歌手，换个曲库试试")
            return
        }
        val request = RunRequest(
            categoryKey = selectedCategory,
            difficulty = difficulty,
            artists = customArtists,
            mode = gameMode,
            endless = true,
        )
        lastRequest = LastRequest(selectedCategory, difficulty, customArtists.toList(), comboName.trim(), gameMode, endless = true)
        launchRun(request, label = "无尽模式")
    }

    private fun launchRun(request: RunRequest, label: String? = null) {
        viewModelScope.launch {
            preparing = true
            prepText = "正在备题…"
            startError = null
            try {
                val built = engine.buildRun(request) { msg -> prepText = msg }
                val newRun = if (label != null) built.copy(label = label) else built
                preparing = false
                enterRun(newRun)
            } catch (e: Exception) {
                preparing = false
                startError = (e as? GameException)?.message
                    ?: (e as? ApiException)?.let { "${it.message}（${it.code}）" }
                    ?: e.message
                    ?: "开局失败，请稍后重试"
            }
        }
    }

    private fun enterRun(newRun: Run) {
        stopCountdown()
        audio.stop()
        playMode = PlayMode.NONE
        previewKey = null
        run = newRun
        summary = null
        outcome = null
        showSummary = false
        screen = Screen.Game
        setupQuestion()
    }

    private fun setupQuestion() {
        val q = currentQuestion ?: return
        stopCountdown()
        audio.stop()
        playMode = PlayMode.NONE
        started = false; revealed = false; clipPlaying = false; answered = false
        replays = 0; countdownMs = Scoring.QUESTION_TIME_MS
        eliminated = emptySet(); hintInfo = null; chosenIndex = null; outcome = null
        questionItems = emptyList()
        coverColor = null
        playbackError = null
        clipPlaying = false
        stageHint = (currentQuestion?.mode ?: GameMode.TITLE).playHint()
        sourceLine = ""
        activeSources = emptyList()
        sourceIdx = 0
        failCount = 0
        timerPaused = false
        isPaused = false
        resumeAudioAfterPause = false
    }

    /** 从结算「再来一局」/ 复习局再来一次 */
    fun playAgain() {
        val currentRun = run ?: return
        if (currentRun.review) {
            val mode = currentRun.reviewMode ?: ReviewMode.WRONG
            clearRunState()
            screen = Screen.Home
            startReview(mode)
            return
        }
        var againDaily = false
        var againEndless = false
        lastRequest?.let { req ->
            selectedCategory = req.categoryKey
            difficulty = req.diff
            customArtists = req.artists
            comboName = req.comboName
            gameMode = req.gameMode
            againDaily = req.daily
            againEndless = req.endless
        }
        clearRunState()
        screen = Screen.Home
        when {
            againDaily -> startDaily()
            againEndless -> startEndless()
            else -> startRun()
        }
    }

    fun quitRun() {
        clearRunState()
        screen = Screen.Home
        refreshHome()
    }

    private fun clearRunState() {
        stopCountdown()
        audio.stop()
        clearPreviewState()
        playMode = PlayMode.NONE
        run = null
        summary = null
        outcome = null
        showSummary = false
        started = false; revealed = false; clipPlaying = false; answered = false
        countdownMs = Scoring.QUESTION_TIME_MS
        eliminated = emptySet(); hintInfo = null; chosenIndex = null
        coverColor = null
        playbackError = null
        timerPaused = false
        isPaused = false
        resumeAudioAfterPause = false
    }

    // ---------- 倒计时 ----------
    private fun launchCountdownLoop() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (isActive) {
                val rem = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                countdownMs = rem
                val revealAt = if (currentQuestion?.mode == GameMode.INTRO) Scoring.QUESTION_TIME_MS - 2300L else Scoring.OPTIONS_REVEAL_MS
                if (rem <= revealAt && !revealed && !answered) revealOptions()
                if (rem <= 0L) {
                    if (!answered) submitAnswer(-1, 0L)
                    break
                }
                delay(50)
            }
        }
    }

    private fun startCountdown() {
        started = true
        deadline = SystemClock.elapsedRealtime() + Scoring.QUESTION_TIME_MS
        countdownMs = Scoring.QUESTION_TIME_MS
        launchCountdownLoop()
    }

    private fun stopCountdown() {
        countdownJob?.cancel()
        countdownJob = null
    }

    fun askQuit() {
        quitDialogWasPaused = isPaused
        if (!isPaused) pauseTimerForDialog()
        quitDialog = true
    }

    fun cancelQuit() {
        quitDialog = false
        if (!quitDialogWasPaused) resumeTimerAfterDialog()
        quitDialogWasPaused = false
    }

    /** 手动暂停整局：同时冻结计时和正在播放的猜题片段。 */
    fun pauseGame() {
        if (isPaused || answered) return
        isPaused = true
        if (started && !timerPaused) {
            timerPausedRemain = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            timerPaused = true
            stopCountdown()
        }
        resumeAudioAfterPause = audio.state.value.phase == AudioController.Phase.PLAYING
        if (resumeAudioAfterPause) audio.toggle()
    }

    /** 恢复暂停前的倒计时和音频播放状态。 */
    fun resumeGame() {
        if (!isPaused) return
        isPaused = false
        if (timerPaused && started && !answered) {
            timerPaused = false
            deadline = SystemClock.elapsedRealtime() + timerPausedRemain
            launchCountdownLoop()
        }
        if (resumeAudioAfterPause && audio.state.value.phase == AudioController.Phase.PAUSED) audio.toggle()
        resumeAudioAfterPause = false
    }

    fun confirmQuit() {
        quitDialog = false
        quitRun()
    }

    /** 退出确认弹窗打开期间暂停倒计时 */
    private fun pauseTimerForDialog() {
        if (!started || answered || timerPaused) return
        timerPausedRemain = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        timerPaused = true
        stopCountdown()
    }

    private fun resumeTimerAfterDialog() {
        if (!timerPaused || answered) return
        timerPaused = false
        deadline = SystemClock.elapsedRealtime() + timerPausedRemain
        launchCountdownLoop()
    }

    // ---------- 猜题片段 / 高潮 / 试听 ----------
    private fun clipLengthMs(q: Question): Long =
        q.clipSeconds * 1000L + if (Item.EXTEND in itemsUsed) 4000L else 0L

    private fun playClipInternal() {
        val q = currentQuestion ?: return
        activeSources = q.sources
        sourceIdx = 0
        failCount = 0
        playbackError = null
        playMode = PlayMode.CLIP
        clipPlaying = true
        stageHint = q.mode.playingHint()
        playCurrentSource((q.guessStartSec * 1000).toLong(), clipLengthMs(q), 0L)
    }

    private fun playCurrentSource(startMs: Long, lengthMs: Long, loopSpanMs: Long) {
        val src = activeSources.getOrNull(sourceIdx) ?: return
        sourceLine = if (activeSources.size > 1) "${src.label} · 音源 ${sourceIdx + 1}/${activeSources.size}" else src.label
        audio.play(src.url, startMs.coerceAtLeast(0L), lengthMs.coerceAtLeast(1000L), loopSpanMs)
    }

    /** 待播放状态点「播放片段」：开始 40 秒倒计时并播片段 */
    fun playClip() {
        val q = currentQuestion ?: return
        if (answered || started) return
        startCountdown()
        playClipInternal()
    }

    /** 重听（-15 分/次） */
    fun replayClip() {
        val q = currentQuestion ?: return
        if (answered || !started) return
        replays++
        playClipInternal()
    }

    fun revealOptions() {
        if (revealed || answered || !started) return
        revealed = true
        stageHint = (currentQuestion?.mode ?: GameMode.TITLE).revealedHint()
    }

    fun useItem(item: Item) {
        if (answered || item in itemsUsed) return
        val q = currentQuestion ?: return
        when (item) {
            Item.FIFTY -> {
                if (!revealed) return
                val wrong = q.options.indices.filter { it != q.correctIndex }
                eliminated = wrong.shuffled(Random).take(2).toSet()
                toast("已排除两个错误选项（-${item.cost} 分）")
            }
            Item.HINT -> {
                hintInfo = HintInfo(q.song.artist, q.song.releaseYear, q.song.album)
                toast("歌手与年份已显示（-${item.cost} 分）")
            }
            Item.EXTEND -> {
                if (!(started && !revealed)) return
                if (playMode == PlayMode.CLIP && audio.state.value.hasContent) audio.extend(4000L)
                toast("片段延长 4 秒（-${item.cost} 分）")
            }
        }
        itemsUsed = itemsUsed + item
        questionItems = questionItems + item
    }

    fun chooseOption(index: Int) {
        val q = currentQuestion ?: return
        if (answered || !revealed || index in eliminated || index !in q.options.indices) return
        val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        submitAnswer(index, remaining)
    }

    private fun submitAnswer(optionIndex: Int, remainingMs: Long) {
        val currentRun = run ?: return
        if (answered) return
        answered = true
        chosenIndex = if (optionIndex < 0) -1 else optionIndex
        questionChosenIndex = chosenIndex
        revealed = true
        stopCountdown()
        clipPlaying = false
        playMode = PlayMode.NONE
        audio.stop()
        countdownMs = remainingMs.coerceAtLeast(0L)
        val result = try {
            engine.submitAnswer(currentRun, optionIndex, remainingMs, replays, questionItems)
        } catch (_: GameException) {
            answered = false
            return
        }
        outcome = result
        run = result.run
        if (result.summary != null) summary = result.summary
        if (result.correct && !result.review && result.run.streak in STREAK_MILESTONES) streakBurst++
        if (result.timedOut) timeoutSignal++
        stageHint = when {
            result.correct -> "答对了，可回放高潮片段"
            result.timedOut -> "时间到，答案已揭晓"
            else -> "答案已揭晓，可回放高潮片段"
        }
        loadCoverMood(result.question.song)
        startChorusPlayback()
    }

    private fun startChorusPlayback() {
        val q = currentQuestion ?: return
        activeSources = q.sources
        sourceIdx = 0
        failCount = 0
        playMode = PlayMode.CHORUS
        val loopSpan = if (q.fullLength) 0L else PREVIEW_LOOP_MS
        playCurrentSource((q.chorusStartSec * 1000).toLong(), (q.chorusSeconds * 1000).toLong(), loopSpan)
    }

    fun toggleChorus() {
        if (playMode != PlayMode.CHORUS) return
        audio.toggle()
    }

    fun seekChorus(fraction: Float) {
        if (playMode != PlayMode.CHORUS) return
        val len = audio.state.value.rangeLengthMs
        audio.seekToOffset((fraction.coerceIn(0f, 1f) * len).toLong())
    }

    fun nudgeChorus(deltaMs: Long) {
        if (playMode != PlayMode.CHORUS) return
        audio.seekToOffset(audio.state.value.positionMs + deltaMs)
    }

    fun dismissPlaybackError() { playbackError = null }

    /** 手动换音源：切到下一路并从头播放当前片段/高潮 */
    fun switchSource() {
        if (activeSources.size < 2) return
        sourceIdx = (sourceIdx + 1) % activeSources.size
        failCount = 0
        val q = currentQuestion ?: return
        if (playMode == PlayMode.CLIP) {
            clipPlaying = true
            playCurrentSource((q.guessStartSec * 1000).toLong(), clipLengthMs(q), 0L)
        } else if (playMode == PlayMode.CHORUS) {
            playCurrentSource((q.chorusStartSec * 1000).toLong(), (q.chorusSeconds * 1000).toLong(), if (q.fullLength) 0L else PREVIEW_LOOP_MS)
        }
        stageHint = "已手动切换音源：${activeSources[sourceIdx].label}"
    }

    fun retryPlayback() {
        if (answered) return
        playbackError = null
        if (!started) startCountdown()
        playClipInternal()
    }

    private fun handleAudioError(message: String) {
        if (playMode == PlayMode.PREVIEW) {
            clearPreviewState()
            toast("试听加载失败")
            return
        }
        if (activeSources.size > 1 && failCount < activeSources.size) {
            failCount++
            sourceIdx = (sourceIdx + 1) % activeSources.size
            stageHint = "音源加载失败，已自动切换备用音源"
            val q = currentQuestion
            if (q != null && playMode == PlayMode.CLIP) {
                playCurrentSource((q.guessStartSec * 1000).toLong(), clipLengthMs(q), 0L)
            } else if (q != null && playMode == PlayMode.CHORUS) {
                playCurrentSource((q.chorusStartSec * 1000).toLong(), (q.chorusSeconds * 1000).toLong(), if (q.fullLength) 0L else PREVIEW_LOOP_MS)
            }
        } else {
            playMode = PlayMode.NONE
            clipPlaying = false
            playbackError = message
        }
    }

    // ---------- 下一题 / 结算 ----------
    fun next() {
        val currentRun = run ?: return
        if (!answered) return
        audio.stop()
        playMode = PlayMode.NONE
        // 无尽局答错 / 超时后 run.finished = true 且已出结算 → 直接进结算
        if (currentRun.finished) {
            showSummary = true
            return
        }
        if (currentRun.endless) {
            // 无尽：题目快用完时异步续题，续不到就收摊
            if (currentRun.index >= currentRun.questions.size - 1) {
                viewModelScope.launch {
                    preparing = true
                    prepText = "正在续题…"
                    val extended = try {
                        engine.extendRun(currentRun, count = 3) { m -> prepText = m }
                    } catch (_: Exception) {
                        currentRun
                    }
                    preparing = false
                    if (extended.questions.size > currentRun.questions.size) {
                        run = engine.advance(extended)
                        setupQuestion()
                    } else {
                        toast("曲库里的歌用完了，本局结束")
                        quitRun()
                    }
                }
                return
            }
            run = engine.advance(currentRun)
            setupQuestion()
            return
        }
        if (currentRun.isLast) {
            showSummary = true
            return
        }
        run = engine.advance(currentRun)
        setupQuestion()
    }

    // ---------- 试听（列表 / 结算） ----------
    fun togglePreview(song: Song, sources: List<AudioSource>?) {
        val key = song.songKey
        if (previewKey == key) { stopPreview(); return }
        stopPreview()
        previewLoadingKey = key
        viewModelScope.launch {
            val list = sources?.takeIf { it.isNotEmpty() }
                ?: runCatching { withContext(Dispatchers.IO) { engine.previewSources(song) } }.getOrNull().orEmpty()
            if (previewLoadingKey != key) return@launch
            previewLoadingKey = null
            if (list.isEmpty()) { toast("这首歌暂时没有可用试听"); return@launch }
            previewKey = key
            activeSources = list
            sourceIdx = 0
            failCount = 0
            playMode = PlayMode.PREVIEW
            playCurrentSource(0L, PREVIEW_LENGTH_MS, 0L)
        }
    }

    fun stopPreview() {
        clearPreviewState()
        if (playMode == PlayMode.PREVIEW) {
            playMode = PlayMode.NONE
            audio.stop()
        }
    }

    fun togglePreviewPause() {
        if (playMode == PlayMode.PREVIEW) audio.toggle()
    }

    fun seekPreviewTo(fraction: Float) {
        if (playMode == PlayMode.PREVIEW) {
            val len = audio.state.value.rangeLengthMs
            audio.seekToOffset((fraction.coerceIn(0f, 1f) * len).toLong())
        }
    }

    fun nudgePreview(deltaMs: Long) {
        if (playMode == PlayMode.PREVIEW) audio.seekToOffset(audio.state.value.positionMs + deltaMs)
    }

    private fun clearPreviewState() {
        previewKey = null
        previewLoadingKey = null
    }

    // ---------- 封面主色 ----------
    private fun loadCoverMood(song: Song) {
        val url = song.coverUrl
        if (url.isBlank()) { coverColor = fallbackColor(song.title + song.artist); return }
        viewModelScope.launch {
            val color = withContext(Dispatchers.IO) {
                val bmp = runCatching { CoverLoader.load(url) }.getOrNull()
                if (bmp == null) null else averageColorOf(bmp)
            }
            coverColor = color ?: fallbackColor(song.title + song.artist)
        }
    }

    private fun averageColorOf(bmp: android.graphics.Bitmap): Color? {
        return try {
            val size = 16
            val scaled = android.graphics.Bitmap.createScaledBitmap(bmp, size, size, true)
            val pixels = IntArray(size * size)
            scaled.getPixels(pixels, 0, size, 0, 0, size, size)
            if (scaled !== bmp) scaled.recycle()
            var r = 0L; var g = 0L; var b = 0L; var n = 0
            for (px in pixels) {
                val a = (px ushr 24) and 0xFF
                if (a < 40) continue
                r += (px ushr 16) and 0xFF
                g += (px ushr 8) and 0xFF
                b += px and 0xFF
                n++
            }
            if (n == 0) null else Color((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
        } catch (_: Exception) { null }
    }

    private fun fallbackColor(seed: String): Color {
        var h = 0
        for (ch in seed) h = (h * 31 + ch.code) % 360
        val s = 0.55f; val l = 0.45f
        val c = (1 - kotlin.math.abs(2 * l - 1)) * s
        val x = c * (1 - kotlin.math.abs((h / 60f) % 2 - 1))
        val m = l - c / 2
        val (r1, g1, b1) = when {
            h < 60 -> Triple(c, x, 0f)
            h < 120 -> Triple(x, c, 0f)
            h < 180 -> Triple(0f, c, x)
            h < 240 -> Triple(0f, x, c)
            h < 300 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color((r1 + m).coerceIn(0f, 1f), (g1 + m).coerceIn(0f, 1f), (b1 + m).coerceIn(0f, 1f))
    }

    override fun onCleared() {
        stopCountdown()
        audio.release()
        super.onCleared()
    }

    companion object {
        const val PREVIEW_LOOP_MS = 30_000L
        const val PREVIEW_LENGTH_MS = 25_000L
        private val STREAK_MILESTONES = setOf(3, 5, 8, 10)
    }
}
