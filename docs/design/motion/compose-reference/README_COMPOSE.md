# Compose 组件代码包

包名 `com.tinggecaiming.ui`，把本目录的 `.kt` 文件拷进工程
`app/src/main/java/com/tinggecaiming/ui/` 即可。依赖见
`build.gradle.kts.snippet`（Compose BOM + Material3 + lottie-compose）。

## 组件清单

| 文件 | 组件 | 用途 |
|---|---|---|
| MusicQuizTheme.kt | MusicQuizTheme / MusicQuizColors / MusicQuizRadius | 颜色、字体、圆角令牌（与 design-tokens.json 同源） |
| MotionSpec.kt | MotionSpec | 统一时长/曲线/弹簧令牌，全项目只从这里取 |
| GameButton.kt | GameButton | 渐变胶囊按钮，按下缩放+涟漪，三种样式 |
| OptionCard.kt | OptionCard + OptionState | 选项卡五态（遮挡/显示/答对/答错/排除）+翻牌动画 |
| VinylPlayer.kt | VinylPlayer | 黑胶旋转、封面中心、暂停缓停 |
| CountdownRing.kt | CountdownRing | 环形倒计时，剩 8 秒橙、剩 5 秒红脉冲 |
| WaveformBars.kt | WaveformBars | 声波律动条，可接真实振幅列表 |
| StreakFlame.kt | StreakFlame | 连对火焰+×N，连对越长越大越快 |
| ScoreFloatText.kt | ScoreFloatText | 加分飘字上浮淡出 |
| ConfettiStars.kt | ConfettiStars | 星星粒子爆开（答对/结算） |
| AchievementStamp.kt | AchievementStamp | 成就印章砸下+光芒旋转 |
| ParallaxBackground.kt | ParallaxBackground | 背景视差三层漂移（配 03_layered_assets 分层图） |

每个组件带 `@Preview`，在 Android Studio 里可直接看效果。

## 最小接入示例

```kotlin
setContent {
    MusicQuizTheme {
        Column {
            Box(contentAlignment = Alignment.Center) {
                VinylPlayer(isPlaying = playing, cover = coverBitmap)
                CountdownRing(secondsLeft = secondsLeft)
            }
            WaveformBars(amplitudes = amplitudes, progress = progress)
            OptionCard("A", "夜空中最亮的星", OptionState.Masked, onClick = {})
            GameButton("开始挑战", onClick = { startGame() })
        }
    }
}
```

## Lottie 播放示例（Compose）

把 `01_lottie/*.json` 放到 `app/src/main/assets/lottie/`：

```kotlin
val composition by rememberLottieComposition(
    LottieCompositionSpec.Asset("lottie/lottie_01_correct_crown_stars.json")
)
val progress by animateLottieCompositionAsState(composition, iterations = 1)
LottieAnimation(composition, { progress }, Modifier.size(220.dp))
```

循环类（火焰、声波、唱片、加载）把 `iterations` 设为 `LottieConstants.IterateForever`。

## 说明

- 本包代码未在真机/Android Studio 中编译验证（生成环境无 Android SDK 工程），
  已做静态检查：括号配平、import 与使用对应、无明显未定义符号。
  首次接入如遇版本差异（如 ripple API），按 Studio 提示微调即可。
- 减弱动效：在设置里提供开关，关闭时 ConfettiStars 传 particleCount=0、
  ParallaxBackground 传 driftDp=0、Lottie 只显示首帧。
