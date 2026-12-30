package com.xune.guesssong.ui

import androidx.compose.ui.res.painterResource
import com.xune.guesssong.R
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.xune.guesssong.BuildConfig
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.ListTab
import com.xune.guesssong.Screen
import com.xune.guesssong.data.Endpoints
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"

private fun hasLocalNetworkPermission(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT < 37) return true
    return ContextCompat.checkSelfPermission(context, LOCAL_NETWORK_PERMISSION) == PackageManager.PERMISSION_GRANTED
}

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
    val levelName = com.xune.guesssong.core.Scoring.levelOf(stats.totalScore)
    val levelNum = com.xune.guesssong.core.Scoring.levelNumber(stats.totalScore)
    val nextAt = com.xune.guesssong.core.Scoring.nextLevelAt(stats.totalScore)
    val levelProgress = com.xune.guesssong.core.Scoring.levelProgress(stats.totalScore)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        topBar = {
            SmallTopAppBar(
                title = "个人中心",
                subtitle = "我的音乐 · 服务器设置",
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
            // 个人资料卡：头像 + 等级 + 数据 + 段位进度
            Spacer(Modifier.height(6.dp))
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.character_07_chibi_sitting_transparent),
                        contentDescription = null,
                        modifier = Modifier.size(56.dp).clip(androidx.compose.foundation.shape.CircleShape),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(levelName, style = MiuixTheme.textStyles.title4, color = MiuixTheme.colorScheme.onSurface)
                        Text("Lv.$levelNum · 听歌猜歌名玩家", style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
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
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(MiuixTheme.colorScheme.surfaceVariant)) {
                    Box(
                        Modifier
                            .fillMaxWidth(levelProgress.coerceIn(0f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MiuixTheme.colorScheme.primary),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("${stats.totalScore} / $nextAt", style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }

            SmallTitle("我的音乐")
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MusicEntry("错题本", R.drawable.icon_36_list_v2, Modifier.weight(1f)) { vm.openLists(ListTab.WRONG) }
                    MusicEntry("收藏夹", R.drawable.icon_08_heart, Modifier.weight(1f)) { vm.openLists(ListTab.FAVORITES) }
                    MusicEntry("历史战绩", R.drawable.icon_05_trophy, Modifier.weight(1f)) { vm.navigate(Screen.History) }
                }
            }
            SmallTitle("服务器地址")
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                Text("快速预设", style = MiuixTheme.textStyles.title4, color = MiuixTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                PresetRow("本机 · 回环地址", Endpoints.LOOPBACK_URL) {
                    urlState.replaceAllText(Endpoints.LOOPBACK_URL)
                }
                for (lan in lanUrls) {
                    PresetRow("局域网 · ${lan.removePrefix("http://").substringBefore(":")}", lan) {
                        urlState.replaceAllText(lan)
                    }
                }
                if (lanUrls.isEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "未检测到局域网 IPv4 地址；连接 Wi-Fi 后重新打开此页即可看到局域网预设",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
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
                Text(
                    text = "API Key 只保存在本机，用于请求头 X-API-Key；本机网关可在网关目录的 .api_key 文件中查看。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        text = "测试连接",
                        onClick = {
                            savedHint = null
                            val url = urlState.text.toString()
                            val key = keyState.text.toString()
                            withLocalPermission(url) { vm.testConnection(url, key) }
                        },
                        enabled = !vm.testing,
                    )
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            val url = urlState.text.toString()
                            val key = keyState.text.toString()
                            if (vm.saveSettings(url, key)) {
                                savedHint = "已保存，设置立即生效"
                                Endpoints.normalizeBaseUrl(url)?.let { urlState.replaceAllText(it) }
                            } else {
                                savedHint = "地址格式不正确，示例：http://127.0.0.1:9101"
                            }
                        },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        minHeight = 40.dp,
                    ) {
                        Text("保存", style = MiuixTheme.textStyles.button, color = MiuixTheme.colorScheme.onPrimary)
                    }
                }
                savedHint?.let { hint ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = hint,
                        style = MiuixTheme.textStyles.footnote1,
                        color = if (hint.startsWith("已保存")) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error,
                    )
                }
                if (vm.testing) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InfiniteProgressIndicator(modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("正在连接网关…", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    }
                }
                vm.connectionResult?.let { result ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = (if (result.ok) "✓ " else "✕ ") + result.title,
                        style = MiuixTheme.textStyles.body1,
                        color = if (result.ok) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = result.detail,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            SmallTitle("几种常见配置")
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                HintRow("本机运行网关", "地址填 ${Endpoints.LOOPBACK_URL}；App 在本机访问回环地址即可，无需额外设置。")
                Spacer(Modifier.height(8.dp))
                HintRow("同一局域网的另一台设备", "电脑或服务器运行网关时，填 http://<局域网IP>:9101，例如 http://192.168.1.20:9101；确保设备与网关在同一 Wi-Fi 且网关监听 0.0.0.0。")
                Spacer(Modifier.height(8.dp))
                HintRow("自定义/远程", "任何 http(s) 地址都可以填，例如反向代理后的 https://guess.example.com；地址会自动去掉末尾斜杠。")
            }

            SmallTitle("Android 17 提示")
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Android 17 起，访问本机回环或局域网网关需要授予「附近设备（本地网络）」权限。首次测试连接时如弹出授权请允许；如已拒绝，可到系统设置 → 应用 → 听歌猜歌名 → 权限中重新开启。",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            SmallTitle("关于")
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                Text("听歌猜歌名 Android 版", style = MiuixTheme.textStyles.title4, color = MiuixTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}） · 作者 是你吗薰儿",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "曲目元数据与完整音源来自自建网关 guess-song-gateway；VIP 未登录时自动回落到 iTunes / Deezer 的 30 秒公开试听。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MiuixTheme.textStyles.title4, color = MiuixTheme.colorScheme.onSurface)
        Text(label, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
private fun MusicEntry(label: String, iconRes: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MiuixTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurface, maxLines = 1)
    }
}

@Composable
private fun PresetRow(title: String, url: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface)
            Text(url, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
        TextButton(text = "选用", onClick = onClick)
    }
}

@Composable
private fun HintRow(title: String, detail: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface)
        Text(detail, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}
