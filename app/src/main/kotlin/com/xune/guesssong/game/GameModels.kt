package com.xune.guesssong.game

import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.core.ScoreBreakdown
import com.xune.guesssong.data.AudioSource
import com.xune.guesssong.data.Song

/** 道具：每局各限 1 次，费用从本题得分扣除（最低保底 10 分，不出现负分） */
enum class Item(val key: String, val label: String, val cost: Int, val desc: String) {
    FIFTY("fifty", "50:50", 30, "排除两个错误选项"),
    HINT("hint", "歌手年份", 20, "显示歌手与发行年份"),
    EXTEND("extend", "延长 4 秒", 40, "当前片段多听 4 秒");

    companion object {
        fun from(key: String?): Item? = entries.firstOrNull { it.key == key }
    }
}

/** 复习局来源：错题本 / 收藏 / 混合 */
enum class ReviewMode(val key: String, val label: String) {
    WRONG("wrong", "错题复习"),
    FAVORITES("favorites", "收藏复习"),
    MIX("mix", "混合复习");

    companion object {
        fun from(key: String?): ReviewMode? = entries.firstOrNull { it.key == key }
    }
}

data class Question(
    val song: Song,
    val sources: List<AudioSource>,
    /** 全曲歌词行（卡拉OK滚动用；试听源无歌词时为空） */
    val lyrics: List<com.xune.guesssong.data.LyricLine> = emptyList(),
    /** 选项文案：猜歌名时是歌名，猜歌手时是歌手，猜年代时是年代区间 */
    val options: List<String>,
    val correctIndex: Int,
    /** 本题问什么（猜歌名 / 猜歌手 / 猜年代） */
    val mode: GameMode = GameMode.TITLE,
    val guessStartSec: Double,
    val clipSeconds: Int,
    val chorusStartSec: Double,
    val chorusSeconds: Double,
    val fullLength: Boolean,
    /** null=未作答；-1=超时 */
    val chosenIndex: Int? = null,
    val scoreDelta: Int = 0,
) {
    val answered: Boolean get() = chosenIndex != null
    val correct: Boolean get() = chosenIndex == correctIndex
    val timedOut: Boolean get() = chosenIndex == -1

    /** 正确答案的文案（答错时揭晓用；猜歌手/猜年代时它不是 song.title） */
    val correctAnswer: String get() = options.getOrElse(correctIndex) { song.title }
}

data class Run(
    val id: String,
    val label: String,
    val categoryKey: String,
    val difficulty: Difficulty,
    val questions: List<Question>,
    /** 本局玩法（猜歌名 / 猜歌手 / 猜年代） */
    val mode: GameMode = GameMode.TITLE,
    val score: Int = 0,
    val streak: Int = 0,
    val correct: Int = 0,
    val index: Int = 0,
    val finished: Boolean = false,
    /** 复习局：不计分、不写战绩、不标记已出 */
    val review: Boolean = false,
    val reviewMode: ReviewMode? = null,
    val movedOut: Int = 0,
    val movedOutTitles: List<String> = emptyList(),
    /** 无尽模式：没有「最后一题」，答错 / 超时才结束，题目在快用尽时按需追加 */
    val endless: Boolean = false,
    /** 每日挑战局（按日期固定种子出的题） */
    val daily: Boolean = false,
) {
    val current: Question get() = questions[index]
    val total: Int get() = questions.size

    /** 普通局看是不是最后一题；无尽局永远没有最后一题（靠答错收尾） */
    val isLast: Boolean get() = !endless && index == questions.size - 1

    /** 无尽局：剩余题目不足这个数就该追加一题了 */
    val needsExtend: Boolean get() = endless && questions.size - index <= 2
}

data class SummarySong(
    val song: Song,
    val correct: Boolean,
    val chosenIndex: Int?,
)

data class RunSummary(
    val runId: String,
    val label: String,
    val difficulty: Difficulty,
    val score: Int,
    val correct: Int,
    val total: Int,
    val songs: List<SummarySong>,
    val isNewBest: Boolean = false,
    val review: Boolean = false,
    val movedOut: Int = 0,
    val movedOutSongs: List<String> = emptyList(),
)

