# 听歌猜歌名 · Android 版

「听歌猜歌名」小游戏的 Android 客户端，使用 **miuix**（`top.yukonga.miuix.kmp`）Compose 组件库构建，作者：**是你吗薰儿**。

- 曲目元数据、完整音源来自自建网关 [`guess-song-gateway`](https://github.com/wzcawzc123/guess-song-gateway)（默认端口 9101）。
- 网关未登录 VIP（或无可用完整音源）时，自动回落到 iTunes / Deezer 的 30 秒公开试听。
- 玩法、计分、等级、出题规则移植自 Web 版 `guess-song-game`。

## 功能

- **首页**：等级/总分/最佳单局/正确率/出歌进度卡片；曲库分类（全曲库混搭 + 网关内置分类 + 自选歌手）；难度选择（简单 12s/100 分、普通 8s/150 分、困难 4s/250 分）；自选歌手标签编辑、组合存档（最多 10 个，可复用/删除）。
- **对局**：每局 10 题；点「播放片段」开始 30 秒倒计时，剩 8 秒自动亮出 4 个选项；片段随题号递减（每 3 题少 1 秒）；重听每次扣 15 分；超时自动判错；揭晓后自动播放高潮片段（完整曲走副歌位置；试听源播 30 秒），可拖动进度、±5 秒、暂停。
- **音源容错**：多音源自动切换；全部失效时可手动重试。
- **结算**：本局得分、答对数、正确率、10 首歌清单与逐题结果；「再来一局 / 返回首页」。
- **战绩**：累计统计、最近 50 局、已出歌曲记录（可重置，重置只清空出歌记录不清分数）。
- **设置**：网关地址预设（本机回环 `http://127.0.0.1:9101`、自动探测的局域网地址如 `http://192.168.x.x:9101`、自定义 http/https 地址）+ API Key 填写 + 连接测试（`/health` + `/categories` 鉴权）；地址自动规范化（补 `http://`、去尾部斜杠/路径）。

## Android 17 注意

targetSdk 37 起，访问本机回环或局域网网关需要 `android.permission.ACCESS_LOCAL_NETWORK`（「附近设备」权限组）。App 在首页首次进入时主动申请一次，设置页测试连接前也会检查；若已拒绝可到系统设置 → 应用 → 权限中重新开启。

## 架构

```
app/src/main/kotlin/com/xune/guesssong/
├── MainActivity.kt          入口 Activity + 页面切换 + 权限申请
├── GameViewModel.kt         全局状态（首页/对局/倒计时/播放/设置）
├── core/                    纯逻辑，可单元测试
│   ├── SongText.kt          歌名归一化、相似度、同曲判定、歌手匹配
│   ├── Scoring.kt           计分、时间奖励、连击、等级、片段递减
│   └── QuestionPlanner.kt   选项生成、副歌/片段定位、混搭配额
├── data/
│   ├── Models.kt            Song / AudioSource / 网关 DTO
│   ├── GatewayClient.kt     网关 HTTP 客户端（429/5xx 退避重试）
│   ├── PreviewClient.kt     iTunes / Deezer 30 秒试听兜底
│   ├── SettingsRepository.kt 地址/Key 存储、地址规范化、局域网探测
│   └── GameStore.kt         战绩、出歌记录、组合、曲库缓存（7 天）
├── game/
│   ├── GameModels.kt        题目、对局、答案结果模型
│   └── GameEngine.kt        曲库载入、选歌、音源解析、判分
├── audio/AudioController.kt MediaPlayer 区间播放（进度/跳转/出错上报）
└── ui/                      miuix Compose 页面（首页/对局/结算/战绩/设置）
```

## 构建

要求：JDK 25、Android SDK Platform 37.2、Gradle 9.9.3（wrapper 自带）。

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Debug 包输出：`app/build/outputs/apk/debug/GuessSong-v<versionName>-debug.apk`（`applicationId` 带 `.debug` 后缀）。

版本号单一源头：根目录 `version.properties`（`versionCode` / `versionName`）。语义三段：小修复升第三位、功能迭代升第二位、大升级升第一位。

Release 签名：可选环境变量 `GUESS_RELEASE_STORE_FILE` / `GUESS_RELEASE_STORE_PASSWORD` / `GUESS_RELEASE_KEY_ALIAS` / `GUESS_RELEASE_KEY_PASSWORD`；未提供时 release 产物不签名。

## 网关

默认基地址 `http://127.0.0.1:9101`，请求带 `X-API-Key`。接口使用：

- `GET /health`
- `GET /categories`
- `GET /tracks?category=…&artist=…&limit=100&offset=0&audio=false`
- `GET /tracks/{id}/sources`
- `GET /artists?search=…`

## CI

`.github/workflows/android.yml`：PR / main 上运行单元测试、Lint、Debug 构建，并上传 Debug APK 产物。
