package com.xune.guesssong.game

import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.data.AudioSource
import com.xune.guesssong.data.Song

data class Question(
    val song: Song,
    val sources: List<AudioSource>,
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
) {
    val current: Question get() = questions[index]
    val total: Int get() = questions.size
    val isLast: Boolean get() = index == questions.size - 1
}

data class RunSummary(
    val runId: String,
    val label: String,
    val difficulty: Difficulty,
    val score: Int,
    val correct: Int,
    val total: Int,
    val songs: List<Song>,
)

data class AnswerOutcome(
    val question: Question,
    val run: Run,
    val correct: Boolean,
    val timedOut: Boolean,
    val scoreDelta: Int,
    val summary: RunSummary?,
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
}

data class CategoryInfo(
    val key: String,
    val label: String,
    val artists: List<String>,
)
