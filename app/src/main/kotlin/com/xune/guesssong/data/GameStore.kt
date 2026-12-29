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

@Serializable
data class PersistedGame(
    /** 已出过的歌（title|artist 归一化 key），直到重置不再重复 */
    val seen: List<String> = emptyList(),
    val stats: GameStats = GameStats(),
    val history: List<HistoryEntry> = emptyList(),
    val combos: List<Combo> = emptyList(),
)

@Serializable
data class CachedPool(
    val builtAt: Long,
    val songs: List<Song>,
)

/** 本地战绩 / 出歌记录 / 组合 / 曲库缓存 */
class GameStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("game_state", Context.MODE_PRIVATE)
    private val json = Http.json

    private val _state = MutableStateFlow(load())
    val state: StateFlow<PersistedGame> = _state

    @Synchronized
    private fun load(): PersistedGame {
        val raw = prefs.getString(KEY_STATE, null) ?: return PersistedGame()
        return runCatching { json.decodeFromString<PersistedGame>(raw) }.getOrElse { PersistedGame() }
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

    fun resetSeen() = update { it.copy(seen = emptyList()) }

    fun recordRun(label: String, difficulty: String, score: Int, correct: Int, total: Int): PersistedGame = update { current ->
        val stats = current.stats
        val entry = HistoryEntry(System.currentTimeMillis(), label, difficulty, score, correct, total)
        current.copy(
            stats = stats.copy(
                totalScore = stats.totalScore + score,
                runs = stats.runs + 1,
                correct = stats.correct + correct,
                answered = stats.answered + total,
                bestRun = maxOf(stats.bestRun, score),
            ),
            history = (listOf(entry) + current.history).take(HISTORY_MAX),
        )
    }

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
        const val POOL_TTL_MS = 7L * 24 * 3600 * 1000

        fun comboKey(artists: Collection<String>): String = artists.map { SongText.normalize(it) }.sorted().joinToString("|")
    }
}
