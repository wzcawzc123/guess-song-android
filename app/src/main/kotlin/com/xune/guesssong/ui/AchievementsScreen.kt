package com.xune.guesssong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.core.Achievement
import com.xune.guesssong.core.Achievements
import com.xune.guesssong.data.PersistedGame
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.kit.GamePage
import com.xune.guesssong.ui.kit.MistGroup
import com.xune.guesssong.ui.kit.MistStat
import com.xune.guesssong.ui.kit.rememberDeviceForm
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

/**
 * 成就页 · 「字与线」薄雾分组版：线性小图标 + 极细进度线，金色仅保留给积分统计。
 */
@Composable
fun AchievementsScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val stats = state.stats
    val unlockedCount = Achievements.unlockedCount(state)
    val twoPane = rememberDeviceForm().isLandscapeTwoPane

    GamePage(
        title = "成就",
        subtitle = "已解锁 $unlockedCount / ${Achievements.ALL.size}",
    ) {
        MistGroup {
            Row(Modifier.fillMaxWidth()) {
                MistStat("对局数", "${stats.runs}", Color.White, Modifier.weight(1f))
                MistStat("最高单局", "${stats.bestRun}", Brand.Gold, Modifier.weight(1f))
                MistStat("最高连击", "×${stats.bestStreak}", Color.White, Modifier.weight(1f))
            }
            MistGroupInnerDivider()
            Row(Modifier.fillMaxWidth()) {
                MistStat("累计积分", "${stats.totalScore}", Brand.Gold, Modifier.weight(1f))
                MistStat("每日挑战", "${stats.dailyRuns}", Color.White, Modifier.weight(1f))
                MistStat("无尽最佳", "${stats.endlessBest}", Color.White, Modifier.weight(1f))
            }
        }

        if (twoPane) {
            val half = (Achievements.ALL.size + 1) / 2
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MistGroup(modifier = Modifier.weight(1f)) {
                    Achievements.ALL.take(half).forEachIndexed { i, a ->
                        AchievementItem(a, state, i != half - 1)
                    }
                }
                MistGroup(modifier = Modifier.weight(1f)) {
                    Achievements.ALL.drop(half).forEachIndexed { j, a ->
                        AchievementItem(a, state, j != Achievements.ALL.drop(half).lastIndex)
                    }
                }
            }
        } else {
            MistGroup {
                Achievements.ALL.forEachIndexed { i, a ->
                    AchievementItem(a, state, i != Achievements.ALL.lastIndex)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun AchievementItem(achievement: Achievement, state: PersistedGame, showDivider: Boolean) {
    val unlocked = achievement.unlocked(state)
    val cur = achievement.progress(state)
    val progress = (cur.toFloat() / achievement.goal).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) Brand.Mint.copy(alpha = 0.16f) else Color(0x0DFFFFFF)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(badgeLineRes(achievement.badge)),
                    contentDescription = achievement.title,
                    tint = if (unlocked) Brand.MintBright else Color(0x66FFFFFF),
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = achievement.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (unlocked) Color.White else Brand.WhiteDim,
                    )
                    if (unlocked) {
                        Spacer(Modifier.width(8.dp))
                        Text("已解锁", fontSize = 10.sp, color = Brand.MintBright.copy(alpha = 0.85f))
                    }
                }
                Text(
                    text = achievement.desc,
                    fontSize = 11.sp,
                    color = Color(0x80FFFFFF),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$cur / ${achievement.goal}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (unlocked) Brand.MintBright else Brand.WhiteDim,
            )
        }
        // 极简细进度线（2dp 深底 + 薄荷填充）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x14FFFFFF)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(2.dp)
                    .background(if (unlocked) Brand.MintBright else Brand.Mint.copy(alpha = 0.65f)),
            )
        }
        Spacer(Modifier.height(12.dp))
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp)
                    .height(0.5.dp)
                    .background(Color(0x0DFFFFFF)),
            )
        }
    }
}

private fun badgeLineRes(name: String): Int = when (name) {
    "badge_05_star_gold" -> R.drawable.ic_star
    "badge_13_treasure_chest" -> R.drawable.ic_chest
    "badge_03_medal_gold" -> R.drawable.ic_star
    "badge_15_crown_gold_big" -> R.drawable.ic_crown
    "badge_21_trophy_gold" -> R.drawable.ic_trophy
    "badge_18_star_wings" -> R.drawable.ic_fire
    "badge_26_star_gold_big" -> R.drawable.ic_crown
    "badge_17_music_blue_big" -> R.drawable.ic_music
    "badge_11_gift_green" -> R.drawable.ic_heart
    "badge_19_heart_red" -> R.drawable.ic_heart
    else -> R.drawable.ic_star
}
