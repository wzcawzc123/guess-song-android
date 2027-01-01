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
import com.xune.guesssong.ui.kit.MistGroup
import com.xune.guesssong.ui.kit.MistStat
import com.xune.guesssong.ui.kit.rememberDeviceForm
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 排行榜 · 「字与线」薄雾分组版（无金银铜描边，金色只给分数）。
 */
@Composable
fun LeaderboardScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val top = remember(state.history) { state.history.sortedByDescending { it.score }.take(30) }
    val stats = state.stats
    val twoPane = rememberDeviceForm().isLandscapeTwoPane

    GamePage(
        title = "排行榜",
        subtitle = "本地最佳单局战绩",
    ) {
        MistGroup {
            Row(Modifier.fillMaxWidth()) {
                MistStat("最高单局", "${stats.bestRun}", Brand.Gold, Modifier.weight(1f))
                MistStat("累计积分", "${stats.totalScore}", Brand.Gold, Modifier.weight(1f))
                MistStat("完成场次", "${stats.runs}", Color.White, Modifier.weight(1f))
            }
            MistGroupInnerDivider()
            Row(Modifier.fillMaxWidth()) {
                MistStat("最高连击", "×${stats.bestStreak}", Color.White, Modifier.weight(1f))
                MistStat("每日挑战", "${stats.dailyRuns}", Color.White, Modifier.weight(1f))
                MistStat("无尽最佳", "${stats.endlessBest}", Color.White, Modifier.weight(1f))
            }
        }

        if (top.isEmpty()) {
            Spacer(Modifier.height(30.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ranking),
                        contentDescription = null,
                        tint = Brand.Mint.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("还没有战绩，先去玩一局吧", fontSize = 13.sp, color = Brand.WhiteDim)
                }
            }
        } else if (twoPane) {
            // 平板横屏双列榜单
            val left = top.chunked((top.size + 1) / 2).getOrNull(0).orEmpty()
            val right = top.chunked((top.size + 1) / 2).getOrNull(1).orEmpty()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MistGroup(modifier = Modifier.weight(1f)) {
                    left.forEachIndexed { i, e -> LeaderboardItem(rank = i + 1, entry = e, showDivider = i != left.lastIndex) }
                }
                MistGroup(modifier = Modifier.weight(1f)) {
                    right.forEachIndexed { j, e ->
                        val rank = left.size + j + 1
                        LeaderboardItem(rank = rank, entry = e, showDivider = j != right.lastIndex)
                    }
                }
            }
        } else {
            MistGroup {
                top.forEachIndexed { index, entry ->
                    LeaderboardItem(rank = index + 1, entry = entry, showDivider = index != top.lastIndex)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
internal fun MistGroupInnerDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(0.5.dp)
            .background(Color(0x0DFFFFFF)),
    )
}

@Composable
private fun LeaderboardItem(rank: Int, entry: HistoryEntry, showDivider: Boolean) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0x14FFFFFF)),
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
                        tint = Brand.MintBright.copy(alpha = 0.92f),
                        modifier = Modifier.size(17.dp),
                    )
                } else {
                    Text("$rank", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Brand.WhiteDim)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${fmtLeaderTime(entry.at)} · ${entry.difficulty} · 答对 ${entry.correct}/${entry.total}",
                    fontSize = 11.sp,
                    color = Color(0x80FFFFFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(entry.score.toString(), fontSize = 19.sp, fontWeight = FontWeight.Medium, color = Brand.Gold)
                Text(" 分", fontSize = 10.sp, color = Color(0x80FFFFFF), modifier = Modifier.padding(bottom = 2.dp))
            }
        }
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 46.dp)
                    .height(0.5.dp)
                    .background(Color(0x0DFFFFFF)),
            )
        }
    }
}

private fun fmtLeaderTime(at: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(at))
