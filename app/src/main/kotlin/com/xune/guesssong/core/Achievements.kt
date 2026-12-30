package com.xune.guesssong.core

import com.xune.guesssong.data.PersistedGame

/**
 * 成就：全部由存档里的统计推导，不需要额外存储「解锁时间」。
 *
 * 为什么这么设计：解锁状态是从 stats 现算出来的，不落库，
 * 因此不会出现「数据被重置但成就还在」或「解锁了却没记录」这类不一致。
 * 代价是没法记录「什么时候解锁的」——如果你以后要展示解锁时间，再加一个字段。
 */
data class Achievement(
    val id: String,
    val title: String,
    val desc: String,
    val goal: Int,
    /** 徽章素材名（对应 res/drawable-xxxhdpi/badge_*.png，由 UI 层做 name→resId 映射） */
    val badge: String,
    /** 当前进度（未截断） */
    val progressOf: (PersistedGame) -> Int,
) {
    fun progress(state: PersistedGame): Int = progressOf(state).coerceIn(0, goal)
    fun unlocked(state: PersistedGame): Boolean = progressOf(state) >= goal
}

object Achievements {

    val ALL: List<Achievement> = listOf(
        Achievement(
            id = "first_run", title = "初试啼声", desc = "完成第一局挑战",
            goal = 1, badge = "badge_05_star_gold",
        ) { it.stats.runs },

        Achievement(
            id = "runs_10", title = "常客", desc = "累计完成 10 局挑战",
            goal = 10, badge = "badge_13_treasure_chest",
        ) { it.stats.runs },

        Achievement(
            id = "score_1000", title = "小有名气", desc = "累计获得 1000 分",
            goal = 1000, badge = "badge_03_medal_gold",
        ) { it.stats.totalScore },

        Achievement(
            id = "score_5000", title = "金曲达人", desc = "累计获得 5000 分",
            goal = 5000, badge = "badge_15_crown_gold_big",
        ) { it.stats.totalScore },

        Achievement(
            id = "streak_5", title = "连击大师", desc = "单局最多连对 5 题",
            goal = 5, badge = "badge_21_trophy_gold",
        ) { it.stats.bestStreak },

        Achievement(
            id = "perfect", title = "满分时刻", desc = "单局全部答对",
            goal = 1, badge = "badge_18_star_wings",
        ) { st -> if (st.history.any { it.total >= 10 && it.correct == it.total }) 1 else 0 },

        Achievement(
            id = "daily_1", title = "每日打卡", desc = "完成一次每日挑战",
            goal = 1, badge = "badge_26_star_gold_big",
        ) { it.stats.dailyRuns },

        Achievement(
            id = "endless_10", title = "无尽挑战者", desc = "无尽模式单局答对 10 题",
            goal = 10, badge = "badge_17_music_blue_big",
        ) { it.stats.endlessBest },

        Achievement(
            id = "moved_out_10", title = "温故知新", desc = "复习时把 10 道错题移出错题本",
            goal = 10, badge = "badge_11_gift_green",
        ) { it.stats.movedOut },

        Achievement(
            id = "fav_5", title = "收藏家", desc = "收藏 5 首歌",
            goal = 5, badge = "badge_19_heart_red",
        ) { it.favorites.size },
    )

    fun unlockedCount(state: PersistedGame): Int = ALL.count { it.unlocked(state) }
}
