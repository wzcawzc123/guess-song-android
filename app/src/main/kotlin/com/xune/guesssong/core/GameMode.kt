package com.xune.guesssong.core

import com.xune.guesssong.data.Song
import kotlin.random.Random

/**
 * 玩法类型：决定「这道题问什么」。
 *
 * - TITLE  猜歌名：听片段，从 4 个歌名里选（原有玩法）
 * - ARTIST 猜歌手：听片段，从 4 位歌手里选（歌名直接亮出来，难度重心从「记旋律」移到「认声音」）
 * - ERA    猜年代：听片段，从 4 个年代区间里选（考时代感，适合怀旧局）
 *
 * 三种题型共用同一套计分与道具：50:50 排除两个错误选项对三者都成立。
 */
enum class GameMode(val key: String, val label: String, val hint: String, val optionNoun: String) {
    TITLE("title", "猜歌名", "听片段，从四个歌名里选", "歌名"),
    ARTIST("artist", "猜歌手", "听片段，从四位歌手里选", "歌手"),
    ERA("era", "猜年代", "听片段，猜这首歌的出年代", "年代"),
    INTRO("intro", "前奏极速", "只听 2 秒前奏，从四个歌名里选", "歌名"),
    LYRIC("lyric", "看词猜歌", "读歌词，从四个歌名里选", "歌名");

    /** 题面提示：待播放 / 播放中 / 播完 / 选项揭示，四句都按玩法拼 */
    fun playHint(): String = when (this) {
        LYRIC -> "读上方歌词选出歌名，也可点播放听歌辅助"
        INTRO -> "点击播放 2 秒前奏，拼手速猜歌名"
        else -> "点播放听片段，猜${optionNoun}"
    }
    fun playingHint(): String = when (this) {
        INTRO -> "前奏极速，2 秒听音猜${optionNoun}！"
        LYRIC -> "对照歌词猜${optionNoun}，也可听片段辅助"
        else -> "听片段猜${optionNoun}，选项稍后自动显示"
    }
    fun endedHint(): String = "片段播完了，可以重听，或直接选${optionNoun}"
    fun revealedHint(): String = "选项已揭示，选一个${optionNoun}吧"

    companion object {
        fun from(key: String?): GameMode = entries.firstOrNull { it.key == key } ?: TITLE
    }
}

/** 年代桶（用于「猜年代」的出题与判定） */
data class EraBucket(val label: String, val from: Int, val to: Int) {
    /** `1990s` 风格短标签，给选项用 */
    val short: String get() = label
}

object EraPlanner {
    /** 年代桶：从 60 年代到 2020s；跨度过大会让「猜年代」变成瞎猜，所以按十年一档 */
    val BUCKETS: List<EraBucket> = listOf(
        EraBucket("70 年代及以前", 1900, 1979),
        EraBucket("80 年代", 1980, 1989),
        EraBucket("90 年代", 1990, 1999),
        EraBucket("00 年代", 2000, 2009),
        EraBucket("10 年代", 2010, 2019),
        EraBucket("2020 年代", 2020, 2029),
    )

    fun bucketOf(year: Int?): EraBucket? = year?.let { y -> BUCKETS.firstOrNull { y in it.from..it.to } }

    /**
     * 生成年代题的选项：正确桶 + 3 个干扰桶。
     *
     * 干扰桶优先取「相邻年代」——70 与 00 差太远，一眼就能靠听感排除，题目就没意思了；
     * 相邻年代（90 vs 00）才是真正需要分辨的。
     *
     * 取法：相邻两个（±1）默认全取，第三个名额给更远一档（±2）；
     * 曲库边界处相邻项不够时再用远端/任意桶补齐。
     *
     * 为什么不「随机取 1~2 个相邻」：那样相邻项平均只占干扰项的 44%，比固定全取还低。
     * 想让题目有区分度，相邻年代就该占满 2/3 的干扰位。
     */
    fun makeOptions(correct: EraBucket, random: Random = Random.Default): Pair<List<String>, Int> {
        val idx = BUCKETS.indexOf(correct)
        val near = listOfNotNull(BUCKETS.getOrNull(idx - 1), BUCKETS.getOrNull(idx + 1))
        val far = listOfNotNull(BUCKETS.getOrNull(idx - 2), BUCKETS.getOrNull(idx + 2))

        val picked = mutableListOf<EraBucket>()
        picked += near                    // 相邻年代全取（通常 2 个）
        picked += far.shuffled(random).take((3 - picked.size).coerceAtLeast(0))
        if (picked.size < 3) {
            val rest = BUCKETS.filter { it != correct && it !in picked }.shuffled(random)
            picked += rest.take(3 - picked.size)
        }

        val options = (picked + correct).shuffled(random).map { it.short }
        return options to options.indexOf(correct.short)
    }

    /** 这首歌能不能出年代题：没有发行年份就出不了 */
    fun canQuiz(song: Song): Boolean = bucketOf(song.releaseYear) != null
}

object ArtistPlanner {
    /**
     * 生成歌手题的选项：正确歌手 + 3 位干扰歌手。
     *
     * 干扰歌手优先从同曲池里取（风格接近，难度合适），并且要避开：
     *   - 与正确答案同名或互为别名的（否则两个选项都是对的）
     *   - 合作曲里的合作者（「周杰伦 / 费玉清」答案里已经出现了费玉清）
     */
    fun makeOptions(
        correct: Song,
        distractPool: List<Song>,
        random: Random = Random.Default,
    ): Pair<List<String>, Int> {
        val correctArtists = splitArtists(correct.artist)
        val correctName = displayArtist(correct.artist)
        if (correctName.isEmpty()) return (emptyList<String>() to -1)

        val banned = correctArtists.map { SongText.normalize(it) }.toSet()
        val picked = mutableListOf<String>()
        val seen = mutableSetOf(SongText.normalize(correctName))

        for (song in distractPool.shuffled(random)) {
            if (picked.size >= 3) break
            val name = displayArtist(song.artist)
            if (name.isEmpty()) continue
            val key = SongText.normalize(name)
            if (key in seen || key in banned) continue
            // 干扰项的任意一位合作者与正确答案撞车也跳过
            val parts = splitArtists(song.artist).map { SongText.normalize(it) }
            if (parts.any { it in banned }) continue
            seen += key
            picked += name
        }
        if (picked.size < 3) return emptyList<String>() to -1
        val options = (picked + correctName).shuffled(random)
        return options to options.indexOf(correctName)
    }

    fun canQuiz(song: Song): Boolean = displayArtist(song.artist).isNotEmpty()

    /** 「周杰伦 / 费玉清」→ ["周杰伦", "费玉清"] */
    fun splitArtists(artist: String?): List<String> =
        (artist ?: "").split('/', '&', '、', ',', '，')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    /** 选项里展示的歌手名：多歌手合作取第一人，避免选项过长把卡片撑破 */
    fun displayArtist(artist: String?): String = splitArtists(artist).firstOrNull() ?: ""
}
