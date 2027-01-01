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
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.data.Endpoints
import com.xune.guesssong.ui.kit.GroupCard
import com.xune.guesssong.ui.kit.SystemPage
import com.xune.guesssong.ui.design.ChevronGlyph
import com.xune.guesssong.ui.design.Gloss
import com.xune.guesssong.ui.design.GlossPillButton
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val LOCAL_NET_PERM = "android.permission.ACCESS_LOCAL_NETWORK"

private fun hasLocalPerm(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT < 37) return true
    return ContextCompat.checkSelfPermission(context, LOCAL_NET_PERM) == PackageManager.PERMISSION_GRANTED
}

/** 服务器设置：独立设置页，居中标题 + 天空背景 + 白玻璃卡 */
@Composable
fun ServerSettingsScreen(vm: GameViewModel) {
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
        if (isLocal && !hasLocalPerm(context)) {
            pendingAction = action
            permissionLauncher.launch(LOCAL_NET_PERM)
        } else {
            action()
        }
    }

    Box(Modifier.fillMaxSize()) {
    SystemPage(title = "设置", onBack = { vm.goBack() }) {
        item {
            com.xune.guesssong.ui.kit.MistGroup {
                Spacer(Modifier.height(4.dp))
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("服务器地址", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    Text(
                        "快速预设",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.primary,
                    )
                    PresetRow("本机 · 回环地址", Endpoints.LOOPBACK_URL) {
                        urlState.replaceAllText(Endpoints.LOOPBACK_URL)
                    }
                    for (lan in lanUrls) {
                        PresetRow("局域网 · " + lan.removePrefix("http://").substringBefore(":"), lan) {
                            urlState.replaceAllText(lan)
                        }
                    }
                    if (lanUrls.isEmpty()) {
                        Text(
                            "未检测到局域网 IPv4 地址",
                            fontSize = 11.sp,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                        )
                    }
                    TextField(
                        state = urlState,
                        modifier = Modifier.fillMaxWidth(),
                        label = "网关地址（http://主机:端口）",
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    )
                    TextField(
                        state = keyState,
                        modifier = Modifier.fillMaxWidth(),
                        label = "API Key（X-API-Key）",
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Text(
                        "API Key 只保存在本机，用于请求头 X-API-Key。",
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GhostButton(
                            modifier = Modifier.weight(1f),
                            text = "测试连接",
                            enabled = !vm.testing,
                            onClick = {
                                savedHint = null
                                val url = urlState.text.toString()
                                val key = keyState.text.toString()
                                withLocalPermission(url) { vm.testConnection(url, key) }
                            },
                        )
                        Spacer(Modifier.width(10.dp))
                        GhostButton(
                            modifier = Modifier.weight(1f),
                            text = "保存",
                            onClick = {
                                val url = urlState.text.toString()
                                val key = keyState.text.toString()
                                savedHint = if (vm.saveSettings(url, key)) "已保存" else "保存失败"
                            },
                        )
                    }
                    vm.connectionResult?.let { result ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                result.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (result.ok) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                result.detail,
                                fontSize = 11.sp,
                                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                                maxLines = 2,
                            )
                        }
                        GhostButton(text = "关闭", onClick = { vm.clearConnectionResult() }, height = 34, insideH = 12)
                    }
                    savedHint?.let { hint ->
                        Text(
                            hint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
    ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
}

@Composable
private fun PresetRow(title: String, url: String, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(url, color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 11.sp)
        }
        GhostButton(text = "选用", onClick = onClick, height = 34, insideH = 14)
    }
}
