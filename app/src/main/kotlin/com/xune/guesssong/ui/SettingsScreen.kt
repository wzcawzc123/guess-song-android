package com.xune.guesssong.ui

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.xune.guesssong.BuildConfig
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.ListTab
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.data.Endpoints
import com.xune.guesssong.ui.design.ChevronGlyph
import com.xune.guesssong.ui.design.GlassCircleButton
import com.xune.guesssong.ui.design.Gloss
import com.xune.guesssong.ui.design.GlossPillButton
import com.xune.guesssong.ui.design.WhiteCard
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField

private const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"

private fun hasLocalNetworkPermission(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT < 37) return true
    return ContextCompat.checkSelfPermission(context, LOCAL_NETWORK_PERMISSION) == PackageManager.PERMISSION_GRANTED
}

/** 个人中心：天空背景 + 白玻璃卡，与大厅/排行榜/成就同一套视觉语言 */
@Composable
fun SettingsScreen(vm: GameViewModel) {
    val endpoint by vm.settings.endpoint.collectAsState()
    val urlState = rememberTextFieldState(endpoint.baseUrl)
    val keyState = rememberTextFieldState(endpoint.apiKey)
    val context = LocalContext.current
    var savedHint by remember { mutableStateOf<String?>(null) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val lanUrls = remember { Endpoints.lanUrls() }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingAction
        pendingAction = null
        if (granted) action?.invoke() else vm.reportPermissionDenied()
    }

    fun withLocalPermission(url: String, action: () -> Unit) {
        val normalized = Endpoints.normalizeBaseUrl(url)
        val isLocal = normalized != null && Endpoints.isLocalAddress(normalized)
        if (isLocal && !hasLocalNetworkPermission(context)) {
            pendingAction = action
            permissionLauncher.launch(LOCAL_NETWORK_PERMISSION)
        } else {
            action()
        }
    }

    val state by vm.gameState.collectAsState()
    val stats = state.stats
    val levelName = Scoring.levelOf(stats.totalScore)
    val levelNum = Scoring.levelNumber(stats.totalScore)
    val nextAt = Scoring.nextLevelAt(stats.totalScore)
    val levelProgress = Scoring.levelProgress(stats.totalScore)

    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_04_sky_city_v2),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x3310606E), Color(0x5509404E), Color(0x77062F3C)))))
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            // 顶栏
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xE6FFFFFF)).border(1.dp, Color.White, CircleShape).clickable { vm.navigate(Screen.Home) },
                    contentAlignment = Alignment.Center,
                ) {
                    ChevronGlyph(color = Color(0xFF0E5562), modifier = Modifier.size(18.dp), pointLeft = true)
                }
                Text("个人中心", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Spacer(Modifier.size(40.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 个人资料卡
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 24, padding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.character_07_chibi_sitting_transparent),
                            contentDescription = null,
                            modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFE8F7F3)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(levelName, color = Color(0xFF11433F), fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text("Lv.$levelNum · 听歌猜歌名玩家", color = Color(0xFF6E9A94), fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        ProfileStat("${stats.totalScore}", "累计积分", Modifier.weight(1f))
                        ProfileStat("${stats.runs}", "对局数", Modifier.weight(1f))
                        ProfileStat("${stats.bestRun}", "最高单局", Modifier.weight(1f))
                        ProfileStat("${stats.bestStreak}", "最高连击", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)).background(Color(0xFFDFF2EF))) {
                        Box(Modifier.fillMaxWidth(levelProgress.coerceIn(0f, 1f)).height(7.dp).clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Color(0xFF7DEFDA), Color(0xFF1BAE96)))))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${stats.totalScore} / $nextAt", color = Color(0xFF6E9A94), fontSize = 10.sp)
                }

                // 我的音乐
                Text("我的音乐", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MusicEntry("错题本", R.drawable.icon_36_list_v2, Modifier.weight(1f)) { vm.openLists(ListTab.WRONG) }
                    MusicEntry("收藏夹", R.drawable.icon_08_heart, Modifier.weight(1f)) { vm.openLists(ListTab.FAVORITES) }
                    MusicEntry("历史战绩", R.drawable.icon_05_trophy, Modifier.weight(1f)) { vm.navigate(Screen.History) }
                }

                // 服务器地址
                Text("服务器地址", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 22, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    Text("快速预设", color = Color(0xFF11433F), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    PresetRow("本机 · 回环地址", Endpoints.LOOPBACK_URL) { urlState.replaceAllText(Endpoints.LOOPBACK_URL) }
                    for (lan in lanUrls) {
                        PresetRow("局域网 · ${lan.removePrefix("http://").substringBefore(":")}", lan) { urlState.replaceAllText(lan) }
                    }
                    if (lanUrls.isEmpty()) {
                        Text("未检测到局域网 IPv4 地址；连接 Wi-Fi 后重新打开此页即可看到局域网预设", color = Color(0xFF6E9A94), fontSize = 11.sp, lineHeight = 15.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE0F2EF)))
                    Spacer(Modifier.height(10.dp))
                    TextField(
                        state = urlState,
                        modifier = Modifier.fillMaxWidth(),
                        label = "网关地址（http://主机:端口）",
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    )
                    Spacer(Modifier.height(10.dp))
                    TextField(
                        state = keyState,
                        modifier = Modifier.fillMaxWidth(),
                        label = "API Key（X-API-Key）",
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("API Key 只保存在本机，用于请求头 X-API-Key；本机网关可在网关目录的 .api_key 文件中查看。", color = Color(0xFF6E9A94), fontSize = 11.sp, lineHeight = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(text = "测试连接", onClick = {
                            savedHint = null
                            val url = urlState.text.toString()
                            val key = keyState.text.toString()
                            withLocalPermission(url) { vm.testConnection(url, key) }
                        }, enabled = !vm.testing)
                        Spacer(Modifier.width(10.dp))
                        GlossPillButton(text = "保存", onClick = {
                            val url = urlState.text.toString()
                            val key = keyState.text.toString()
                            savedHint = if (vm.saveSettings(url, key)) "已保存" else "保存失败：请检查地址格式"
                        }, height = 44.dp, textSize = 15.sp)
                    }
                    vm.testing.let {
                        if (it) {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                InfiniteProgressIndicator(modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("正在连接网关…", color = Color(0xFF6E9A94), fontSize = 12.sp)
                            }
                        }
                    }
                    vm.connectionResult?.let { result ->
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(result.title, color = if (result.ok) Color(0xFF129381) else Color(0xFFD95270), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Text(result.detail, color = Color(0xFF6E9A94), fontSize = 11.sp, maxLines = 2)
                        }
                        Spacer(Modifier.height(4.dp))
                        TextButton(text = "关闭", onClick = { vm.clearConnectionResult() })
                    }
                    savedHint?.let { hint ->
                        Spacer(Modifier.height(8.dp))
                        Text(hint, color = Color(0xFF129381), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // 连接提示
                Text("连接提示", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 22, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    HintRow("本机运行网关", "地址填 ${Endpoints.LOOPBACK_URL}；App 在本机访问回环地址即可，无需额外设置。")
                    Spacer(Modifier.height(8.dp))
                    HintRow("同一局域网的另一台设备", "电脑或服务器运行网关时，填 http://<局域网IP>:9101；确保设备与网关在同一 Wi-Fi 且网关监听 0.0.0.0。")
                    Spacer(Modifier.height(8.dp))
                    HintRow("自定义/远程", "任何 http(s) 地址都可以填，例如反向代理后的 https://guess.example.com；地址会自动去掉末尾斜杠。")
                }

                // 关于
                Text("关于", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 22, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(painter = painterResource(R.drawable.logo_01_music_quiz_main), contentDescription = null, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("听歌猜歌名", color = Color(0xFF11433F), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）", color = Color(0xFF6E9A94), fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        if (savedHint != null) {
            // 已在卡片内显示
        }

        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color(0xFF11433F), fontSize = 18.sp, fontWeight = FontWeight.Black)
        Text(label, color = Color(0xFF6E9A94), fontSize = 10.sp)
    }
}

@Composable
private fun MusicEntry(label: String, iconRes: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xF2FFFFFF))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, color = Color(0xFF11433F), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun PresetRow(title: String, url: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color(0xFF11433F), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(url, color = Color(0xFF6E9A94), fontSize = 11.sp)
        }
        TextButton(text = "选用", onClick = onClick)
    }
}

@Composable
private fun HintRow(title: String, detail: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, color = Color(0xFF11433F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(detail, color = Color(0xFF6E9A94), fontSize = 11.sp, lineHeight = 15.sp)
    }
}
