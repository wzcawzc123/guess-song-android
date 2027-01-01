package com.xune.guesssong.ui.themekit

import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 卡片表面色层级（踩过的坑）：
 * 莫奈浅色下 `background` 与 `surfaceContainer` 亮度几乎相同，直接用它做卡片
 * 会出现「卡片看不见、只剩悬浮的按钮」。所以统一改用能拉开层级的槽位：
 *
 * - 页面底：`background`
 * - 普通卡片：`surfaceContainerHigh`（浅色更亮、深色为抬升灰）
 * - 强调/主操作：`primaryContainer`
 *
 * 配合 [CardStroke] 的细描边，在极浅色下也能看见边界。
 */
@Composable
fun cardSurface(): androidx.compose.ui.graphics.Color = MiuixTheme.colorScheme.surfaceContainerHigh

/** 卡片描边色：浅色下用极淡的 outline，深色下用 dividerLine。 */
@Composable
fun cardStroke(): androidx.compose.ui.graphics.Color = MiuixTheme.colorScheme.dividerLine