data class AnswerOutcome(
    val question: Question,
    val run: Run,
    val correct: Boolean,
    val timedOut: Boolean,
    val scoreDelta: Int,
    val breakdown: ScoreBreakdown,
    val movedOut: Int = 0,
    val review: Boolean = false,
    val summary: RunSummary? = null,
)

data class RunRequest(
    val categoryKey: String,
    val difficulty: Difficulty,
    val artists: List<String> = emptyList(),
    val comboName: String? = null,
    /** 本局玩法：猜歌名 / 猜歌手 / 猜年代 */
    val mode: GameMode = GameMode.TITLE,
    /** 无尽模式：答错才结束，题目按需追加 */
    val endless: Boolean = false,
    /** 每日挑战：传当天日期换算出固定种子，同一天所有人出同一套题 */
    val dailySeed: Long? = null,
    /** 对战隔离出歌：指定替代「已出记录」集合；不指定则用单机 seen */
    val seenOverride: Set<String>? = null,
    /** 不足题量时允许从曲池放宽补满，绝不因出过的歌多而开不了局 */
    val relaxShortage: Boolean = false,
    /** 已出记录的时间顺序（最旧在前）：题量不足必须重出时，优先回补最久没打过的歌 */
    val seenOrder: List<String> = emptyList(),
    /** 是否写入单机 seen（对战传 false） */
    val recordSeen: Boolean = true,
)

class GameException(message: String) : Exception(message)

object Categories {
    const val MIX = "mix"
    const val CUSTOM = "custom"

    /** 网关不可达时的兜底分类展示（与 guess-song-gateway 内置分类一致） */
    val FALLBACK: List<CategoryInfo> = listOf(
        CategoryInfo("huayu-classic", "华语经典", listOf("周杰伦", "林俊杰", "孙燕姿", "五月天")),
        CategoryInfo("yueyu-classic", "粤语金曲", listOf("Beyond", "张国荣", "李克勤", "陈奕迅")),
        CategoryInfo("huayu-90s", "90 年代金曲", emptyList()),
        CategoryInfo("huayu-00s", "00 年代金曲", emptyList()),
        CategoryInfo("huayu-80s", "怀旧老歌", emptyList()),
        CategoryInfo("westpop-classic", "欧美经典", listOf("Taylor Swift", "Coldplay", "Adele")),
        CategoryInfo("jpop-classic", "日语经典", listOf("米津玄師", "宇多田ヒカル")),
        CategoryInfo("kpop-classic", "韩语经典", listOf("IU", "BIGBANG")),
        CategoryInfo("rock-classic", "摇滚经典", emptyList()),
        CategoryInfo("folk-classic", "民谣精选", emptyList()),
        CategoryInfo("ost-classic", "影视金曲", emptyList()),
        CategoryInfo("huayu-hot", "华语热歌", emptyList()),
    )

    /** 首页曲库卡片的展示描述（与 Web 版视觉一致） */
    fun descOf(key: String): String = when (key) {
        MIX -> "12 个分类轮转出题"
        "huayu-classic" -> "华语老歌金曲"
        "yueyu-classic" -> "港乐经典"
        "huayu-90s" -> "90 年代回忆杀"
        "huayu-00s" -> "千禧年华语"
        "huayu-80s" -> "邓丽君/罗大佑年代"
        "westpop-classic" -> "英文流行金曲"
        "jpop-classic" -> "日系流行金曲"
        "kpop-classic" -> "韩系流行热单"
        "rock-classic" -> "摇滚不死"
        "folk-classic" -> "民谣里的故事"
        "ost-classic" -> "武侠影视金曲"
        "huayu-hot" -> "近十年热歌"
        CUSTOM -> "多名歌手任意混搭"
        else -> ""
    }
}

data class CategoryInfo(
    val key: String,
    val label: String,
    val artists: List<String>,
)
