package com.xune.guesssong.ui

import androidx.compose.ui.res.painterResource
import com.xune.guesssong.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.Screen
import com.xune.guesssong.core.Scoring
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    var confirmReset by remember { mutableStateOf(false) }
    val stats = state.stats

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        topBar = {
            SmallTopAppBar(
                title = "战绩",
                subtitle = "等级 · 记录 · 出歌进度",
                navigationIcon = {
                    IconButton(onClick = { vm.navigate(Screen.Home) }) {
                        Icon(
                            painter = painterResource(R.drawable.icon_11_back),
                            contentDescription = "返回",
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .overScrollVertical()
                .scrollEndHaptic()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("当前等级", style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        Text(Scoring.levelOf(stats.totalScore), style = MiuixTheme.textStyles.title2, color = MiuixTheme.colorScheme.onSurface)
                    }
                    Text("${stats.totalScore} 分", style = MiuixTheme.textStyles.title4, color = MiuixTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    HistoryStat("最佳单局", "${stats.bestRun}")
                    HistoryStat("正确率", "${Scoring.accuracy(stats.correct, stats.answered)}%")
                    HistoryStat("已玩局数", "${stats.runs}")
                    HistoryStat("已答对", "${stats.correct}")
                }
            }

            Spacer(Modifier.height(10.dp))
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("已出歌曲记录", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface)
                        Text(
                            text = "共 ${state.seen.size} 首 · 出过的歌不会重复，直到重置",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    TextButton(
                        text = "重置",
                        onClick = { confirmReset = true },
                        colors = ButtonDefaults.textButtonColors(textColor = MiuixTheme.colorScheme.error),
                    )
                }
            }

            SmallTitle("最近对局")
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                if (state.history.isEmpty()) {
                    Text(
                        text = "还没有对局记录，去首页开始第一局吧",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                } else {
                    val formatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
                    for ((index, entry) in state.history.withIndex()) {
                        key("history-${entry.at}-$index") {
                        if (index > 0) Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.label} · ${entry.difficulty}",
                                    style = MiuixTheme.textStyles.body1,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                Text(
                                    text = formatter.format(Date(entry.at)),
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${entry.score} 分", style = MiuixTheme.textStyles.title4, color = MiuixTheme.colorScheme.primary)
                                Text(
                                    text = "对 ${entry.correct} / ${entry.total}",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                        if (index < state.history.size - 1) {
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider()
                            Spacer(Modifier.height(8.dp))
                        }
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
private fun HistoryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MiuixTheme.textStyles.headline1, color = MiuixTheme.colorScheme.onSurface)
        Text(label, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}
