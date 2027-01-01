package com.xune.guesssong

import android.app.Application
import com.itos.coui.material3.CouiMaterial3Style
import com.itos.coui.theme.Coui

/**
 * COUI-Kit 要求在任何 Compose UI 创建之前初始化一次，
 * 之后 COUI 组件会自动跟随当前 MaterialTheme 的配色、字体与深浅模式。
 * 策略初始化不可重复，因此只在 Application.onCreate 里调用。
 */
class GuessSongApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { Coui.initialize(defaultStyle = CouiMaterial3Style()) }
    }
}
