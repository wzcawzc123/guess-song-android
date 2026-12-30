package com.xune.guesssong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.core.Achievement
import com.xune.guesssong.core.Achievements
import com.xune.guesssong.data.PersistedGame
import com.xune.guesssong.ui.design.Lobby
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

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(Lobby.Background)),
    ) {
        val side = if (maxWidth < 600.dp) 16.dp else 28.dp
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            // 顶栏
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = side, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).clickable { vm.navigate(Screen.Home) },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.icon_11_back),
                        contentDescription = "返回",
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text("成就", color = Lobby.Ink, fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                Text(
                    "已解锁 ${Achievements.unlockedCount(state)} / ${Achievements.ALL.size}",
                    color = Lobby.Muted,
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
                Achievements.ALL.forEach { a -> AchievementRow(a, state) }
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
            .background(Color.White)
            .border(1.dp, if (unlocked) Lobby.Mint.copy(alpha = 0.45f) else Lobby.Stroke, RoundedCornerShape(20.dp))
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
                Text(a.title, color = if (unlocked) Lobby.Ink else Lobby.Faint, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                if (unlocked) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "已解锁",
                        color = Lobby.Mint,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Lobby.Mint.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(a.desc, color = Lobby.Muted, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Lobby.Stroke),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((cur.toFloat() / a.goal).coerceIn(0f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (unlocked) Lobby.Mint else Lobby.Mint.copy(alpha = 0.55f)),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("$cur / ${a.goal}", color = Lobby.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 给图片加透明度的小工具（避免 import graphicsLayer 的一堆） */
private fun Modifier.graphicsLayerAlpha(value: Float): Modifier =
    this.graphicsLayer { alpha = value }
