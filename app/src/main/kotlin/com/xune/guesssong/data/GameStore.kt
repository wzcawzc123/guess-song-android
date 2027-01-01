package com.xune.guesssong.data

import android.content.Context
import com.xune.guesssong.core.SongText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import java.io.File
import java.util.UUID

@Serializable
data class GameStats(
    val totalScore: Int = 0,
    val runs: Int = 0,
    val correct: Int = 0,
    val answered: Int = 0,
    val bestRun: Int = 0,
    /** 单局最高连对数（成就用） */
    val bestStreak: Int = 0,
    /** 完成过的「每日挑战」次数 */
    val dailyRuns: Int = 0,
    /** 无尽模式单局答对最多题数 */
    val endlessBest: Int = 0,
    /** 复习局累计移出错题本的题数 */
    val movedOut: Int = 0,
)

@Serializable
data class HistoryEntry(
    val at: Long,
    val label: String,
    val difficulty: String,
    val score: Int,
    val correct: Int,
    val total: Int,
)

@Serializable
data class Combo(
    val id: String,
    val name: String,
    val artists: List<String>,
    val createdAt: Long,
    val lastUsedAt: Long,
)

/** 错题本 / 收藏里的歌曲快照（含有完整播放所需的全部字段，可独立重建题目） */
@Serializable
data class SavedSong(
    val key: String,
    val song: Song,
    val missCount: Int = 1,
    val addedAt: Long = 0L,
)

@Serializable
data class PersistedGame(
    /** 已出过的歌（title|artist 归一化 key），直到重置不再重复 */
    val seen: List<String> = emptyList(),
    /** 双机对战独立已出记录：与单机 seen 完全隔离，互不影响 */
    val battleSeen: List<String> = emptyList(),
    val stats: GameStats = GameStats(),
    val history: List<HistoryEntry> = emptyList(),
    val combos: List<Combo> = emptyList(),
    /** 错题本：答错 / 超时自动入本 */
    val wrongBook: List<SavedSong> = emptyList(),
    /** 收藏 */
    val favorites: List<SavedSong> = emptyList(),
)

@Serializable
data class CachedPool(
    /** 副歌定位算法版本：网关 chorus 算法升级后递增，让旧缓存自动失效 */
    val chorusVersion: Int = 0,
    val builtAt: Long,
    val songs: List<Song>,
)

