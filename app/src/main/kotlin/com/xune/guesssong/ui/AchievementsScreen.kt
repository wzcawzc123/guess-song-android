package com.xune.guesssong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.xune.guesssong.ui.kit.StatLine
import com.xune.guesssong.ui.kit.rememberDeviceForm
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

/**
 * 成就页 · 恢复 2.0.0 骨架：三栏细线统计 + 独立圆角成就小卡。
 * 徽章换线性矢量图标（不用 PNG 贴图），进度用 2dp 极简细线，金色只给积分统计。
 */
@Composable
fun AchievementsScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val stats = state.stats
    val unlockedCount = Achievements.unlockedCount(state)
    val twoCols = rememberDeviceForm().isLandscapeTwoPane

    GamePage(
        title = "成就",
        subtitle = "已解锁 $unlockedCount / ${Achievements.ALL.size}",
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatLine("对局数", "${stats.runs}", Color.White, Modifier.weight(1f))
            StatLine("最高单局", "${stats.bestRun}", Color.White, Modifier.weight(1f))
            StatLine("最高连击", "×${stats.bestStreak}", Color.White, Modifier.weight(1f))
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatLine("累计积分", "${stats.totalScore}", Brand.Gold, Modifier.weight(1f))
            StatLine("每日挑战", "${stats.dailyRuns}", Color.White, Modifier.weight(1f))
            StatLine("无尽最佳", "${stats.endlessBest}", Color.White, Modifier.weight(1f))
        }

        Spacer(Modifier.height(6.dp))
        if (twoCols) {
            val half = (Achievements.ALL.size + 1) / 2
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Achievements.ALL.take(half).forEach { AchievementRow(it, state) }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Achievements.ALL.drop(half).forEach { AchievementRow(it, state) }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Achievements.ALL.forEach { AchievementRow(it, state) }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun AchievementRow(achievement: Achievement, state: PersistedGame) {
    val unlocked = achievement.unlocked(state)
    val cur = achievement.progress(state)
    val progress = (cur.toFloat() / achievement.goal).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brand.Glass)
            .border(1.dp, Brand.GlassStroke, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (unlocked) Brand.Mint.copy(alpha = 0.16f) else Color(0x12FFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(badgeLineRes(achievement.badge)),
                contentDescription = achievement.title,
                tint = if (unlocked) Brand.MintBright else Brand.WhiteDim.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = achievement.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (unlocked) Color.White else Brand.WhiteDim,
                )
                if (unlocked) {
                    Spacer(Modifier.width(6.dp))
                    Text(text = "已解锁", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Brand.MintBright)
                }
            }
            Text(text = achievement.desc, fontSize = 11.sp, color = Brand.WhiteDim)
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x14FFFFFF)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(2.dp)
                            .background(if (unlocked) Brand.MintBright else Brand.Mint),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "$cur / ${achievement.goal}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (unlocked) Brand.MintBright else Brand.WhiteDim,
                )
            }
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
