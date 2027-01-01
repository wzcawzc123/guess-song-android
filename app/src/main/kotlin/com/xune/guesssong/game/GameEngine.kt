package com.xune.guesssong.game

import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.core.QuestionPlanner
import com.xune.guesssong.core.ArtistPlanner
import com.xune.guesssong.core.EraPlanner
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.core.SongText
import com.xune.guesssong.data.AudioSource
import com.xune.guesssong.data.CachedPool
import com.xune.guesssong.data.CategoryDto
import com.xune.guesssong.data.GameStore
import com.xune.guesssong.data.GatewayClient
import com.xune.guesssong.data.PreviewClient
import com.xune.guesssong.data.Song
import com.xune.guesssong.data.TracksPageDto
import com.xune.guesssong.data.toSong
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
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
    suspend fun pool(
        categoryKey: String,
        force: Boolean = false,
        status: ((String) -> Unit)? = null,
        pages: Int = POOL_PAGES_PER_CATEGORY,
    ): List<Song> {
        poolMem[categoryKey]?.let { return it }
        val cache = cache()
        val cached = cache[categoryKey]
        if (!force && cached != null && cached.songs.isNotEmpty() &&
            cached.chorusVersion == GameStore.CHORUS_VERSION &&
            System.currentTimeMillis() - cached.builtAt < GameStore.POOL_TTL_MS
        ) {
            poolMem[categoryKey] = cached.songs
            return cached.songs
        }
        status?.invoke("正在载入曲库…")
        val songs = fetchGatewayPool(categoryKey, pages = pages)
        if (songs.isNotEmpty()) {
            cache[categoryKey] = CachedPool(GameStore.CHORUS_VERSION, System.currentTimeMillis(), songs)
            store.writePoolCache(cache)
            poolMem[categoryKey] = songs
        }
        return songs
    }

    private suspend fun fetchGatewayPool(categoryKey: String, pages: Int = POOL_PAGES_PER_CATEGORY): List<Song> {
        // 第一页兼作探针：用 pool_total 算出真实需要几页，
        // 小池分类不必白拉 10 次，大池分类又不会被旧版的 8 页截断。
        val first = runCatching {
            gateway.tracks(category = categoryKey, limit = POOL_PAGE_SIZE, offset = 0)
        }.getOrNull() ?: return emptyList()

        val pageCount = if (!first.hasMore) 1 else pagesNeeded(first.poolTotal, POOL_PAGE_SIZE, pages)
        val pagesData = arrayOfNulls<TracksPageDto>(pageCount)
        pagesData[0] = first

        if (pageCount > 1) {
            // 并发翻页：限 4 路，避免把网关/上游打爆
            val gate = Semaphore(POOL_FETCH_CONCURRENCY)
            coroutineScope {
                (1 until pageCount).map { index ->
                    async {
                        gate.withPermit {
                            // 单页失败不让整局失败：丢这一页，剩下的照样能开局
                            runCatching {
                                gateway.tracks(
                                    category = categoryKey,
                                    limit = POOL_PAGE_SIZE,
                                    offset = index * POOL_PAGE_SIZE,
                                )
                            }.getOrNull()
                        }
                    }
                }.awaitAll().forEachIndexed { i, page -> pagesData[i + 1] = page }
            }
        }

        val byKey = LinkedHashMap<String, Song>()
        for (page in pagesData) {
            if (page == null) continue
            for (track in page.tracks) {
                if (track.title.isBlank() || track.artist.isBlank()) continue
                val song = track.toSong(categoryKey)
                byKey.putIfAbsent(song.songKey, song)
            }
        }
        return byKey.values.toList()
    }

    // ---------- 组局 ----------

    suspend fun buildRun(request: RunRequest, status: ((String) -> Unit)? = null): Run {
        val difficulty = request.difficulty
        val seen = request.seenOverride ?: store.state.value.seen.toSet()
        val picked = mutableSetOf<String>()
        val categoryInfos = categories()
        // 每日挑战：同一天给同一个种子，所有人抽到同一套题；普通局沿用默认随机
        val rng: Random = request.dailySeed?.let { Random(it) } ?: random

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
                    chosen += pickUnseen(pools[key].orEmpty(), quota, seen, picked, request.mode, rng)
                }
                if (chosen.size < QUESTIONS_PER_RUN) {
                    for (key in usable) {
                        if (chosen.size >= QUESTIONS_PER_RUN) break
                        chosen += pickUnseen(pools[key].orEmpty(), QUESTIONS_PER_RUN - chosen.size, seen, picked, request.mode, rng)
                    }
                }
                if (request.relaxShortage && chosen.size < QUESTIONS_PER_RUN) {
                    // 可用新歌不够时重出旧歌：按「最久没打过」的顺序回补，避免刚玩过的歌立刻重现
                    val ordered = request.seenOrder.ifEmpty { seen.toList() }
                    val short = QUESTIONS_PER_RUN - chosen.size
                    chosen += pickOldestFirst(usable.flatMap { pools[it].orEmpty() }, short, ordered, picked, request.mode)
                }
                if (chosen.size < MIN_QUESTIONS) throw GameException("曲库里可出的歌不够一局（至少需要 $MIN_QUESTIONS 首），换个分类试试")
                planned = chosen.shuffled(random).map { Planned(it, all) }
                label = "全曲库混搭"
            }
            else -> {
                val info = categoryInfos.firstOrNull { it.key == request.categoryKey }
                val pool = pool(request.categoryKey, status = status)
                val displayName = info?.label ?: request.categoryKey
                if (pool.isEmpty()) throw GameException("曲库「$displayName」载入失败：网关没有返回曲目，请检查服务器地址与 API Key")
                val picks = pickUnseen(pool, QUESTIONS_PER_RUN, seen, picked, request.mode, rng)
                // 题量提到 20 后，小曲池分类（如 90 年代 101 首）出过多局后会不够 20 首。
                // 这里放宽到「有多少出多少」，只要够 MIN_QUESTIONS 就照常开局，
                // 不再因为差几首就整局开不了。
                val finalPicks = if (request.relaxShortage && picks.size < QUESTIONS_PER_RUN) {
                    val ordered = request.seenOrder.ifEmpty { seen.toList() }
                    picks + pickOldestFirst(pool, QUESTIONS_PER_RUN - picks.size, ordered, picked, request.mode)
                } else picks
                if (finalPicks.size < MIN_QUESTIONS) throw GameException("这个曲库里可出的歌凑不齐一局（至少需要 $MIN_QUESTIONS 首），换个分类试试")
                planned = finalPicks.map { Planned(it, pool) }
                label = displayName
            }
        }

        status?.invoke("正在核实音源…")
        val mode = request.mode
        // 并发核音源：prepareQuestion 里每首都要向网关现取网易云/QQ 直链（约 1s/首），
        // 20 首串行就是 20~30 秒，平板上尤其明显。改为有界并发（最多 8 路），
        // 既不打爆网关/上游，又把冷缓存备题从 ~25s 压到 ~3s。
        // 用 semaphore 控并发，结果按下标回填，保证题目顺序不变。
        val total = planned.size
        var done = 0
        val results = arrayOfNulls<Question>(total)
        val gate = Semaphore(8)
        // 兜底替换歌的全局占位表：并发任务必须一起抢同一份占位，
        // 否则多个任务各自只看「原始计划」，会同时换成同一首歌 → 一局出现重复曲目。
        val reserved: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
        reserved.addAll(planned.map { it.song.songKey })
        reserved.addAll(seen)
        coroutineScope {
            planned.mapIndexed { idx, item ->
                async {
                    gate.withPermit {
                        var question = prepareQuestion(item.song, item.distractPool, difficulty, idx, mode, rng)
                        var tries = 0
                        while (question == null && tries < 5) {
                            // 逐个候选原子占位：add 成功才允许使用，保证并发下也不会撞歌
                            var accepted: Song? = null
                            for (cand in item.distractPool.shuffled(random)) {
                                if (tries >= 5) break
                                if (!canQuiz(cand, mode)) continue
                                if (!reserved.add(cand.songKey)) continue
                                tries++
                                val q = prepareQuestion(cand, item.distractPool, difficulty, idx, mode, rng)
                                if (q != null) {
                                    question = q
                                    accepted = cand
                                    break
                                }
                            }
                            if (accepted == null) break
                        }
                        results[idx] = question
                        done++
                        status?.invoke("正在核实音源… $done / $total")
                    }
                }
            }.awaitAll()
        }
        val questions = results.filterNotNull().toMutableList()
        if (questions.size < total) throw GameException(modeFailHint(mode))
        // 防御性自检：万一仍有重复（历史上并发替换撞车），这里剔除重复曲目而不是把重复题发给玩家
        val uniqueKeys = mutableSetOf<String>()
        val deduped = questions.filter { q ->
            val k = q.song.songKey
            if (k in uniqueKeys) false else { uniqueKeys += k; true }
        }
        if (deduped.size != questions.size) {
            val dropped = questions.size - deduped.size
            kotlin.runCatching { android.util.Log.w("GameEngine", "去除重复曲目 $dropped 首：${questions.map { it.song.title }}") }
            questions.clear()
            questions.addAll(deduped)
            if (questions.size < MIN_QUESTIONS) throw GameException(modeFailHint(mode))
        }
        if (request.recordSeen) store.markSeen(questions.map { it.song.songKey })
        return Run(
            id = UUID.randomUUID().toString(),
            label = label,
            categoryKey = request.categoryKey,
            difficulty = difficulty,
            questions = questions,
            mode = mode,
            endless = request.endless,
            daily = request.dailySeed != null,
        )
    }

    /** 出不了题时按玩法给不同提示——「猜年代」缺年份和「音源失效」是两回事 */
    /** 从全曲歌词挑两句不含歌名的句子作为「看词猜歌」题干（存进 lyrics 供页面展示） */
    private fun pickLyricQuizLines(lines: List<com.xune.guesssong.data.LyricLine>, title: String): List<com.xune.guesssong.data.LyricLine> {
        val normTitle = SongText.normalize(title)
        val clean = lines.filter { line ->
            val t = line.text.trim()
            t.length in 4..22 && (normTitle.isEmpty() || !SongText.normalize(t).contains(normTitle))
        }
        if (clean.size < 2) return emptyList()
        val start = if (clean.size > 2) random.nextInt(clean.size - 1) else 0
        val pair = clean.subList(start, start + 2)
        // 返回恰好这两句（截到 2 句），UI 层直接展示
        return listOf(pair.first(), pair.last()).distinctBy { it.text }.ifEmpty { clean.take(2) }
    }

    private fun modeFailHint(mode: GameMode): String = when (mode) {
        GameMode.ERA -> "这个曲库里带发行年份的歌不够出一局「猜年代」，换个分类或改玩猜歌名"
        GameMode.ARTIST -> "这个曲库里可用的歌手不够凑一局「猜歌手」，换个分类或改玩猜歌名"
        GameMode.INTRO -> "前奏曲目的可用音源不足，换个曲库试试"
        GameMode.LYRIC -> "这个曲库里带歌词的歌不够出一局「看词猜歌」，换个分类试试"
        GameMode.TITLE -> "有歌曲音源全部失效且无可替换歌曲，请稍后重试"
    }

    private data class Planned(val song: Song, val distractPool: List<Song>)
    private data class CustomPlan(val plans: List<Planned>, val label: String)

    private suspend fun loadPools(keys: List<String>, status: ((String) -> Unit)?): Map<String, List<Song>> = coroutineScope {
        // 混搭开局冷缓存时 12 分类 × 3 页 = 36 个网关请求，首个请求要现抓网易云歌单（可达 28s/个），
        // 12 路并发互抢上游导致 80 秒。每分类拉 1 页（100 首）已足够 20 题，请求数降到 12，
        // 并把并发限制在 6 路，避免打爆上游。
        val gate = Semaphore(6)
        keys.map { key ->
            async {
                gate.withPermit {
                    key to pool(key, force = false, status = status, pages = 1)
                }
            }
        }.awaitAll().toMap()
    }

    private fun pickUnseen(
        pool: List<Song>,
        count: Int,
        seen: Set<String>,
        picked: MutableSet<String>,
        mode: GameMode = GameMode.TITLE,
        rng: Random = random,
    ): List<Song> {
        if (count <= 0) return emptyList()
        // 先按玩法筛一遍：年代题没年份、歌手题没歌手的歌直接排除，
        // 否则会在 prepareQuestion 里失败再换歌，白跑一轮音源请求
        val candidates = pool
            .filter { it.songKey !in seen && it.songKey !in picked && canQuiz(it, mode) }
            .shuffled(random)
        val chosen = mutableListOf<Song>()
        // 歌手去重：一局里同一位歌手最多出 MAX_PER_ARTIST 首，避免「整局都是周杰伦」。
        // 先按限额捡一遍；凑不够再放宽重捡（曲池小的分类不能因为限额直接报错）。
        val artistCount = mutableMapOf<String, Int>()
        for (song in candidates) {
            if (chosen.size >= count) break
            val a = SongText.primaryArtist(song.artist)
            val used = artistCount[a] ?: 0
            if (used >= MAX_PER_ARTIST) continue
            artistCount[a] = used + 1
            chosen += song
        }
        if (chosen.size < count) {
            val taken = chosen.map { it.songKey }.toSet()
            for (song in candidates) {
                if (chosen.size >= count) break
                if (song.songKey in taken) continue
                chosen += song
            }
        }
        for (song in chosen) picked += song.songKey
        return chosen
    }

    /**
     * 题量不足必须重出旧歌时的选法：严格按「最久没打过」的顺序回补。
     *
     * 之前直接 emptySet() 随机抓，导致 100 首的曲库打到第三局就频繁抽到刚玩过的歌，
     * 体感上「一直在重复」。这里用 seenOrder（最旧在前）保证同一首歌的重现间隔最大化。
     */
    private fun pickOldestFirst(
        pool: List<Song>,
        count: Int,
        seenOrder: List<String>,
        picked: MutableSet<String>,
        mode: com.xune.guesssong.core.GameMode,
    ): List<Song> {
        if (count <= 0) return emptyList()
        val byKey = pool.associateBy { it.songKey }
        val out = mutableListOf<Song>()
        val taken: MutableSet<String> = picked
        // 先按最旧顺序整轮扫一遍
        for (k in seenOrder) {
            if (out.size >= count) break
            if (k in taken) continue
            val song = byKey[k] ?: continue
            if (!canQuiz(song, mode)) continue
            taken += k
            out += song
        }
        // 还差就说明曲池里没被记录过的漏网歌曲，按池序补齐
        if (out.size < count) {
            for (song in pool) {
                if (out.size >= count) break
                if (song.songKey in taken) continue
                if (!canQuiz(song, mode)) continue
                taken += song.songKey
                out += song
            }
        }
        return out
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
            songs.filter { it.songKey !in seen && canQuiz(it, request.mode) }.shuffled(random).toMutableList()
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
        if (request.relaxShortage && chosen.size < QUESTIONS_PER_RUN) {
            val ordered = request.seenOrder.ifEmpty { seen.toList() }
            chosen += pickOldestFirst(all, QUESTIONS_PER_RUN - chosen.size, ordered, picked, request.mode)
        }
        if (chosen.size < MIN_QUESTIONS) throw GameException("这个组合里可出的歌凑不齐一局（至少需要 $MIN_QUESTIONS 首），多加几位歌手试试")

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

    private data class ResolvedSources(
        val sources: List<AudioSource>,
        val fullLength: Boolean,
        /** 网关顺带返回的 QQ 音乐歌曲页（揭晓卡右上角 QQ 图标用） */
        val qqMusicUrl: String = "",
        /** 全曲歌词行（卡拉OK滚动用） */
        val lyrics: List<com.xune.guesssong.data.LyricLine> = emptyList(),
    )

    private suspend fun resolveSources(song: Song): ResolvedSources? {
        var qqUrl = song.qqMusicUrl
        if (song.provider == Song.PROVIDER_GATEWAY) {
            val full = runCatching { gateway.sources(song.id) }.getOrNull()
            if (full != null) {
                if (full.qqMusicUrl.isNotBlank()) qqUrl = full.qqMusicUrl
                if (full.sources.isNotEmpty()) return ResolvedSources(full.sources, true, qqUrl, full.lyrics)
            }
        }
        val preview = runCatching { previews.previewSources(song) }.getOrNull().orEmpty()
        if (preview.isNotEmpty()) return ResolvedSources(preview, false, qqUrl)
        return null
    }

    private suspend fun prepareQuestion(
        song: Song,
        distractPool: List<Song>,
        difficulty: Difficulty,
        questionIndex: Int,
        mode: GameMode = GameMode.TITLE,
        rng: Random = random,
    ): Question? {
        val resolved = resolveSources(song) ?: return null
        if (mode == GameMode.LYRIC && pickLyricQuizLines(resolved.lyrics, song.title).isEmpty()) return null
        val (options, correctIndex) = buildOptions(song, distractPool, mode, rng)
        if (options.size < 2 || correctIndex < 0) return null
        val timing = QuestionPlanner.timing(
            difficulty = difficulty,
            fullLength = resolved.fullLength,
            durationMs = song.durationMs,
            chorusStartMs = song.chorusStartMs,
            chorusEndMs = song.chorusEndMs,
        )
        val showSong = if (resolved.qqMusicUrl.isNotBlank() && song.qqMusicUrl.isBlank()) {
            song.copy(qqMusicUrl = resolved.qqMusicUrl)
        } else song
        return Question(
            song = showSong,
            sources = resolved.sources,
            lyrics = if (mode == GameMode.LYRIC) pickLyricQuizLines(resolved.lyrics, song.title) else resolved.lyrics,
            options = options,
            correctIndex = correctIndex,
            mode = mode,
            guessStartSec = timing.guessStartSec,
            clipSeconds = when (mode) {
                GameMode.INTRO -> 2
                GameMode.LYRIC -> 12
                else -> QuestionPlanner.clipSeconds(difficulty, questionIndex)
            },
            chorusStartSec = timing.chorusStartSec,
            chorusSeconds = timing.chorusSeconds,
            fullLength = resolved.fullLength,
        )
    }

    /** 按玩法生成选项；无法生成时返回空列表，由调用方换歌 */
    private fun buildOptions(
        song: Song,
        distractPool: List<Song>,
        mode: GameMode,
        rng: Random = random,
    ): Pair<List<String>, Int> =
        when (mode) {
            GameMode.TITLE, GameMode.INTRO, GameMode.LYRIC -> QuestionPlanner.makeOptions(song.title, distractPool.map { it.title }, rng)
            GameMode.ARTIST -> ArtistPlanner.makeOptions(song, distractPool, rng)
            GameMode.ERA -> {
                val bucket = EraPlanner.bucketOf(song.releaseYear)
                if (bucket == null) emptyList<String>() to -1 else EraPlanner.makeOptions(bucket, rng)
            }
        }

    /** 这首歌能否用于指定玩法（年代题需要发行年份，歌手题需要歌手名） */
    private fun canQuiz(song: Song, mode: GameMode): Boolean = when (mode) {
        GameMode.TITLE, GameMode.INTRO -> song.title.isNotBlank()
        GameMode.LYRIC -> song.title.isNotBlank()
        GameMode.ARTIST -> ArtistPlanner.canQuiz(song)
        GameMode.ERA -> EraPlanner.canQuiz(song)
    }

    /** 试听/列表里播放某首歌：解析可用音源（优先完整曲，否则试听） */
    suspend fun previewSources(song: Song): List<AudioSource> = resolveSources(song)?.sources.orEmpty()

    // ---------- 复习局 ----------

    /**
     * 复习局：从错题本 / 收藏 / 混合里随机抽题（最多 10 题），不计分、不写战绩、不标记已出。
     * 答对错题本里的歌会把它移出错题本。
     */
    suspend fun buildReviewRun(
        mode: ReviewMode,
        gameMode: GameMode = GameMode.TITLE,
        status: ((String) -> Unit)? = null,
    ): Run {
        val game = store.state.value
        val sourceList = when (mode) {
            ReviewMode.WRONG -> game.wrongBook
            ReviewMode.FAVORITES -> game.favorites
            ReviewMode.MIX -> (game.wrongBook + game.favorites).distinctBy { it.key }
        }
        val songs = sourceList.shuffled(random).take(QUESTIONS_PER_RUN)
        if (songs.isEmpty()) throw GameException(
            when (mode) {
                ReviewMode.WRONG -> "错题本还是空的，先去答错几题再来"
                ReviewMode.FAVORITES -> "还没有收藏，在揭晓或结算页点 ♥ 收藏几首吧"
                ReviewMode.MIX -> "错题本和收藏都还是空的"
            },
        )
        val pools = cache().values.flatMap { it.songs }.ifEmpty { songs.map { it.song } }
        status?.invoke("正在准备复习题…")
        // 复习局也并发核音源，保持原顺序且空题跳过
        val gate = Semaphore(8)
        val reviewResults = coroutineScope {
            songs.mapIndexed { idx, item ->
                async {
                    gate.withPermit {
                        // 关键：把当前玩法传进去，否则复习局永远按猜歌名出题（与用户玩法不符）
                        prepareQuestion(item.song, pools, Difficulty.EASY, idx, gameMode)
                            ?.takeIf { it.options.size >= 2 }
                    }
                }
            }.awaitAll()
        }
        val questions = reviewResults.filterNotNull().toMutableList()
        if (questions.isEmpty()) throw GameException("这些歌曲暂时没有可用音源，稍后再试")
        return Run(
            id = UUID.randomUUID().toString(),
            label = mode.label,
            categoryKey = mode.key,
            difficulty = Difficulty.EASY,
            mode = gameMode,
            questions = questions,
            review = true,
            reviewMode = mode,
        )
    }

    // ---------- 计分 ----------

    fun submitAnswer(
        run: Run,
        optionIndex: Int,
        remainingMs: Long,
        replays: Int,
        items: List<Item> = emptyList(),
    ): AnswerOutcome {
        val question = run.questions.getOrNull(run.index) ?: throw GameException("题目不存在")
        if (question.answered) throw GameException("这题已经答过了")
        val timedOut = optionIndex < 0
        val correct = !timedOut && optionIndex == question.correctIndex
        val itemPenalty = items.sumOf { it.cost }
        val streakAfter = if (correct) run.streak + 1 else 0
        val rawBd = Scoring.breakdown(correct, run.difficulty, remainingMs, streakAfter, replays, itemPenalty)
        val bd = if (correct && question.mode == GameMode.INTRO) rawBd.copy(total = rawBd.total * 3 / 2) else rawBd
        var movedOut = 0
        var movedOutTitle: String? = null
        val key = question.song.songKey

        val delta: Int
        if (run.review) {
            delta = 0
            if (correct) {
                if (store.removeWrong(key)) {
                    movedOut = 1
                    movedOutTitle = question.song.title
                    store.recordMovedOut()
                }
            } else {
                store.addWrong(question.song)
            }
        } else if (correct) {
            delta = bd.total
        } else {
            delta = 0
            // 答错 / 超时自动入错题本
            store.addWrong(question.song)
        }

        val updatedQuestion = question.copy(chosenIndex = if (timedOut) -1 else optionIndex, scoreDelta = delta)
        val score = if (run.review) run.score else run.score + delta
        val correctCount = run.correct + if (correct) 1 else 0
        val movedOutTotal = run.movedOut + movedOut
        val movedOutTitles = if (movedOutTitle != null) run.movedOutTitles + movedOutTitle else run.movedOutTitles
        val updatedRun = run.copy(
            questions = run.questions.toMutableList().also { it[run.index] = updatedQuestion },
            score = score,
            streak = streakAfter,
            correct = correctCount,
            movedOut = movedOutTotal,
            movedOutTitles = movedOutTitles,
        )
        // 普通局：到最后一题才结算；无尽局：答错 / 超时才结算，答对则继续（下一题由 ViewModel 按需追加）
        val ended = if (run.endless) !correct else run.isLast
        if (!ended) {
            return AnswerOutcome(updatedQuestion, updatedRun, correct, timedOut, delta, bd, movedOut, run.review, null)
        }

        val finished = updatedRun.copy(finished = true)
        // 无尽局的题是按需追加的，结算只算「已经答过的」那些（未答的题不算进 total）
        val attempted = if (run.endless) run.index + 1 else finished.questions.size
        val songs = finished.questions.take(attempted).map { q ->
            SummarySong(song = q.song, correct = q.chosenIndex == q.correctIndex, chosenIndex = q.chosenIndex)
        }
        val summary: RunSummary
        if (run.review) {
            summary = RunSummary(
                runId = run.id,
                label = run.label,
                difficulty = run.difficulty,
                score = 0,
                correct = correctCount,
                total = attempted,
                songs = songs,
                review = true,
                movedOut = movedOutTotal,
                movedOutSongs = movedOutTitles,
            )
        } else {
            val isNewBest = score > store.state.value.stats.bestRun
            store.recordRun(
                run.label, run.difficulty.label, score, correctCount, attempted,
                streak = streakAfter, daily = run.daily, endless = run.endless,
            )
            summary = RunSummary(
                runId = run.id,
                label = run.label,
                difficulty = run.difficulty,
                score = score,
                correct = correctCount,
                total = attempted,
                songs = songs,
                isNewBest = isNewBest,
            )
        }
        return AnswerOutcome(updatedQuestion, finished, correct, timedOut, delta, bd, movedOut, run.review, summary)
    }

    fun advance(run: Run): Run = if (run.isLast) run else run.copy(index = run.index + 1)

    /**
     * 无尽模式：给当前局追加题目（沿用当前分类与玩法），避免与局内已有题目重复。
     * 由 ViewModel 在剩余题数不足时调用；够不够撑下去由调用方判断（返回同一对象表示没追加到）。
     */
    suspend fun extendRun(run: Run, count: Int = 3, status: ((String) -> Unit)? = null): Run {
        if (!run.endless) return run
        val mode = run.mode
        val seen = store.state.value.seen.toSet()
        val picked = run.questions.map { it.song.songKey }.toMutableSet()

        val poolList: List<Song> = if (run.categoryKey == Categories.MIX) {
            val keys = categories().map { it.key }.ifEmpty { Categories.FALLBACK.map { it.key } }
            loadPools(keys, status).values.flatten().distinctBy { it.songKey }
        } else {
            pool(run.categoryKey, status = status)
        }
        if (poolList.isEmpty()) return run

        val picks = pickUnseen(poolList, count, seen, picked, mode)
        if (picks.isEmpty()) return run

        // 无尽模式追加题也并发核音源
        val baseIndex = run.questions.size
        val gate = Semaphore(8)
        val newQuestions = coroutineScope {
            picks.mapIndexed { idx, song ->
                async {
                    gate.withPermit {
                        prepareQuestion(song, poolList, run.difficulty, baseIndex + idx, mode)
                    }
                }
            }.awaitAll().filterNotNull().toMutableList()
        }
        if (newQuestions.isEmpty()) return run
        store.markSeen(newQuestions.map { it.song.songKey })
        return run.copy(questions = run.questions + newQuestions)
    }

    companion object {
        const val QUESTIONS_PER_RUN = 20

        /** 一局最少出几题：曲池不够 20 首时的兜底下限 */
        const val MIN_QUESTIONS = 8
        const val POOL_PAGE_SIZE = 200
        /** 网关单页上限 200：10 页 = 2000 首，够吃下后端清洗后的最大分类（约 1500） */
        const val POOL_PAGES_PER_CATEGORY = 10
        /** 并发翻页路数：太快会把网关的上游网易云接口打出限流 */
        const val POOL_FETCH_CONCURRENCY = 4

        /** 一局里同一位歌手最多出几首；曲池太小时会自动放宽，不会因此报错 */
        const val MAX_PER_ARTIST = 2

        /**
         * 需要翻多少页：优先按网关给的池子规模算，池子规模未知时按上限拉。
         * 纯粹的计算，便于单测覆盖边界（0 首 / 刚好整除 / 超过上限 / 负数）。
         */
        fun pagesNeeded(poolTotal: Int, pageSize: Int, maxPages: Int): Int {
            if (pageSize <= 0 || maxPages <= 0) return 0
            if (poolTotal <= 0) return maxPages
            val pages = (poolTotal + pageSize - 1) / pageSize
            return pages.coerceIn(1, maxPages)
        }
    }
}
