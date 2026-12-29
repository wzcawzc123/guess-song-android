package com.xune.guesssong.game

import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.QuestionPlanner
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.core.SongText
import com.xune.guesssong.data.AudioSource
import com.xune.guesssong.data.CachedPool
import com.xune.guesssong.data.CategoryDto
import com.xune.guesssong.data.GameStore
import com.xune.guesssong.data.GatewayClient
import com.xune.guesssong.data.PreviewClient
import com.xune.guesssong.data.Song
import com.xune.guesssong.data.toSong
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.UUID
import kotlin.random.Random

/**
 * 出题引擎：曲库载入 / 选歌 / 音源解析 / 计分，规则移植自 Web 版 server.js。
 * 全部在调用方协程中执行；内部缓存在主线程串行访问。
 */
class GameEngine(
    private val gateway: GatewayClient,
    private val previews: PreviewClient,
    private val store: GameStore,
    private val random: Random = Random.Default,
) {
    private val poolMem = mutableMapOf<String, List<Song>>()
    private var poolCache: MutableMap<String, CachedPool>? = null

    private fun cache(): MutableMap<String, CachedPool> {
        poolCache?.let { return it }
        val loaded = store.readPoolCache().toMutableMap()
        poolCache = loaded
        return loaded
    }

    suspend fun categories(): List<CategoryInfo> {
        val remote = runCatching { gateway.categories() }.getOrNull()
        if (remote.isNullOrEmpty()) return Categories.FALLBACK
        return remote.map { CategoryInfo(it.key, it.label, it.artists) }
    }

    /** 载入某分类的曲目元数据（优先内存 → 7 天文件缓存 → 网关分页拉取） */
    suspend fun pool(categoryKey: String, force: Boolean = false, status: ((String) -> Unit)? = null): List<Song> {
        poolMem[categoryKey]?.let { return it }
        val cache = cache()
        val cached = cache[categoryKey]
        if (!force && cached != null && cached.songs.isNotEmpty() &&
            System.currentTimeMillis() - cached.builtAt < GameStore.POOL_TTL_MS
        ) {
            poolMem[categoryKey] = cached.songs
            return cached.songs
        }
        status?.invoke("正在载入曲库…")
        val songs = fetchGatewayPool(categoryKey)
        if (songs.isNotEmpty()) {
            cache[categoryKey] = CachedPool(System.currentTimeMillis(), songs)
            store.writePoolCache(cache)
            poolMem[categoryKey] = songs
        }
        return songs
    }

    private suspend fun fetchGatewayPool(categoryKey: String): List<Song> {
        val byKey = LinkedHashMap<String, Song>()
        var offset = 0
        repeat(POOL_PAGES_PER_CATEGORY) {
            val page = gateway.tracks(category = categoryKey, limit = POOL_PAGE_SIZE, offset = offset)
            for (track in page.tracks) {
                if (track.title.isBlank() || track.artist.isBlank()) continue
                val song = track.toSong(categoryKey)
                byKey.putIfAbsent(song.songKey, song)
            }
            offset += POOL_PAGE_SIZE
            if (!page.hasMore || page.tracks.isEmpty()) return byKey.values.toList()
        }
        return byKey.values.toList()
    }

    // ---------- 组局 ----------

    suspend fun buildRun(request: RunRequest, status: ((String) -> Unit)? = null): Run {
        val difficulty = request.difficulty
        val seen = store.state.value.seen.toSet()
        val picked = mutableSetOf<String>()
        val categoryInfos = categories()

        val planned: List<Planned>
        val label: String

        when (request.categoryKey) {
            Categories.CUSTOM -> {
                val custom = planCustom(request, seen, picked, status)
                planned = custom.plans
                label = custom.label
            }
            Categories.MIX -> {
                val keys = categoryInfos.map { it.key }.ifEmpty { Categories.FALLBACK.map { it.key } }
                val pools = loadPools(keys, status)
                val usable = keys.filter { !pools[it].isNullOrEmpty() }
                if (usable.isEmpty()) throw GameException("曲库载入失败：网关没有返回任何曲目，请检查服务器地址与 API Key")
                val all = usable.flatMap { pools[it].orEmpty() }.distinctBy { it.songKey }
                val quotas = QuestionPlanner.allocate(QuestionPlanner.mixWeights(usable), QUESTIONS_PER_RUN)
                val chosen = mutableListOf<Song>()
                for ((key, quota) in quotas) {
                    chosen += pickUnseen(pools[key].orEmpty(), quota, seen, picked)
                }
                if (chosen.size < QUESTIONS_PER_RUN) {
                    for (key in usable) {
                        if (chosen.size >= QUESTIONS_PER_RUN) break
                        chosen += pickUnseen(pools[key].orEmpty(), QUESTIONS_PER_RUN - chosen.size, seen, picked)
                    }
                }
                if (chosen.size < QUESTIONS_PER_RUN) throw GameException("曲库里没出过的歌不够一局了，重置出歌记录再来")
                planned = chosen.shuffled(random).map { Planned(it, all) }
                label = "全曲库混搭"
            }
            else -> {
                val info = categoryInfos.firstOrNull { it.key == request.categoryKey }
                val pool = pool(request.categoryKey, status = status)
                val displayName = info?.label ?: request.categoryKey
                if (pool.isEmpty()) throw GameException("曲库「$displayName」载入失败：网关没有返回曲目，请检查服务器地址与 API Key")
                val picks = pickUnseen(pool, QUESTIONS_PER_RUN, seen, picked)
                if (picks.size < QUESTIONS_PER_RUN) throw GameException("这个曲库里没出过的歌凑不齐一局了，重置出歌记录或换个分类试试")
                planned = picks.map { Planned(it, pool) }
                label = displayName
            }
        }

        status?.invoke("正在核实音源…")
        val questions = mutableListOf<Question>()
        for (item in planned) {
            var question = prepareQuestion(item.song, item.distractPool, difficulty, questions.size)
            var tries = 0
            while (question == null && tries < 5) {
                val replacement = item.distractPool
                    .filter { it.songKey !in seen && it.songKey !in picked }
                    .randomOrNull(random)
                    ?: break
                picked += replacement.songKey
                question = prepareQuestion(replacement, item.distractPool, difficulty, questions.size)
                tries++
            }
            if (question == null) throw GameException("有歌曲音源全部失效且无可替换歌曲，请稍后重试")
            questions += question
        }
        store.markSeen(questions.map { it.song.songKey })
        return Run(
            id = UUID.randomUUID().toString(),
            label = label,
            categoryKey = request.categoryKey,
            difficulty = difficulty,
            questions = questions,
        )
    }

    private data class Planned(val song: Song, val distractPool: List<Song>)
    private data class CustomPlan(val plans: List<Planned>, val label: String)

    private suspend fun loadPools(keys: List<String>, status: ((String) -> Unit)?): Map<String, List<Song>> = coroutineScope {
        keys.map { key -> async { key to pool(key, status = status) } }.awaitAll().toMap()
    }

    private fun pickUnseen(pool: List<Song>, count: Int, seen: Set<String>, picked: MutableSet<String>): List<Song> {
        if (count <= 0) return emptyList()
        val candidates = pool.filter { it.songKey !in seen && it.songKey !in picked }.shuffled(random)
        val chosen = candidates.take(count)
        for (song in chosen) picked += song.songKey
        return chosen
    }

    private suspend fun planCustom(
        request: RunRequest,
        seen: Set<String>,
        picked: MutableSet<String>,
        status: ((String) -> Unit)?,
    ): CustomPlan {
        val artists = request.artists.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (artists.isEmpty()) throw GameException("请先添加至少一位歌手")
        status?.invoke("正在查询歌手曲目…")
        val perArtist = coroutineScope {
            artists.map { artist ->
                async {
                    val fromGateway = runCatching { gatewayArtistSongs(artist) }.getOrNull().orEmpty()
                    val songs = if (fromGateway.isNotEmpty()) {
                        fromGateway
                    } else {
                        runCatching { previews.artistSongs(artist) }.getOrNull().orEmpty()
                            .map { it.copy(category = Categories.CUSTOM) }
                    }
                    artist to songs
                }
            }.awaitAll()
        }
        val missing = perArtist.filter { it.second.isEmpty() }.map { it.first }
        val usable = perArtist.filter { it.second.isNotEmpty() }
        if (usable.isEmpty()) throw GameException("这些歌手暂时查不到带试听的歌，换个名字试试")

        val all = usable.flatMap { it.second }.distinctBy { it.songKey }
        val queues = usable.map { (_, songs) ->
            songs.filter { it.songKey !in seen }.shuffled(random).toMutableList()
        }
        val chosen = mutableListOf<Song>()
        var cursor = 0
        while (chosen.size < QUESTIONS_PER_RUN) {
            var progressed = false
            for (offset in queues.indices) {
                if (chosen.size >= QUESTIONS_PER_RUN) break
                val queue = queues[(cursor + offset) % queues.size]
                while (queue.isNotEmpty() && (queue.first().songKey in picked || queue.first().songKey in seen)) {
                    queue.removeAt(0)
                }
                if (queue.isNotEmpty()) {
                    val song = queue.removeAt(0)
                    picked += song.songKey
                    chosen += song
                    progressed = true
                }
            }
            cursor++
            if (!progressed) break
        }
        if (chosen.size < QUESTIONS_PER_RUN) throw GameException("这个组合里没出过的歌凑不齐一局，重置出歌记录或多加几位歌手试试")

        val defaultName = if (artists.size <= 3) artists.joinToString("、") else "${artists[0]} 等 ${artists.size} 位歌手混搭"
        var label = request.comboName?.trim()?.takeIf { it.isNotEmpty() } ?: defaultName
        if (missing.isNotEmpty()) label += "（${missing.joinToString("、")} 未查到，已跳过）"
        store.saveCombo(artists, request.comboName, defaultName)
        return CustomPlan(chosen.map { Planned(it, all) }, label)
    }

    private suspend fun gatewayArtistSongs(artist: String): List<Song> {
        val tracks = gateway.tracks(artist = artist, limit = 30).tracks
        return tracks.map { it.toSong(Categories.CUSTOM) }
            .filter { it.title.isNotBlank() && SongText.artistMatches(it.artist, artist) }
            .distinctBy { it.songKey }
    }

    // ---------- 出题与音源 ----------

    private data class ResolvedSources(val sources: List<AudioSource>, val fullLength: Boolean)

    private suspend fun resolveSources(song: Song): ResolvedSources? {
        if (song.provider == Song.PROVIDER_GATEWAY) {
            val full = runCatching { gateway.sources(song.id) }.getOrNull().orEmpty()
            if (full.isNotEmpty()) return ResolvedSources(full, true)
        }
        val preview = runCatching { previews.previewSources(song) }.getOrNull().orEmpty()
        if (preview.isNotEmpty()) return ResolvedSources(preview, false)
        return null
    }

    private suspend fun prepareQuestion(
        song: Song,
        distractPool: List<Song>,
        difficulty: Difficulty,
        questionIndex: Int,
    ): Question? {
        val resolved = resolveSources(song) ?: return null
        val (options, correctIndex) = QuestionPlanner.makeOptions(song.title, distractPool.map { it.title }, random)
        if (options.size < 2) return null
        val timing = QuestionPlanner.timing(
            difficulty = difficulty,
            fullLength = resolved.fullLength,
            durationMs = song.durationMs,
            chorusStartMs = song.chorusStartMs,
            chorusEndMs = song.chorusEndMs,
        )
        return Question(
            song = song,
            sources = resolved.sources,
            options = options,
            correctIndex = correctIndex,
            guessStartSec = timing.guessStartSec,
            clipSeconds = QuestionPlanner.clipSeconds(difficulty, questionIndex),
            chorusStartSec = timing.chorusStartSec,
            chorusSeconds = timing.chorusSeconds,
            fullLength = resolved.fullLength,
        )
    }

    // ---------- 计分 ----------

    fun submitAnswer(run: Run, optionIndex: Int, remainingMs: Long, replays: Int): AnswerOutcome {
        val question = run.questions.getOrNull(run.index) ?: throw GameException("题目不存在")
        if (question.answered) throw GameException("这题已经答过了")
        val timedOut = optionIndex < 0
        val correct = !timedOut && optionIndex == question.correctIndex
        val streakAfter = if (correct) run.streak + 1 else 0
        val delta = Scoring.scoreDelta(correct, run.difficulty, remainingMs, streakAfter, replays)
        val updatedQuestion = question.copy(chosenIndex = if (timedOut) -1 else optionIndex, scoreDelta = delta)
        val score = run.score + delta
        val correctCount = run.correct + if (correct) 1 else 0
        val updatedRun = run.copy(
            questions = run.questions.toMutableList().also { it[run.index] = updatedQuestion },
            score = score,
            streak = streakAfter,
            correct = correctCount,
        )
        if (!run.isLast) return AnswerOutcome(updatedQuestion, updatedRun, correct, timedOut, delta, null)

        val finished = updatedRun.copy(finished = true)
        store.recordRun(run.label, run.difficulty.label, score, correctCount, run.total)
        val summary = RunSummary(
            runId = run.id,
            label = run.label,
            difficulty = run.difficulty,
            score = score,
            correct = correctCount,
            total = run.total,
            songs = finished.questions.map { it.song },
        )
        return AnswerOutcome(updatedQuestion, finished, correct, timedOut, delta, summary)
    }

    fun advance(run: Run): Run = if (run.isLast) run else run.copy(index = run.index + 1)

    companion object {
        const val QUESTIONS_PER_RUN = 10
        const val POOL_PAGE_SIZE = 100
        const val POOL_PAGES_PER_CATEGORY = 3
    }
}
