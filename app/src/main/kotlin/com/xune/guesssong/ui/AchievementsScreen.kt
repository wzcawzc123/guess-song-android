package com.xune.guesssong.ui

import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.xune.guesssong.ui.kit.StageProgress
import top.yukonga.miuix.kmp.basic.Text

/**
 * 成就页 · 夜幕舞台。
 *
 * 徽章保留原素材（05_badges_rewards 插画风格与夜幕搭），
 * 行卡换玻璃底：达成时徽章点亮 + 薄荷进度条，未达成灰显。
 */
@Composable
fun AchievementsScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val stats = state.stats
    val unlockedCount = Achievements.unlockedCount(state)

    GamePage(
        title = "成就",
        subtitle = "已解锁 $unlockedCount / ${Achievements.ALL.size}",
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatLine("对局数", "${stats.runs}", Color.White, Modifier.weight(1f))
            StatLine("最高单局", "${stats.bestRun}", Brand.Gold, Modifier.weight(1f))
            StatLine("最高连击", "×${stats.bestStreak}", Brand.Gold, Modifier.weight(1f))
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatLine("累计积分", "${stats.totalScore}", Brand.Gold, Modifier.weight(1f))
            StatLine("每日挑战", "${stats.dailyRuns}", Color.White, Modifier.weight(1f))
            StatLine("无尽最佳", "${stats.endlessBest}", Color.White, Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Achievements.ALL.forEach { achievement ->
                AchievementRow(achievement, state)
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
            .background(
                if (unlocked) {
                    Brush.horizontalGradient(
                        listOf(Brand.Gold.copy(alpha = 0.14f), Brand.Gold.copy(alpha = 0.04f)),
                    )
                } else {
                    Brush.horizontalGradient(listOf(Brand.Glass, Brand.Glass))
                },
            )
            .border(
                1.dp,
                if (unlocked) Brand.Gold.copy(alpha = 0.35f) else Brand.GlassStroke,
                shape,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(badgeResOf(achievement.badge)),
            contentDescription = achievement.title,
            modifier = Modifier.size(46.dp).alpha(if (unlocked) 1f else 0.35f),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = achievement.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (unlocked) Color.White else Brand.WhiteDim,
                )
                if (unlocked) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "已解锁",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Brand.GoldBright,
                    )
                }
            }
            Text(
                text = achievement.desc,
                fontSize = 11.sp,
                color = Brand.WhiteDim,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StageProgress(
                    progress = progress,
                    modifier = Modifier.weight(1f),
                    color = if (unlocked) Brand.Gold else Brand.Mint,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$cur / ${achievement.goal}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (unlocked) Brand.GoldBright else Brand.WhiteDim,
                )
            }
        }
    }
}

/** 徽章素材名 → drawable 资源（素材包 05_badges_rewards 里的徽章）。 */
private fun badgeResOf(name: String): Int = when (name) {
    "badge_05_star_gold" -> R.drawable.badge_05_star_gold
    "badge_13_treasure_chest" -> R.drawable.badge_13_treasure_chest
    "badge_03_medal_gold" -> R.drawable.badge_03_medal_gold
    "badge_15_crown_gold_big" -> R.drawable.badge_15_crown_gold_big
    "badge_21_trophy_gold" -> R.drawable.badge_21_trophy_gold
    "badge_18_star_wings" -> R.drawable.badge_18_star_wings
    "badge_26_star_gold_big" -> R.drawable.badge_26_star_gold_big
    "badge_17_music_blue_big" -> R.drawable.badge_17_music_blue_big
    "badge_11_gift_green" -> R.drawable.badge_11_gift_green
    "badge_19_heart_red" -> R.drawable.badge_19_heart_red
    else -> R.drawable.badge_05_star_gold
}
