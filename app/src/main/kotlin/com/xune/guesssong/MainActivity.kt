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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.content.ContextCompat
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
    // 浅色游戏大厅使用深色系统图标，深色答题舞台切回浅色系统图标。
    SideEffect {
        val controller = WindowCompat.getInsetsController((view.context as android.app.Activity).window, view)
        val lightBars = vm.screen == Screen.Home || vm.screen == Screen.Setup || vm.screen == Screen.Leaderboard || vm.screen == Screen.Achievements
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

    BackHandler(enabled = vm.screen != Screen.Home) {
        when (vm.screen) {
            Screen.Game -> vm.askQuit()
            else -> vm.navigate(Screen.Home)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Palette.backgroundBrush)) {
        val reduce = vm.reduceMotion || LocalReduceMotion.current
        AnimatedContent(
            targetState = vm.screen,
            transitionSpec = {
                if (reduce) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 14 }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally(tween(200)) { -it / 22 })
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
            }
        }
    }
}
