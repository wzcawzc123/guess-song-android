package com.xune.guesssong

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.xune.guesssong.ui.GameScreen
import com.xune.guesssong.ui.GuessSongTheme
import com.xune.guesssong.ui.HistoryScreen
import com.xune.guesssong.ui.HomeScreen
import com.xune.guesssong.ui.SettingsScreen
import top.yukonga.miuix.kmp.theme.MiuixTheme

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GuessSongTheme {
                GuessSongApp(vm)
            }
        }
    }
}

@Composable
private fun GuessSongApp(vm: GameViewModel) {
    val context = LocalContext.current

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
            Screen.Game -> vm.quitRun()
            else -> vm.navigate(Screen.Home)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface)) {
        when (vm.screen) {
            Screen.Home -> HomeScreen(vm)
            Screen.Game -> GameScreen(vm)
            Screen.Settings -> SettingsScreen(vm)
            Screen.History -> HistoryScreen(vm)
        }
    }
}
