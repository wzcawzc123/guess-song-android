package com.xune.guesssong.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.data.HistoryEntry
import com.xune.guesssong.ui.design.ChevronGlyph
import com.xune.guesssong.ui.design.Lobby
import com.xune.guesssong.ui.design.WhiteCard
import com.xune.guesssong.ui.design.StageContentFrame
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 排行榜：按单局得分排序的历史最佳记录（本地榜） */
@Composable
fun LeaderboardScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val top = remember(state.history) { state.history.sortedByDescending { it.score }.take(30) }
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
                    modifier = Modifier.padding(start = 24.dp).size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xE6FFFFFF)).border(1.dp, Color.White, androidx.compose.foundation.shape.CircleShape).stageClickable(scaleTo = 0.92f) { vm.goBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    ChevronGlyph(color = Color(0xFF0E5562), modifier = Modifier.size(18.dp), pointLeft = true)
                }
                Text("排行榜", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(60.dp))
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
                // 排行榜专用数据条
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 22, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        LevelStat("${stats.bestRun}", "最高单局", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
                        LevelStat("${stats.totalScore}", "累计积分", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
                        LevelStat("${stats.runs}", "完成场次", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
                        LevelStat("${stats.bestStreak}", "最高连击", Modifier.weight(1f))
                    }
                }


                if (top.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                painter = painterResource(R.drawable.character_16_state_chibi_confused),
                                contentDescription = null,
                                modifier = Modifier.size(96.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("还没有战绩，先去玩一局吧", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
                        }
                    }
                } else {
                    top.forEachIndexed { i, h -> LeaderboardRow(rank = i + 1, entry = h) }
                }
            }
        }
        }
    }
}

@Composable
private fun LeaderboardStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color(0xFF11433F), fontSize = 18.sp, fontWeight = FontWeight.Black)
        Text(label, color = Color(0xFF6E9A94), fontSize = 10.sp)
    }
}

@Composable
private fun LeaderboardRow(rank: Int, entry: HistoryEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xF2FFFFFF))
            .border(1.dp, if (rank <= 3) Color(0xFF2AC6AB) else Color(0x33FFFFFF), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 前三名用奖牌图，其余用数字
        when (rank) {
            1 -> Image(painter = painterResource(R.drawable.badge_03_medal_gold), contentDescription = "第1名", modifier = Modifier.size(30.dp))
            2 -> Image(painter = painterResource(R.drawable.badge_22_medal_silver_v2), contentDescription = "第2名", modifier = Modifier.size(30.dp))
            3 -> Image(painter = painterResource(R.drawable.badge_23_medal_bronze_v2), contentDescription = "第3名", modifier = Modifier.size(30.dp))
            else -> Text("$rank", color = Color(0xFF11433F), fontSize = 15.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(30.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("${entry.label} · ${entry.difficulty}", color = Color(0xFF11433F), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text("${fmtLeaderTime(entry.at)} · 答对 ${entry.correct}/${entry.total}", color = Color(0xFF6E9A94), fontSize = 10.sp)
        }
        Text("${entry.score}", color = Color(0xFF129381), fontSize = 17.sp, fontWeight = FontWeight.Black)
        Text(" 分", color = Color(0xFF6E9A94), fontSize = 10.sp)
    }
}

private fun fmtLeaderTime(at: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(at))
