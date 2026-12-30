# 听歌猜歌名 · 动效资源包

与高清资源包（ting-ge-cai-ge-ming-assets-hd）配套：高清包负责静态素材，
本包负责「动起来」——Lottie 动画、Compose 组件代码、分层素材、音效、设计令牌。
风格统一薄荷绿 #1AC3A6 / 深青 #095F6C / 金色奖励 / 粉色答错。

## 包结构

| 目录 | 内容 |
|---|---|
| 01_lottie | 10 个 Lottie JSON 动画（形状图层+关键帧，无外部图片引用） |
| 02_compose | 12 个 Kotlin Compose 组件 + 主题/动效令牌 + 依赖片段 |
| 03_layered_assets | 16 张分层素材（徽章三层×2、视差背景三层×2、角色表情贴片×4） |
| 04_sounds | 8 个程序合成音效（WAV + OGG 双格式） |
| 05_tokens | design-tokens.json 设计令牌 + index.json 全包索引 |
| preview | 4 个 GIF 动效预览 + 总览联系表 contact-sheet.png |

## Lottie 清单与用法

| 文件 | 场景 | 播放 |
|---|---|---|
| lottie_01_correct_crown_stars | 答对揭晓 | 一次 |
| lottie_02_wrong_shake_cross | 答错反馈 | 一次 |
| lottie_03_streak_flame | 连对火焰 | 循环 |
| lottie_04_score_float_star | 加分飘字配套 | 一次 |
| lottie_05_achievement_stamp | 成就解锁 | 一次 |
| lottie_06_loading_notes | 备歌加载 | 循环 |
| lottie_07_waveform_bars | 声波律动占位 | 循环 |
| lottie_08_vinyl_rotate_glow | 唱片旋转光晕 | 循环 |
| lottie_09_daily_checkin_flame | 每日打卡成功 | 一次 |
| lottie_10_favorite_heart_burst | 收藏爱心 | 一次 |

Compose 用法见 02_compose/README_COMPOSE.md。原生 View 用法：
`LottieAnimationView` 设置 `app:lottie_fileName="lottie/lottie_01_correct_crown_stars.json"`，
文件放 `assets/lottie/`，依赖 `com.airbnb.android:lottie:6.6.0`。

## Compose 组件

MusicQuizTheme（令牌）、MotionSpec（动效令牌）、GameButton、OptionCard（五态+翻牌）、
VinylPlayer、CountdownRing、WaveformBars、StreakFlame、ScoreFloatText、
ConfettiStars、AchievementStamp、ParallaxBackground。详见 02_compose/README_COMPOSE.md。

## 分层素材说明

- 徽章三层（badge_layer_01/02 的 base/icon/glow）：代码绘制 1024px 透明 PNG，
  叠放顺序 glow（旋转）→ base → icon，解锁时 glow 旋转+整体弹跳。
- 视差背景（parallax_01 天空城市 / parallax_02 演唱会，各 far/mid/front 三层）：
  代码绘制 1536×1024，配 ParallaxBackground 组件三层不同速度漂移。
- 角色表情贴片（expression_01~04）：从高清包角色图裁切的表情区域 768px，
  是贴片素材（原底非透明），适合做头像/状态卡，不适合直接叠加换脸。

## 音效清单

程序合成（正弦/三角波+包络，44.1kHz 16bit 单声道，峰值归一化 0.85 防爆音）：
sound_01_click 点击、02_correct 答对、03_wrong 答错、04_streak_up 连对升调、
05_countdown_tick 倒计时滴答、06_settlement_fanfare 结算欢呼、
07_card_flip 翻牌、08_favorite_sparkle 收藏闪光。WAV 与 OGG 内容相同，
安卓工程推荐用 OGG（放 res/raw）。

## 与高清包如何配套

- 静态图（角色/图标/徽章/背景/按钮底图）用高清包，本包只补动效层，不重复。
- 颜色/圆角/动效令牌三处同源：05_tokens/design-tokens.json、
  02_compose/MusicQuizTheme.kt、高清包 android-ready 的 colors.xml。
- 推荐组合：答题页 = VinylPlayer + CountdownRing + WaveformBars + OptionCard；
  答对 = lottie_01 + ConfettiStars + sound_02；答错 = lottie_02 + sound_03；
  结算 = AchievementStamp + sound_06；首页 = ParallaxBackground + GameButton。

## 性能与无障碍

- Lottie 均为矢量形状，无图片资源，单文件几 KB，可放心多处复用。
- 粒子/视差/火焰循环动画在低端机可降级：ConfettiStars 减 particleCount、
  ParallaxBackground driftDp=0。
- 减弱动效设置：系统「移除动画」开启或应用内开关关闭时，
  循环动画停在首帧、翻牌改为直接显示、飘字改为静态显示，
  保证信息不依赖动画传达（对错同时有图标+文字+颜色）。
