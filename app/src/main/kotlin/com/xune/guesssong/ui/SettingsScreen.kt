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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.BuildConfig
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.ListTab
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.kit.FooterNote
import com.xune.guesssong.ui.kit.MistGroup
import com.xune.guesssong.ui.kit.MistRow
import com.xune.guesssong.ui.kit.MistStat
import com.xune.guesssong.ui.kit.SubSectionLabel
import com.xune.guesssong.ui.kit.SystemPage
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun SettingsScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val stats = state.stats

    SystemPage(title = "我的") {
        item(key = "profile") {
            MistGroup {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                Scoring.levelOf(stats.totalScore),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                            )
                            Text(
                                "Lv.${Scoring.levelNumber(stats.totalScore)} · ${stats.totalScore} / ${Scoring.nextLevelAt(stats.totalScore)} 分",
                                fontSize = 11.sp,
                                color = Color(0x80FFFFFF),
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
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
                    MistStat("累计积分", "${stats.totalScore}", Brand.Gold, Modifier.weight(1f))
                    MistStat("对局数", "${stats.runs}", Color.White, Modifier.weight(1f))
                    MistStat("最高单局", "${stats.bestRun}", Color.White, Modifier.weight(1f))
                    MistStat("最高连击", "×${stats.bestStreak}", Color.White, Modifier.weight(1f))
                }
            }
        }

        item(key = "music_label") { SubSectionLabel("我的音乐") }
        item(key = "music") {
            MistGroup {
                MistRow(
                    title = "错题本",
                    subtitle = "答错与超时的歌，可集中复习",
                    iconRes = R.drawable.ic_bookmark,
                    onClick = { vm.openLists(ListTab.WRONG) },
                ) {
                    Text("${state.wrongBook.size} 首", fontSize = 12.sp, color = Color(0x99FFFFFF))
                }
                MistRow(
                    title = "收藏夹",
                    subtitle = "喜欢的歌都在这里",
                    iconRes = R.drawable.ic_heart,
                    onClick = { vm.openLists(ListTab.FAVORITES) },
                    showDivider = false,
                ) {
                    Text("${state.favorites.size} 首", fontSize = 12.sp, color = Color(0x99FFFFFF))
                }
            }
        }

        item(key = "sys_label") { SubSectionLabel("更多设置") }
        item(key = "sys") {
            MistGroup {
                MistRow(
                    title = "历史战绩",
                    subtitle = "最近对局与出歌记录",
                    iconRes = R.drawable.ic_clock,
                    onClick = { vm.navigate(Screen.History) },
                )
                MistRow(
                    title = "服务器设置",
                    subtitle = "网关地址与 API Key",
                    iconRes = R.drawable.ic_settings,
                    onClick = { vm.navigate(Screen.ServerSettings) },
                    showDivider = false,
                )

            }
        }

        item(key = "footer") {
            FooterNote("弦音 ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        }
    }
}
