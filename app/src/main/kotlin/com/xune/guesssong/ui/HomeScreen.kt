package com.xune.guesssong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Stopwatch
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.Screen
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.data.Combo
import com.xune.guesssong.data.PersistedGame
import com.xune.guesssong.game.Categories
import com.xune.guesssong.game.CategoryInfo

@Composable
fun HomeScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val endpoint by vm.settings.endpoint.collectAsState()
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) { vm.refreshHome() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        topBar = {
            SmallTopAppBar(
                title = "听歌猜歌名",
                subtitle = "听片段 · 猜歌名 · 10 题一局",
                actions = {
                    IconButton(onClick = { vm.navigate(Screen.History) }) {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Stopwatch),
                            contentDescription = "战绩",
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = { vm.navigate(Screen.Settings) }) {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Settings),
                            contentDescription = "设置",
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            StatsCard(state)
            Spacer(Modifier.height(12.dp))
            GatewayBanner(vm, endpoint.baseUrl)
            Spacer(Modifier.height(4.dp))
            SmallTitle("曲库分类")
            CategoryGrid(vm)
            if (vm.selectedCategory == Categories.CUSTOM) {
                CustomSection(vm, state)
            }
            SmallTitle("难度")
            DifficultySection(vm)
            Spacer(Modifier.height(18.dp))
            StartSection(vm)
            Spacer(Modifier.height(14.dp))
            Text(
                text = "曲库首次载入后会缓存在本机 7 天；同一首歌不会重复出现，除非在「战绩」里重置出歌记录。",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun StatsCard(state: PersistedGame) {
    val stats = state.stats
    val level = Scoring.levelOf(stats.totalScore)
    val next = Scoring.nextLevel(stats.totalScore)
    Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text("当前等级", style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                Spacer(Modifier.height(2.dp))
                Text(level, style = MiuixTheme.textStyles.title2, color = MiuixTheme.colorScheme.onSurface)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("累计总分", style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                Spacer(Modifier.height(2.dp))
                Text("${stats.totalScore}", style = MiuixTheme.textStyles.title2, color = MiuixTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { Scoring.levelProgress(stats.totalScore) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (next != null) "距离「${next.second}」还差 ${next.first - stats.totalScore} 分" else "已达最高等级，继续刷新纪录吧",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            StatItem("最佳单局", "${stats.bestRun}")
            StatItem("正确率", "${Scoring.accuracy(stats.correct, stats.answered)}%")
            StatItem("已玩局数", "${stats.runs}")
            StatItem("已出歌曲", "${state.seen.size}")
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MiuixTheme.textStyles.headline1, color = MiuixTheme.colorScheme.onSurface)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
private fun GatewayBanner(vm: GameViewModel, baseUrl: String) {
    val status = vm.gatewayStatus
    val reachable = status?.reachable == true
    val dotColor = when {
        status == null -> MiuixTheme.colorScheme.outline
        reachable -> Color(0xFF34A853)
        else -> MiuixTheme.colorScheme.error
    }
    val line = when {
        status == null -> "正在检测网关…"
        reachable -> "网关在线 · v${status.version} · " +
            if (status.cookieConfigured) "VIP 已登录，可播放完整曲" else "VIP 未登录，使用 30 秒试听"
        else -> "未连接：${status.message}"
    }
    Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth(), onClick = { vm.navigate(Screen.Settings) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(baseUrl, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface)
                Text(line, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
            Text("设置 ›", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.primary)
        }
    }
}

private data class CategoryTileInfo(val key: String, val label: String, val desc: String)

@Composable
private fun CategoryGrid(vm: GameViewModel) {
    val tiles = buildList {
        add(CategoryTileInfo(Categories.MIX, "全曲库混搭", "各类曲库按权重混搭"))
        for (info in vm.categories) add(CategoryTileInfo(info.key, info.label, "${info.artists.size} 位歌手"))
        add(CategoryTileInfo(Categories.CUSTOM, "自选歌手", "多名歌手任意混搭"))
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in tiles.chunked(2)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (tile in row) {
                    CategoryTile(
                        tile = tile,
                        selected = vm.selectedCategory == tile.key,
                        modifier = Modifier.weight(1f),
                        onClick = { vm.selectCategory(tile.key) },
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CategoryTile(tile: CategoryTileInfo, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = CardDefaults.defaultColors(
        color = if (selected) MiuixTheme.colorScheme.primaryContainer else MiuixTheme.colorScheme.surfaceContainer,
        contentColor = if (selected) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onSurface,
    )
    Card(insideMargin = AppCardPadding, modifier = modifier, colors = colors, onClick = onClick) {
        Text(
            text = tile.label,
            style = MiuixTheme.textStyles.title4,
            color = if (selected) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tile.desc,
            style = MiuixTheme.textStyles.footnote2,
            color = if (selected) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun CustomSection(vm: GameViewModel, state: PersistedGame) {
    val inputState = rememberTextFieldState()
    val nameState = rememberTextFieldState()

    Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(
            text = "自选歌手",
            style = MiuixTheme.textStyles.title4,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        TextField(
            state = inputState,
            modifier = Modifier.fillMaxWidth(),
            label = "歌手名（多个用顿号或逗号分隔）",
            useLabelAsPlaceholder = true,
            leadingIcon = {
                Icon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Add),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            },
            trailingIcon = {
                TextButton(
                    text = "添加",
                    onClick = {
                        vm.addCustomArtists(inputState.text.toString())
                        inputState.replaceAllText("")
                    },
                )
            },
        )
        Spacer(Modifier.height(8.dp))
        if (vm.customArtists.isEmpty()) {
            Text(
                text = "还没有添加歌手。可输入「周杰伦」「陈奕迅」等，支持中英文。",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        } else {
            for (name in vm.customArtists) {
                key("artist-$name") {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { vm.removeCustomArtist(name) }) {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Close1),
                            contentDescription = "移除 $name",
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        TextField(
            state = nameState,
            modifier = Modifier.fillMaxWidth(),
            label = "组合名称（可选）",
            useLabelAsPlaceholder = true,
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                text = "保存当前组合",
                onClick = {
                    vm.comboName = nameState.text.toString()
                    vm.saveCurrentCombo()
                    nameState.replaceAllText("")
                },
                enabled = vm.customArtists.isNotEmpty(),
            )
        }
    }
    if (state.combos.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
            Text("已存组合（最多 10 个）", style = MiuixTheme.textStyles.title4, color = MiuixTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            for (combo in state.combos) {
                key("combo-${combo.id}") { ComboRow(combo, vm) }
            }
        }
    }
}

@Composable
private fun ComboRow(combo: Combo, vm: GameViewModel) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(combo.name, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface)
            Text(
                text = combo.artists.joinToString("、"),
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 2,
            )
        }
        TextButton(text = "复用", onClick = { vm.applyCombo(combo) })
        IconButton(onClick = { vm.deleteCombo(combo.id) }) {
            Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.Delete),
                contentDescription = "删除组合 ${combo.name}",
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun DifficultySection(vm: GameViewModel) {
    val difficulties = Difficulty.entries
    TabRow(
        tabs = difficulties.map { it.label },
        selectedTabIndex = difficulties.indexOf(vm.difficulty).coerceAtLeast(0),
        onTabSelected = { vm.selectDifficulty(difficulties[it]) },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = "${vm.difficulty.description} · 30 秒倒计时，剩 8 秒自动亮出选项 · 越往后的题目片段越短",
        style = MiuixTheme.textStyles.footnote2,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

@Composable
private fun StartSection(vm: GameViewModel) {
    if (vm.starting) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            InfiniteProgressIndicator(modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text = vm.startStatus.ifEmpty { "正在备题…" },
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    } else {
        Button(
            onClick = { vm.startRun() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColorsPrimary(),
            minHeight = 52.dp,
        ) {
            Text(
                text = "开始闯关",
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                textAlign = TextAlign.Center,
                style = MiuixTheme.textStyles.title4,
                color = MiuixTheme.colorScheme.onPrimary,
            )
        }
    }
    vm.startError?.let { error ->
        Spacer(Modifier.height(8.dp))
        Text(
            text = error,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.error,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
