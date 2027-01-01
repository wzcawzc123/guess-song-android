# 弦音 · Android 版

「弦音」（原「听歌猜歌名」，英文标识 XianYin）—— 听旋律猜歌名、猜歌手、猜年代的 Android 音乐游戏，作者：**是你吗薰儿**。

- 曲目元数据、完整音源与歌词来自自建网关 `guess-song-gateway`（默认端口 9101，网易云优先、QQ 音乐兜底）。
- 网关无可用完整音源时，自动回落 iTunes / Deezer 公开 30 秒试听。
- 玩法、计分与出题规则移植自 Web 版 `guess-song-game`（MIT 开源）。

## 特色（v2.0.0）

- **全新「字与线」视觉体系**：夜色深底 + 薄荷强调色（金色仅用于分数/积分）、全站共享动态背景、顶部与底部 Eta 同款横向渐进磨砂模糊带、薄雾分组块（MistGroup）替代满屏细线、按压态胶囊遮罩反馈。
- **统一黑胶舞台**：首页大黑胶与唱臂、备题过渡画面、答题黑胶与揭晓页「封面内嵌随盘旋转」黑胶统一令牌绘制；揭晓页实时高亮歌词、±5s 快进快退与进度条拖动、「完整版」一键跳转网易云播放页。
- **玩法与曲库**：猜歌名 / 猜歌手 / 猜年代，简单/普通/困难三档；全曲库混搭 + 12 个内置分类 + 自定义歌手（标签输入、回车即添加、歌手组合预设保存/改名/载入）；每日挑战、无尽模式、闯关模式。
- **错题本与收藏**：薄雾卡片列表、薄荷圆钮试听、深色细线进度条拖动 seek、跳转音乐 App、复习局答对自动移出错题本。
- **个性化与成就**：积分等级、排行榜（前三奖牌徽章）、成就印章、战绩历史（重置已出歌曲移至右上角并带二次确认）。
- **全尺寸自适应**：手机竖屏、横屏双栏、平板大横竖屏（600dp+ 宽度断点）布局适配；新应用图标「薄荷音符问号」（自适应 + 单色主题图标）。
- **开启 R8 代码与资源压缩**：正式包体积大幅缩减，并启用 Kotlinx Serialization 完整 keep 规则。

## 构建与版本

- 版本号单一源头：根目录 `version.properties`（`versionCode` / `versionName`）。
- Debug：`./gradlew :app:assembleDebug`（包名后缀 `.debug`，版本名后缀 `-debug`）。
- Release：`./gradlew :app:assembleRelease`（开启 R8 minify + shrinkResources；签名凭据经环境变量或 `local.properties` 的 `GUESS_RELEASE_STORE_FILE` / `GUESS_RELEASE_STORE_PASSWORD` / `GUESS_RELEASE_KEY_ALIAS` / `GUESS_RELEASE_KEY_PASSWORD` 注入）。
- CI：推 `v*` tag 自动执行单元测试 + Lint + Debug 构建，全绿后构建正式签名 APK 并发布 GitHub Release（产物名 `XianYin-v<版本>.apk`）。
- 最低系统要求：Android 14（minSdk 34），targetSdk 37。访问本机回环或局域网网关需授予 `ACCESS_LOCAL_NETWORK`（附近设备）权限。

## 许可

MIT License（见 `LICENSE`）。本仓库为二改版开源客户端，原作者：ting-ge-cai-ge-ming contributors · 二改：是你吗薰儿。
