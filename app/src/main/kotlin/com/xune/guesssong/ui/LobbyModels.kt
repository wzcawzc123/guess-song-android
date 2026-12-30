package com.xune.guesssong.ui

import com.xune.guesssong.R

/**
 * 大厅的四个玩法入口（对齐效果图：每日挑战 / 闯关模式 / 无尽模式 / 练习模式）。
 *
 * 图标用素材包 03_icons 的高清位图（效果图「图标资源」板里的那套），
 * 不用 miuix 矢量 Symbol —— 素材是手绘描边风，混用会显得还是旧版界面。
 */
enum class LobbyMode(
    val title: String,
    val subtitle: String,
    val iconRes: Int,
    val ready: Boolean,
) {
    DAILY("每日挑战", "今日限定", R.drawable.icon_15_calendar, true),
    CAMPAIGN("闯关模式", "逐步解锁", R.drawable.icon_05_trophy, true),
    ENDLESS("无尽模式", "挑战极限", R.drawable.icon_06_chart, true),
    PRACTICE("练习模式", "自由畅玩", R.drawable.icon_21_headphones, false),
}

/** 底部导航四项（对齐效果图：首页 / 排行榜 / 成就 / 我的） */
enum class LobbyTab(val label: String, val iconRes: Int) {
    HOME("首页", R.drawable.icon_01_home),
    RANK("排行榜", R.drawable.icon_29_trophy_v2),
    ACHIEVE("成就", R.drawable.icon_13_crown),
    MINE("我的", R.drawable.icon_04_settings),
}
