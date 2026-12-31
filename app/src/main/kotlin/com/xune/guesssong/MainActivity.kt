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
import com.xune.guesssong.ui.GameScreen
import com.xune.guesssong.ui.design.Palette
import com.xune.guesssong.ui.GuessSongTheme
import com.xune.guesssong.ui.HistoryScreen
import com.xune.guesssong.ui.HomeScreen
import com.xune.guesssong.ui.SetupScreen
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
            GuessSongTheme {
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
    // 浅色游戏大厅使用深色系统图标，深色答题舞台切回浅色系统图标。
    SideEffect {
        val controller = WindowCompat.getInsetsController((view.context as android.app.Activity).window, view)
        val lightBars = vm.screen == Screen.Settings
        controller.isAppearanceLightStatusBars = lightBars
        controller.isAppearanceLightNavigationBars = lightBars
    }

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
    // 二次确认：只在首页、且已触发过一次返回时显示
    if (confirmExitApp && vm.screen == Screen.Home) {
        ConfirmDialog(
            title = "退出应用？",
            message = "再按一次返回退出「听歌猜歌名」。",
            confirmText = "退出",
            dismissText = "取消",
            danger = true,
            onConfirm = { activity?.finishAffinity() },
            onDismiss = { confirmExitApp = false },
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(ComposeColor(0xFF35BECB), ComposeColor(0xFF1B96A9), ComposeColor(0xFF0B5B70))))) {
        val reduce = vm.reduceMotion || LocalReduceMotion.current
        AnimatedContent(
            targetState = vm.screen,
            transitionSpec = {
                if (reduce) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    val enteringHome = targetState == Screen.Home
                    val enter = fadeIn(tween(240)) + scaleIn(tween(280), initialScale = if (enteringHome) 0.96f else 1.03f) +
                        slideInHorizontally(tween(280)) { if (enteringHome) -it / 16 else it / 16 }
                    val exit = fadeOut(tween(180)) + scaleOut(tween(220), targetScale = if (enteringHome) 1.03f else 0.97f)
                    enter togetherWith exit
                }
            },
            label = "stageScreen",
        ) { screen ->
            when (screen) {
                Screen.Home -> HomeScreen(vm)
                Screen.Setup -> SetupScreen(vm)
                Screen.Lists -> ListsScreen(vm)
                Screen.Game -> GameScreen(vm)
                Screen.Settings -> SettingsScreen(vm)
                Screen.History -> HistoryScreen(vm)
                Screen.Leaderboard -> LeaderboardScreen(vm)
                Screen.Achievements -> AchievementsScreen(vm)
                Screen.ServerSettings -> ServerSettingsScreen(vm)
            }
        }
    }
}
