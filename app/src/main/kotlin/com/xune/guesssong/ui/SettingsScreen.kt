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
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.xune.guesssong.ui.PromptDialog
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
    var showNickDialog by remember { mutableStateOf(false) }
    val nickname by vm.profileStore.nickname.collectAsState()
    val avatarB64 by vm.profileStore.avatarBase64.collectAsState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { vm.profileStore.loadAvatarFromUri(uri) }
    }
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
                        // 头像：点击换相册图
                        val bmp = remember(avatarB64) {
                            runCatching {
                                val raw = android.util.Base64.decode(avatarB64, android.util.Base64.DEFAULT)
                                android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.size)?.asImageBitmap()
                            }.getOrNull()
                        }
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(if (bmp != null) Color.Transparent else Brand.Mint.copy(alpha = 0.18f))
                                .clickable { avatarPicker.launch("image/*") },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (bmp != null) {
                                Image(bitmap = bmp, contentDescription = "头像", modifier = Modifier.size(52.dp).clip(CircleShape))
                            } else {
                                Text(nickname.take(1), color = Brand.MintBright, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { showNickDialog = true },
                            ) {
                                Text(nickname, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("编辑", fontSize = 11.sp, color = Brand.MintBright)
                            }
                            Spacer(Modifier.height(3.dp))
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp),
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
                    title = "检查更新",
                    subtitle = if (vm.updateChecking) "正在检查…" else "当前版本 v${BuildConfig.VERSION_NAME} · 每次冷启动自动检查",
                    iconRes = R.drawable.ic_download,
                    onClick = { if (!vm.updateChecking) vm.runUpdateCheck(manual = true) },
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
            Text(
                "表情素材 Twemoji © Twitter, Inc. · CC-BY 4.0",
                fontSize = 10.sp,
                color = Color(0x40FFFFFF),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }

    if (showNickDialog) {
        PromptDialog(
            title = "修改昵称",
            initial = nickname,
            placeholder = "输入你的昵称（12 字以内）",
            confirmText = "保存",
            onConfirm = { name ->
                vm.profileStore.setNickname(name)
                showNickDialog = false
            },
            onDismiss = { showNickDialog = false },
        )
    }
}
