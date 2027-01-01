package com.xune.guesssong.ui.themekit

import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.material.GlassBackground
import top.yukonga.miuix.kmp.material.GlassBlend
import top.yukonga.miuix.kmp.material.GlassBlur
import top.yukonga.miuix.kmp.material.GlassEdge
import top.yukonga.miuix.kmp.material.GlassInner
import top.yukonga.miuix.kmp.material.GlassLight
import top.yukonga.miuix.kmp.material.GlassReflect
import top.yukonga.miuix.kmp.material.GlassRefract
import top.yukonga.miuix.kmp.material.GlassStyle

/**
 * 「润泽玻璃」样式 —— 参考成熟液态玻璃项目的参数思路，用 miuix 光学引擎调出来。
 *
 * 决定「润泽感」的三点（对照成熟项目的数据）：
 * 1. 饱和度拉高（> 2.0）：折射后的背景色彩更浓，不显灰
 * 2. 边缘光（rim）：一圈细亮边，是「玻璃有厚度」的关键
 * 3. 反射叠加：边缘用叠加而非朝白色过渡，暗底下才亮得出来
 *
 * miuix 对应参数：
 * - 饱和度 → GlassBlend.saturation
 * - 边缘 → GlassEdge(width / thickness)
 * - 边缘亮 → GlassReflect.lighten / strength
 * - 折射率 → GlassRefract.ior
 */
object LiquidGlassStyles {

    /** 标准润泽玻璃：开关、导航栏这类小控件用。 */
    val Regular: GlassStyle = GlassStyle(
        blend = GlassBlend(
            curveA = 0.5f,
            curveB = 1.0f,
            curveC = 0.0f,
            curveD = 1.0f,
            amount = 0.2f,
            saturation = 2.6f,
            brightness = 0.2f,
            darker = 0.0f,
            darkerStart = 0.6f,
            darkerEnd = 0.8f,
        ),
        inner = GlassInner(
            bottom = 0.04f,
            tint = Color(0.94f, 0.94f, 0.94f),
            tintStrength = 1.0f,
            colorWhite = 0.0f,
            colorMix = 1.0f,
            colorPow = 1.0f,
            alpha = 1.0f,
        ),
        edge = GlassEdge(
            width = 60.0f,
            pow = 4.0f,
            thickness = 80.0f,
            reflectOffset = 600.0f,
        ),
        reflect = GlassReflect(lighten = 1.0f, strength = 1.15f),
        light = GlassLight(
            directionX = -0.4f,
            directionY = 0.6f,
            directionZ = -0.8f,
            intensity = 1.4f,
            oppositeIntensity = 0.8f,
            angleRange = 1.4f,
        ),
        refract = GlassRefract(ior = 3.2f),
        background = GlassBackground(
            saturation = 0.0f,
            brightness = 0.0f,
            burn = 0.0f,
            unShade = 0.0f,
        ),
        blur = GlassBlur(small = 36.0f, big = 500.0f),
    )
}

/**
 * 页面级玻璃采样源：SystemPage 在根布局挂 layerBackdrop 后通过它下发给子组件，
 * 子控件（液态开关等）不传 backdrop 时自动取这一个。
 */
val LocalGlassBackdrop = androidx.compose.runtime.staticCompositionLocalOf<top.yukonga.miuix.kmp.blur.Backdrop?> { null }
