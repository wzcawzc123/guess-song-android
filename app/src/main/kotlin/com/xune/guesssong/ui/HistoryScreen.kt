package com.xune.guesssong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.data.HistoryEntry
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.kit.MistGroup
import com.xune.guesssong.ui.kit.MistRow
import com.xune.guesssong.ui.kit.MistStat
import com.xune.guesssong.ui.kit.SubSectionLabel
import com.xune.guesssong.ui.kit.SystemPage
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    var confirmReset by remember { mutableStateOf(false) }
    val stats = state.stats
    val rows = state.history.take(20)

    SystemPage(
        title = "历史战绩",
        onBack = { vm.goBack() },
        actions = {
            if (state.seen.isNotEmpty() || state.battleSeen.isNotEmpty()) {
                Text(
                    text = "重置出歌",
                    fontSize = 12.sp,
                    color = Brand.MintBright,
                    modifier = Modifier
                        .stageClickable(scaleTo = 0.95f) { confirmReset = true }
                        .padding(vertical = 6.dp),
                )
            }
        },
    ) {
        item(key = "level") {
            MistGroup {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${Scoring.levelOf(stats.totalScore)} · Lv.${Scoring.levelNumber(stats.totalScore)}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${stats.totalScore}/${Scoring.nextLevelAt(stats.totalScore)}",
                            fontSize = 11.sp,
                            color = Color(0x80FFFFFF),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0x14FFFFFF))) {
                        Box(
                            Modifier
                                .fillMaxWidth(Scoring.levelProgress(stats.totalScore).coerceIn(0.03f, 1f))
                                .height(2.dp)
                                .background(Brand.MintBright),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                    MistStat("最佳单局", "${stats.bestRun}", Brand.Gold, Modifier.weight(1f))
                    MistStat("正确率", "${Scoring.accuracy(stats.correct, stats.answered)}%", Color.White, Modifier.weight(1f))
                    MistStat("对局", "${stats.runs}", Color.White, Modifier.weight(1f))
                    MistStat("已答对", "${stats.correct}", Color.White, Modifier.weight(1f))
                }
            }
        }

        item(key = "recent_label") { SubSectionLabel("最近对局") }
        if (rows.isEmpty()) {
            item(key = "empty") {
                Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                    Text("还没有对局记录，去首页开始第一局吧", fontSize = 13.sp, color = Color(0x80FFFFFF))
                }
            }
        } else {
            item(key = "history_group") {
                MistGroup {
                    rows.forEachIndexed { idx, entry ->
                        HistoryMistLine(entry, idx == rows.lastIndex)
                    }
                }
            }
        }

    }

    if (confirmReset) {
        ConfirmDialog(
            title = "重置全部出歌记录？",
            message = "将同时清空单机已出 ${state.seen.size} 首与联机对战已出的歌曲记录。重置后两种模式都会重新抽歌，分数和战绩保留。",
            confirmText = "重置",
            onConfirm = { vm.resetSeen(); confirmReset = false },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun HistoryMistLine(entry: HistoryEntry, last: Boolean) {
    val formatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    MistRow(
        title = "${entry.label} · ${entry.difficulty}",
        subtitle = formatter.format(Date(entry.at)),
        showDivider = !last,
    ) {
        Text("${entry.correct}/${entry.total}", fontSize = 11.sp, color = Color(0x80FFFFFF), modifier = Modifier.padding(end = 10.dp))
        Text("${entry.score} 分", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Brand.Gold)
    }
}
