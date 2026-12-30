package com.xune.guesssong.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.xune.guesssong.R

/**
 * 图标资源映射：素材包 03_icons 的 65 个高清位图图标。
 *
 * 为什么不再用 miuix 的矢量 Symbol：素材包给的图标是带描边/渐变/高光的
 * 手绘风格（对应效果图「图标资源」那张板），miuix 的线框矢量图标跟效果图
 * 完全是两种语言，混用会让界面看起来还是旧版。
 *
 * 命名对应关系按语义映射，取的是效果图里出现的那些。
 */
enum class AppIcon(val res: Int) {
    // 导航 / 核心动作
    Home(R.drawable.icon_01_home),
    Play(R.drawable.icon_02_play),
    Pause(R.drawable.icon_03_pause),
    Settings(R.drawable.icon_04_settings),
    Trophy(R.drawable.icon_05_trophy),
    Chart(R.drawable.icon_06_chart),
    Star(R.drawable.icon_07_star),
    Heart(R.drawable.icon_08_heart),
    MusicNote(R.drawable.icon_09_music_note),
    List(R.drawable.icon_10_list),
    Back(R.drawable.icon_11_back),
    Refresh(R.drawable.icon_12_refresh),
    Crown(R.drawable.icon_13_crown),
    Gift(R.drawable.icon_14_gift),
    Calendar(R.drawable.icon_15_calendar),
    Question(R.drawable.icon_16_question),
    Exclaim(R.drawable.icon_17_exclaim),
    Check(R.drawable.icon_18_check),
    Volume(R.drawable.icon_19_volume),
    Mute(R.drawable.icon_20_mute),
    Headphones(R.drawable.icon_21_headphones),
    Share(R.drawable.icon_22_share),
    Close(R.drawable.icon_23_close),
    Fullscreen(R.drawable.icon_24_fullscreen),
    Search(R.drawable.icon_33_search),
    Shuffle(R.drawable.icon_41_shuffle),
    Rewind(R.drawable.icon_42_rewind),
    Info(R.drawable.icon_43_info),
    Shield(R.drawable.icon_54_shield),
    Sparkle(R.drawable.icon_59_sparkle),
}

/** 走 [painterResource]，返回可直接给 Image / Icon 用的 painter。 */
@Composable
fun AppIcon.painter(): Painter = painterResource(res)

/** 无 Compose 上下文时（如列表模型里）拿资源 id，交给 Image 用。 */
val AppIcon.resId: Int get() = res
