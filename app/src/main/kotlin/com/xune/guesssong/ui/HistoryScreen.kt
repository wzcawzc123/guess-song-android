package com.xune.guesssong.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.ui.design.ChevronGlyph
import com.xune.guesssong.ui.design.GlassCircleButton
import com.xune.guesssong.ui.design.Gloss
import com.xune.guesssong.ui.design.GlossPillButton
import com.xune.guesssong.ui.design.WhiteCard
import com.xune.guesssong.ui.design.StageContentFrame
import com.xune.guesssong.ui.stageClickable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 战绩 / 个人中心：青空背景 + 白色玻璃卡，与主流程同一套视觉语言 */
@Composable
fun HistoryScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    var confirmReset by remember { mutableStateOf(false) }
    val stats = state.stats
    val levelName = Scoring.levelOf(stats.totalScore)
    val levelNum = Scoring.levelNumber(stats.totalScore)
    val nextAt = Scoring.nextLevelAt(stats.totalScore)
    val progress = Scoring.levelProgress(stats.totalScore)

    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_04_sky_city_v2),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x3310606E), Color(0x5509404E), Color(0x77062F3C)))))
        StageContentFrame {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(size = 40.dp, background = Color(0xE6FFFFFF), borderColor = Color.White, onClick = { vm.goBack() }) {
                    ChevronGlyph(color = Color(0xFF0E5562), modifier = Modifier.size(18.dp), pointLeft = true)
                }
                Text(
                    "个人中心",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(40.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 等级卡：徽章 + 等级名 + 进度条
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 24, padding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.badge_47_crown_gold_v4),
                            contentDescription = null,
                            modifier = Modifier.size(58.dp),
                        )
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(levelName, color = Gloss.Ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
                                Spacer(Modifier.size(6.dp))
                                Text("Lv.$levelNum", color = Color(0xFF129381), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 2.dp))
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Color(0xFFDFF2EF))) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFF7DEFDA), Color(0xFF1BAE96)))),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("${stats.totalScore} / $nextAt 分", color = Gloss.InkSoft, fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        HistoryStat("最佳单局", "${stats.bestRun}", Modifier.weight(1f))
                        HistoryStat("正确率", "${Scoring.accuracy(stats.correct, stats.answered)}%", Modifier.weight(1f))
                        HistoryStat("已玩局数", "${stats.runs}", Modifier.weight(1f))
                        HistoryStat("已答对", "${stats.correct}", Modifier.weight(1f))
                    }
                }

                // 我的音乐：错题本 / 收藏夹 快捷入口
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WhiteCard(modifier = Modifier.weight(1f), radius = 20, padding = PaddingValues(vertical = 12.dp, horizontal = 6.dp), onClick = { vm.openLists(com.xune.guesssong.ListTab.WRONG) }) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(painter = painterResource(R.drawable.icon_36_list_v2), contentDescription = null, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(4.dp))
                            Text("错题本", color = Gloss.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${state.wrongBook.size} 首", color = Gloss.InkSoft, fontSize = 10.sp)
                        }
                    }
                    WhiteCard(modifier = Modifier.weight(1f), radius = 20, padding = PaddingValues(vertical = 12.dp, horizontal = 6.dp), onClick = { vm.openLists(com.xune.guesssong.ListTab.FAVORITES) }) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(painter = painterResource(R.drawable.icon_08_heart), contentDescription = null, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(4.dp))
                            Text("收藏夹", color = Gloss.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${state.favorites.size} 首", color = Gloss.InkSoft, fontSize = 10.sp)
                        }
                    }
                    WhiteCard(modifier = Modifier.weight(1f), radius = 20, padding = PaddingValues(vertical = 12.dp, horizontal = 6.dp), onClick = { vm.navigate(Screen.Settings) }) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(painter = painterResource(R.drawable.icon_04_settings), contentDescription = null, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(4.dp))
                            Text("设置", color = Gloss.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("服务器与 API Key", color = Gloss.InkSoft, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }

                // 最近对局
                Text("最近对局", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 22, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    if (state.history.isEmpty()) {
                        Text(
                            "还没有对局记录，去大厅开始第一局吧",
                            color = Gloss.InkSoft,
                            fontSize = 13.sp,
                        )
                    } else {
                        val formatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
                        state.history.take(30).forEachIndexed { index, entry ->
                            if (index > 0) {
                                Spacer(Modifier.height(8.dp))
                                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE0F2EF)))
                                Spacer(Modifier.height(8.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${entry.label} · ${entry.difficulty}",
                                        color = Gloss.Ink,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(formatter.format(Date(entry.at)), color = Gloss.InkSoft, fontSize = 11.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${entry.score} 分", color = Color(0xFF129381), fontSize = 17.sp, fontWeight = FontWeight.Black)
                                    Text("答对 ${entry.correct} / ${entry.total}", color = Gloss.InkSoft, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // 出歌进度（重置出歌记录）
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 22, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("已出歌曲记录", color = Gloss.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("共 ${state.seen.size} 首 · 出过的歌不会重复，直到重置", color = Gloss.InkSoft, fontSize = 11.sp)
                        }
                        Text(
                            "重置",
                            color = Color(0xFFD95270),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .stageClickable(scaleTo = 0.94f) { confirmReset = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
        }
    }
    if (confirmReset) {
        ConfirmDialog(
            title = "重置出歌记录？",
            message = "之后歌曲会重新开始一轮，分数和战绩保留。",
            confirmText = "重置",
            onConfirm = {
                vm.resetSeen()
                confirmReset = false
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun HistoryStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Gloss.Ink, fontSize = 17.sp, fontWeight = FontWeight.Black)
        Text(label, color = Gloss.InkSoft, fontSize = 10.sp)
    }
}
