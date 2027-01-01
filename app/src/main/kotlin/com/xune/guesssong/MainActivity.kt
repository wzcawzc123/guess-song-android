package com.xune.guesssong

import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.content.ContextCompat
import com.xune.guesssong.ui.ConfirmDialog
import com.xune.guesssong.ui.ToastHost
import com.xune.guesssong.ui.GameScreen
import com.xune.guesssong.ui.design.Palette
import com.xune.guesssong.ui.GuessSongTheme
import com.xune.guesssong.ui.HistoryScreen
import com.xune.guesssong.ui.LeaderboardScreen
import com.xune.guesssong.ui.AchievementsScreen
import com.xune.guesssong.ui.ListsScreen
import com.xune.guesssong.ui.LocalReduceMotion
import com.xune.guesssong.ui.SettingsScreen
import com.xune.guesssong.ui.ServerSettingsScreen

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 舞台式答题/试听期间保持屏幕常亮
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val themeState by vm.theme.state.collectAsState()
            com.xune.guesssong.ui.themekit.AppTheme(themeState) {
                CompositionLocalProvider(LocalReduceMotion provides vm.reduceMotion) {
                    GuessSongApp(vm)
                }
            }
        }
    }
}

@Composable
private fun GuessSongApp(vm: GameViewModel) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? android.app.Activity
    // 系统栏图标跟随主题深浅：深色底用浅色图标，浅色底用深色图标。
    val appDark = com.xune.guesssong.ui.themekit.LocalAppDark.current
    SideEffect {
        val controller = WindowCompat.getInsetsController((view.context as android.app.Activity).window, view)
        val lightBars = !appDark
        controller.isAppearanceLightStatusBars = lightBars
        controller.isAppearanceLightNavigationBars = lightBars
    }

    LaunchedEffect(Unit) { vm.runUpdateCheck(manual = false) }

    // Android 17 起访问回环/局域网需要本地网络权限，进入首页时主动申请一次
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 37 &&
            ContextCompat.checkSelfPermission(context, "android.permission.ACCESS_LOCAL_NETWORK") != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch("android.permission.ACCESS_LOCAL_NETWORK")
        }
    }

    // 返回键：游戏局弹「退出本局？」；二级页面回大厅；
    // 大厅再按一次返回才退出应用，且首次要二次确认（防误触）。
    var confirmExitApp by remember { mutableStateOf(false) }
    BackHandler(enabled = true) {
        when (vm.screen) {
            Screen.Game -> vm.askQuit()
            Screen.Battle -> { vm.battleSession.leave(); vm.navigate(Screen.Home) }
            Screen.Home -> {
                if (confirmExitApp) {
                    activity?.finishAffinity()
                } else {
                    confirmExitApp = true
                }
            }
            // 其余页面逐级回退到「上一级」，栈空了自然落到首页
            else -> {
                val back = vm.goBack()
                if (!back) confirmExitApp = true
            }
        }
    }
    // 新版本更新提示：只在首页或「我的」页弹出，绝不打断游戏局/对战
    val pendingUpdate = vm.updateResult
    if (pendingUpdate is com.xune.guesssong.data.UpdateCheckResult.Available &&
        (vm.screen == Screen.Home || vm.screen == Screen.Settings)) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        ConfirmDialog(
            title = "发现新版本 v${pendingUpdate.tag}",
            message = pendingUpdate.notes,
            confirmText = "去下载",
            dismissText = "稍后再说",
            onConfirm = {
                vm.dismissUpdate()
                runCatching {
                    ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(pendingUpdate.downloadUrl)))
                }
            },
            onDismiss = { vm.dismissUpdate() },
        )
    }

    // 二次确认：只在首页、且已触发过一次返回时显示
    if (confirmExitApp && vm.screen == Screen.Home) {
        ConfirmDialog(
            title = "退出应用？",
            message = "再按一次返回退出「弦音」。",
            confirmText = "退出",
            dismissText = "取消",
            danger = true,
            onConfirm = { activity?.finishAffinity() },
            onDismiss = { confirmExitApp = false },
        )
    }

    com.xune.guesssong.ui.kit.AppShell(current = vm.screen, onSelect = { vm.navigate(it) }) { shellPadding ->
    Box(modifier = Modifier.fillMaxSize().background(top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.background)) {
        val reduce = vm.reduceMotion || LocalReduceMotion.current
        AnimatedContent(
            targetState = vm.screen,
            transitionSpec = {
                if (reduce) {
                    // 减少动态效果：剥离位移与缩放，只保留柔和淡入淡出（120ms）
                    fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                } else {
                    // 进场 200ms / 离场 130ms（离场短 35%，符合「退场比进场短」的规范）
                    val enteringHome = targetState == Screen.Home
                    val enterDur = 200
                    val exitDur = 130
                    val enter = fadeIn(tween(enterDur)) +
                        scaleIn(tween(enterDur), initialScale = if (enteringHome) 0.97f else 1.02f) +
                        slideInHorizontally(tween(enterDur)) { if (enteringHome) -it / 18 else it / 18 }
                    val exit = fadeOut(tween(exitDur)) +
                        scaleOut(tween(exitDur), targetScale = if (enteringHome) 1.02f else 0.98f)
                    enter togetherWith exit
                }
            },
            label = "stageScreen",
        ) { screen ->
            when (screen) {
                Screen.Home -> com.xune.guesssong.ui.home.HomeScreen(vm, shellPadding)
                Screen.Setup -> com.xune.guesssong.ui.setup.SetupScreen(vm)
                Screen.Lists -> ListsScreen(vm)
                Screen.Game -> GameScreen(vm)
                Screen.Settings -> SettingsScreen(vm)
                Screen.History -> HistoryScreen(vm)
                Screen.Leaderboard -> LeaderboardScreen(vm)
                Screen.Achievements -> AchievementsScreen(vm)
                Screen.ServerSettings -> ServerSettingsScreen(vm)
                Screen.Battle -> com.xune.guesssong.ui.BattleScreen(vm, vm.battleSession) { vm.navigate(Screen.Home) }
            }
        }
        if (vm.screen in setOf(Screen.Settings, Screen.History, Screen.Leaderboard, Screen.Achievements)) {
            Box(Modifier.fillMaxSize()) {
                ToastHost(vm.toastMessage) { vm.consumeToast() }
            }
        }
    }
    }
}
