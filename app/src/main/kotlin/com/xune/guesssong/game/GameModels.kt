package com.xune.guesssong.game

import com.xune.guesssong.core.Difficulty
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
    val options: List<String>,
    val correctIndex: Int,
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
}

data class Run(
    val id: String,
    val label: String,
    val categoryKey: String,
    val difficulty: Difficulty,
    val questions: List<Question>,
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
) {
    val current: Question get() = questions[index]
    val total: Int get() = questions.size
    val isLast: Boolean get() = index == questions.size - 1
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
)

class GameException(message: String) : Exception(message)

object Categories {
    const val MIX = "mix"
    const val CUSTOM = "custom"

    /** 网关不可达时的兜底分类展示（与 guess-song-gateway 内置分类一致） */
    val FALLBACK: List<CategoryInfo> = listOf(
        CategoryInfo("cantonese", "粤语金曲", listOf("陈奕迅", "Beyond", "杨千嬅", "容祖儿", "李克勤", "张国荣", "郑秀文", "古巨基", "邓紫棋")),
        CategoryInfo("mandopop", "华语流行", listOf("周杰伦", "林俊杰", "王力宏", "陶喆", "孙燕姿", "薛之谦", "五月天", "邓紫棋")),
        CategoryInfo("westpop", "欧美流行", listOf("Taylor Swift", "Ed Sheeran", "Bruno Mars", "Coldplay", "Adele")),
        CategoryInfo("jpop", "日语流行", listOf("米津玄師", "YOASOBI", "RADWIMPS", "Aimer", "宇多田ヒカル", "King Gnu", "Ado")),
        CategoryInfo("kpop", "韩语流行", listOf("IU", "NewJeans", "BLACKPINK", "BIGBANG")),
    )

    /** 首页曲库卡片的展示描述（与 Web 版视觉一致） */
    fun descOf(key: String): String = when (key) {
        MIX -> "粤语4+华语5+欧美1"
        "cantonese" -> "港乐经典"
        "mandopop" -> "华语老歌金曲"
        "westpop" -> "英文流行金曲"
        "jpop" -> "日系流行金曲"
        "kpop" -> "韩系流行热单"
        CUSTOM -> "多名歌手任意混搭"
        else -> ""
    }
}

data class CategoryInfo(
    val key: String,
    val label: String,
    val artists: List<String>,
)
