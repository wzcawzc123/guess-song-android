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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.data.HistoryEntry
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.kit.GamePage
import com.xune.guesssong.ui.kit.StatLine
import com.xune.guesssong.ui.kit.rememberDeviceForm
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 排行榜 · 恢复 2.0.0 的「字与线」骨架：三栏细线统计 + 独立圆角小卡。
 * 徽章使用线性矢量小图标（不用贴图），金色只保留在分数与单局最高分。
 * 横屏平板两列排布，手机与平板竖屏保持单列。
 */
@Composable
fun LeaderboardScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val top = remember(state.history) { state.history.sortedByDescending { it.score }.take(30) }
    val stats = state.stats
    val twoCols = rememberDeviceForm().isLandscapeTwoPane

    GamePage(
        title = "排行榜",
        subtitle = "本地最佳单局战绩",
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatLine("最高单局", "${stats.bestRun}", Brand.Gold, Modifier.weight(1f))
            StatLine("累计积分", "${stats.totalScore}", Brand.Gold, Modifier.weight(1f))
            StatLine("完成场次", "${stats.runs}", Color.White, Modifier.weight(1f))
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatLine("最高连击", "×${stats.bestStreak}", Color.White, Modifier.weight(1f))
            StatLine("每日挑战", "${stats.dailyRuns}", Color.White, Modifier.weight(1f))
            StatLine("无尽最佳", "${stats.endlessBest}", Color.White, Modifier.weight(1f))
        }

        if (top.isEmpty()) {
            Spacer(Modifier.height(30.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ranking),
                        contentDescription = null,
                        tint = Brand.Mint.copy(alpha = 0.5f),
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("还没有战绩，先去玩一局吧", fontSize = 13.sp, color = Brand.WhiteDim)
                }
            }
        } else if (twoCols) {
            val half = (top.size + 1) / 2
            val left = top.take(half)
            val right = top.drop(half)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    left.forEachIndexed { index, entry ->
                        LeaderboardRow(rank = index + 1, entry = entry)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    right.forEachIndexed { j, entry ->
                        LeaderboardRow(rank = half + j + 1, entry = entry)
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                top.forEachIndexed { index, entry ->
                    LeaderboardRow(rank = index + 1, entry = entry)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun LeaderboardRow(rank: Int, entry: HistoryEntry) {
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
                .size(38.dp)
                .clip(CircleShape)
                .background(if (rank <= 3) Brand.Mint.copy(alpha = 0.14f) else Color(0x14FFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            if (rank <= 3) {
                Icon(
                    painter = painterResource(
                        when (rank) {
                            1 -> R.drawable.ic_trophy
                            2 -> R.drawable.ic_star
                            else -> R.drawable.ic_music
                        }
                    ),
                    contentDescription = "第 $rank 名",
                    tint = Brand.MintBright,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Text(
                    text = "$rank",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.WhiteDim,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = entry.label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${fmtLeaderTime(entry.at)} · ${entry.difficulty} · 答对 ${entry.correct}/${entry.total}",
                fontSize = 11.sp,
                color = Brand.WhiteDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${entry.score}",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = Brand.Gold,
            )
            Text("分", fontSize = 10.sp, color = Brand.WhiteDim)
        }
    }
}

private fun fmtLeaderTime(at: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(at))
