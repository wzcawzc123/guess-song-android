package com.xune.guesssong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.core.Achievement
import com.xune.guesssong.core.Achievements
import com.xune.guesssong.data.PersistedGame
import com.xune.guesssong.ui.design.ChevronGlyph
import com.xune.guesssong.ui.design.Lobby
import com.xune.guesssong.ui.design.WhiteCard
import com.xune.guesssong.ui.design.StageContentFrame
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import androidx.compose.foundation.Image

/** 徽章素材名 → drawable 资源（素材包 05_badges_rewards 里的 54 个徽章，这里只映射用到的） */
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

/** 成就页：全部成就 × 进度条，达成高亮 / 未达成灰显 */
@Composable
fun AchievementsScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val stats = state.stats

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF35BECB), Color(0xFF1B96A9), Color(0xFF0B5B70)))),
    ) {
        val side = if (maxWidth < 600.dp) 16.dp else 28.dp
        StageContentFrame {
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            // 顶栏
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = side, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.padding(start = 24.dp).size(40.dp).clip(CircleShape).background(Color(0xE6FFFFFF)).border(1.dp, Color.White, CircleShape).stageClickable(scaleTo = 0.92f) { vm.goBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    ChevronGlyph(color = Color(0xFF0E5562), modifier = Modifier.size(18.dp), pointLeft = true)
                }
                Text("成就", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Text(
                    "已解锁 ${Achievements.unlockedCount(state)} / ${Achievements.ALL.size}",
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .overScrollVertical()
                    .scrollEndHaptic()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = side)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 成就专用数据条
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 22, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        LevelStat("${stats.runs}", "对局数", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
                        LevelStat("${stats.bestRun}", "最高单局", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
                        LevelStat("${stats.bestStreak}", "最高连击", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
                        LevelStat("${stats.totalScore}", "累计积分", Modifier.weight(1f))
                    }
                }
                Achievements.ALL.forEach { a -> AchievementRow(a, state) }
            }
        }
        }
    }
}

@Composable
private fun AchievementRow(a: Achievement, state: PersistedGame) {
    val unlocked = a.unlocked(state)
    val cur = a.progress(state)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xF2FFFFFF))
            .border(1.dp, if (unlocked) Color(0xFF2AC6AB) else Color(0x33FFFFFF), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(badgeResOf(a.badge)),
            contentDescription = a.title,
            modifier = Modifier.size(44.dp).graphicsLayerAlpha(if (unlocked) 1f else 0.35f),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(a.title, color = if (unlocked) Color(0xFF11433F) else Color(0xFF86A9A4), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                if (unlocked) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "已解锁",
                        color = Color(0xFF129381),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x221FC5AA))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(a.desc, color = Color(0xFF5D8983), fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE0F2EF)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((cur.toFloat() / a.goal).coerceIn(0f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (unlocked) Color(0xFF1FC5AA) else Color(0x881FC5AA)),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("$cur / ${a.goal}", color = Color(0xFF5D8983), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 给图片加透明度的小工具（避免 import graphicsLayer 的一堆） */
private fun Modifier.graphicsLayerAlpha(value: Float): Modifier =
    this.graphicsLayer { alpha = value }
