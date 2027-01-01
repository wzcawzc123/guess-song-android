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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.data.HistoryEntry
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.design.RollingValue
import com.xune.guesssong.ui.kit.GamePage
import com.xune.guesssong.ui.kit.StatLine
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 排行榜 · 夜幕舞台。
 *
 * 顶部三栏统计 + 单局分数榜；前三名给金银铜的排名徽标。
 */
@Composable
fun LeaderboardScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val top = remember(state.history) { state.history.sortedByDescending { it.score }.take(30) }
    val stats = state.stats

    GamePage(
        title = "排行榜",
        subtitle = "本地最佳单局战绩",
    ) {
        // 三栏统计
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatLine("最高单局", "${stats.bestRun}", Brand.Gold, Modifier.weight(1f))
            StatLine("累计积分", "${stats.totalScore}", Color.White, Modifier.weight(1f))
            StatLine("完成场次", "${stats.runs}", Color.White, Modifier.weight(1f))
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatLine("最高连击", "×${stats.bestStreak}", Brand.Gold, Modifier.weight(1f))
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
                    Text(
                        text = "还没有战绩，先去玩一局吧",
                        fontSize = 13.sp,
                        color = Brand.WhiteDim,
                    )
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                top.forEachIndexed { index, entry ->
                    LeaderboardRow(rank = index + 1, entry = entry)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** 前三名配色：金 / 银 / 铜，其余玻璃。 */
private fun rankVisual(rank: Int): Triple<Color, Color, Int> = when (rank) {
    1 -> Triple(Color(0xFFFFD98A), Color(0xFFFFE8A3), R.drawable.ic_trophy)
    2 -> Triple(Color(0xFFCBD6E4), Color(0xFFE4ECF5), R.drawable.ic_star)
    3 -> Triple(Color(0xFFE0A279), Color(0xFFF2C5A0), R.drawable.ic_music)
    else -> Triple(Brand.WhiteDim, Brand.WhiteDim, 0)
}

@Composable
private fun LeaderboardRow(rank: Int, entry: HistoryEntry) {
    val (accent, accentBright, medalIcon) = rankVisual(rank)
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (rank <= 3) {
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.16f), accent.copy(alpha = 0.05f)),
                    )
                } else {
                    Brush.horizontalGradient(listOf(Brand.Glass, Brand.Glass))
                },
            )
            .border(
                1.dp,
                if (rank <= 3) accent.copy(alpha = 0.4f) else Brand.GlassStroke,
                shape,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 排名徽标
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (rank <= 3) {
                        Brush.radialGradient(listOf(accent.copy(alpha = 0.4f), accent.copy(alpha = 0.12f)))
                    } else {
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.05f)),
                        )
                    },
                )
                .border(
                    1.dp,
                    if (rank <= 3) accent.copy(alpha = 0.55f) else Brand.GlassStroke,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (medalIcon != 0 && rank <= 3) {
                Icon(
                    painter = painterResource(medalIcon),
                    contentDescription = "第 $rank 名",
                    tint = accentBright,
                    modifier = Modifier.size(18.dp),
                )
            } else {
            Text(
                text = "$rank",
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = accentBright,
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
            RollingValue(value = entry.score) { v ->
                Text(
                    text = "$v",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    color = if (rank <= 3) accentBright else Color.White,
                )
            }
            Text("分", fontSize = 10.sp, color = Brand.WhiteDim)
        }
    }
}

private fun fmtLeaderTime(at: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(at))