/** 本地战绩 / 出歌记录 / 组合 / 错题本 / 收藏 / 曲库缓存 */
class GameStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("game_state", Context.MODE_PRIVATE)
    private val json = Http.json

    private val _state = MutableStateFlow(load())
    val state: StateFlow<PersistedGame> = _state

    @Synchronized
    private fun load(): PersistedGame {
        val raw = prefs.getString(KEY_STATE, null) ?: return PersistedGame()
        val loaded = runCatching { json.decodeFromString<PersistedGame>(raw) }.getOrElse { PersistedGame() }
        return migrateSongKeys(loaded)
    }

    /**
     * 旧版本的曲目 key 形如「歌名|歌手A/歌手B」，歌手未排序；
     * 现在 canonicalKey 会把歌手集合排序，因此旧 key 认不出来会导致「刚打过的歌又出现」。
     * 这里把历史记录里的 key 重新按新规则归一（去重并保序）。
     */
    private fun migrateSongKeys(state: PersistedGame): PersistedGame {
        fun fix(keys: List<String>): List<String> {
            if (keys.isEmpty()) return keys
            val out = LinkedHashSet<String>(keys.size)
            var changed = false
            for (k in keys) {
                val parts = k.split('|')
                if (parts.size != 2) { out += k; continue }
                val title = parts[0]
                val artistKey = parts[1]
                    .split('/', '&', '、', ',', '，', '·', '+', ';', '；')
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()
                    .joinToString("/")
                val fixed = "$title|$artistKey"
                if (fixed != k) changed = true
                out += fixed
            }
            if (!changed && out.size == keys.size) return keys
            return out.toList()
        }
        val seen = fix(state.seen)
        val battleSeen = fix(state.battleSeen)
        if (seen === state.seen && battleSeen === state.battleSeen) return state
        val migrated = state.copy(seen = seen, battleSeen = battleSeen)
        runCatching { prefs.edit().putString(KEY_STATE, json.encodeToString(migrated)).apply() }
        return migrated
    }

    @Synchronized
    private fun update(transform: (PersistedGame) -> PersistedGame): PersistedGame {
        val next = transform(_state.value)
        _state.value = next
        prefs.edit().putString(KEY_STATE, json.encodeToString(next)).apply()
        return next
    }

    fun markSeen(keys: Collection<String>) = update { current ->
        val merged = LinkedHashSet(current.seen)
        merged += keys
        current.copy(seen = merged.toList())
    }

    fun resetSeen() = update { it.copy(seen = emptyList(), battleSeen = emptyList()) }

    fun markBattleSeen(keys: Collection<String>) = update { current ->
        val merged = LinkedHashSet(current.battleSeen)
        merged += keys
        current.copy(battleSeen = merged.toList())
    }

    fun recordRun(
        label: String,
        difficulty: String,
        score: Int,
        correct: Int,
        total: Int,
        streak: Int = 0,
        daily: Boolean = false,
        endless: Boolean = false,
    ): PersistedGame = update { current ->
        val stats = current.stats
        val entry = HistoryEntry(System.currentTimeMillis(), label, difficulty, score, correct, total)
        current.copy(
            stats = stats.copy(
                totalScore = stats.totalScore + score,
                runs = stats.runs + 1,
                correct = stats.correct + correct,
                answered = stats.answered + total,
                bestRun = maxOf(stats.bestRun, score),
                bestStreak = maxOf(stats.bestStreak, streak),
                dailyRuns = stats.dailyRuns + if (daily) 1 else 0,
                endlessBest = if (endless) maxOf(stats.endlessBest, correct) else stats.endlessBest,
            ),
            history = (listOf(entry) + current.history).take(HISTORY_MAX),
        )
    }

    /** 复习局把错题从错题本移出时累计一次（成就用） */
    fun recordMovedOut() = update { current ->
        current.copy(stats = current.stats.copy(movedOut = current.stats.movedOut + 1))
    }

    // ---------- 错题本 / 收藏 ----------

    private fun snapshot(song: Song): SavedSong = SavedSong(
        key = SongText.songKey(song.title, song.artist),
        song = song,
        addedAt = System.currentTimeMillis(),
    )

    /** 答错或超时自动入错题本；已在错题本则累计错误次数 */
    fun addWrong(song: Song) = update { current ->
        val key = SongText.songKey(song.title, song.artist)
        val existing = current.wrongBook.firstOrNull { it.key == key }
        if (existing != null) {
            current.copy(wrongBook = current.wrongBook.map {
                if (it.key == key) it.copy(missCount = it.missCount + 1, song = song) else it
            })
        } else {
            current.copy(wrongBook = (listOf(snapshot(song)) + current.wrongBook).take(MAX_LIST))
        }
    }

    fun removeWrong(key: String): Boolean {
        var removed = false
        update { current ->
            removed = current.wrongBook.any { it.key == key }
            if (!removed) current else current.copy(wrongBook = current.wrongBook.filterNot { it.key == key })
        }
        return removed
    }

    /** 收藏 / 取消收藏；返回 true 表示已收藏 */
    fun toggleFavorite(song: Song): Boolean {
        val key = SongText.songKey(song.title, song.artist)
        var on = false
        update { current ->
            val exists = current.favorites.any { it.key == key }
            on = !exists
            if (existing(current, key) && !exists) current
            else if (exists) current.copy(favorites = current.favorites.filterNot { it.key == key })
            else current.copy(favorites = (listOf(snapshot(song)) + current.favorites).take(MAX_LIST))
        }
        return on
    }

    private fun existing(current: PersistedGame, key: String): Boolean = current.favorites.any { it.key == key }

    fun setFavorite(song: Song, on: Boolean) = update { current ->
        val key = SongText.songKey(song.title, song.artist)
        val exists = current.favorites.any { it.key == key }
        when {
            on && !exists -> current.copy(favorites = (listOf(snapshot(song)) + current.favorites).take(MAX_LIST))
            !on && exists -> current.copy(favorites = current.favorites.filterNot { it.key == key })
            else -> current
        }
    }

    fun removeFavorite(key: String): Boolean {
        var removed = false
        update { current ->
            removed = current.favorites.any { it.key == key }
            if (!removed) current else current.copy(favorites = current.favorites.filterNot { it.key == key })
        }
        return removed
    }

    // ---------- 自选歌手组合 ----------

    /** 自选歌手组合自动存档：同歌手集合更新名字与最近使用时间，最多保留 10 个 */
    fun saveCombo(artists: List<String>, name: String?, defaultName: String): PersistedGame = update { current ->
        val key = comboKey(artists)
        val now = System.currentTimeMillis()
        val existing = current.combos.firstOrNull { comboKey(it.artists) == key }
        val updated = if (existing != null) {
            current.combos.map {
                if (it.id == existing.id) {
                    it.copy(name = name?.trim()?.takeIf { n -> n.isNotEmpty() } ?: it.name, lastUsedAt = now)
                } else {
                    it
                }
            }
        } else {
            val newCombo = Combo(
                id = UUID.randomUUID().toString(),
                name = name?.trim()?.takeIf { n -> n.isNotEmpty() } ?: defaultName,
                artists = artists,
                createdAt = now,
                lastUsedAt = now,
            )
            current.combos + newCombo
        }
        val trimmed = if (updated.size > MAX_COMBOS) {
            updated.sortedBy { it.lastUsedAt }.drop(updated.size - MAX_COMBOS)
        } else {
            updated
        }
        current.copy(combos = trimmed.sortedByDescending { it.lastUsedAt })
    }

    fun renameCombo(id: String, name: String) = update { current ->
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@update current
        current.copy(combos = current.combos.map { if (it.id == id) it.copy(name = trimmed, lastUsedAt = System.currentTimeMillis()) else it })
    }

    fun deleteCombo(id: String) = update { current ->
        current.copy(combos = current.combos.filterNot { it.id == id })
    }

    // ---------- 曲库缓存（文件，7 天有效） ----------

    private val poolFile: File get() = File(appContext.filesDir, "pool_cache.json")

    fun readPoolCache(): Map<String, CachedPool> {
        val file = poolFile
        if (!file.exists()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, CachedPool>>(file.readText())
        }.getOrElse { emptyMap() }
    }

    fun writePoolCache(cache: Map<String, CachedPool>) {
        runCatching {
            val tmp = File(appContext.filesDir, "pool_cache.json.tmp")
            tmp.writeText(json.encodeToString(cache))
            if (!tmp.renameTo(poolFile)) {
                poolFile.writeText(tmp.readText())
                tmp.delete()
            }
        }
    }

    companion object {
        private const val KEY_STATE = "state_json"
        const val HISTORY_MAX = 50
        const val MAX_COMBOS = 10
        const val MAX_LIST = 200
        const val POOL_TTL_MS = 7L * 24 * 3600 * 1000
        /**
         * 与网关 chorus.js 的算法版本对齐；不一致的缓存直接作废重建。
         * v6：曲池元数据新增 release_year（猜年代玩法必需），
         *     v5 及更早的缓存里没有这个字段，会被误判成「无年份」而开不了局。
         */
        // 7：旧缓存的曲池每分类只拉了 1 页（100 首），升级后强制重拉；
    // 8：网关曲池已扩量（单分类可达上千首），客户端改为最多拉 8 页 ≈800 首，旧缓存作废。
    // 9：网关加入纯度清洗 + 客户端改为按 pool_total 翻页（每页 200，最多 2000），旧缓存（含跑题歌）作废。
    const val CHORUS_VERSION = 9

        fun comboKey(artists: Collection<String>): String = artists.map { SongText.normalize(it) }.sorted().joinToString("|")
    }
}
