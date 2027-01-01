package com.xune.guesssong.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.xune.guesssong.ui.PromptDialog
import kotlinx.coroutines.launch
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.game.Categories
import com.xune.guesssong.ui.PrepStage
import com.xune.guesssong.ui.ToastHost
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.design.rememberStageHaptics
import com.xune.guesssong.ui.kit.LineActionButton
import com.xune.guesssong.ui.kit.LocalShellPadding
import com.xune.guesssong.ui.kit.SharedStageBackdrop
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import com.xune.guesssong.ui.kit.FrostedBand
import top.yukonga.miuix.kmp.basic.Text

/**
 * 玩法选择页 · 母版「字与线」版本。
 *
 * 背景与首页一致（SharedStageBackdrop）；内容限宽 660dp 居中。
 * 玩法/难度用文字与细线；曲库用两列「曲风牌」（深色细底 + 风格几何小标 + 选中左侧薄荷竖条）。
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(vm: GameViewModel) {
    val haptics = rememberStageHaptics()
    var artistInput by remember { mutableStateOf("") }
    val listState = rememberScrollState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var renamingComboId by remember { mutableStateOf<String?>(null) }
    var renamingInitial by remember { mutableStateOf("") }
    var showSaveComboDialog by remember { mutableStateOf(false) }
    val state by vm.gameState.collectAsState()

    val catKeys = remember(vm.categories) {
        listOf(Categories.MIX) + vm.categories.map { it.key } + Categories.CUSTOM
    }
    val catLabels = remember(vm.categories) {
        listOf("全曲库混搭") + vm.categories.map { it.label } + "自定义歌手"
    }

    val backdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize()) {
        val shellStart = LocalShellPadding.current.calculateStartPadding(androidx.compose.ui.platform.LocalLayoutDirection.current)
        val form = com.xune.guesssong.ui.kit.rememberDeviceForm()
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            SharedStageBackdrop()
            Box(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(start = shellStart),
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(listState),
            ) {
                Spacer(Modifier.height(124.dp))
                Column(
                    modifier = Modifier
                        .widthIn(max = form.maxContentWidth)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                    // 1. 玩法
                    SectionLabel("玩法")
                    Column {
                        GameMode.entries.forEachIndexed { idx, mode ->
                            val sel = vm.gameMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .stageClickable(scaleTo = 0.985f) {
                                        haptics.select()
                                        vm.selectGameMode(mode)
                                    }
                                    .padding(vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .align(Alignment.Top)
                                        .padding(top = 9.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (sel) Brand.Mint else Color(0x22FFFFFF)),
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = mode.label,
                                        fontSize = if (sel) 20.sp else 18.sp,
                                        fontWeight = if (sel) FontWeight.Black else FontWeight.Medium,
                                        color = if (sel) Color.White else Color(0x99FFFFFF),
                                    )
                                    Text(
                                        text = mode.hint,
                                        fontSize = 11.sp,
                                        color = Color(0x80FFFFFF),
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                            if (idx < GameMode.entries.size - 1) {
                                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x14FFFFFF)))
                            }
                        }
                    }

                    // 2. 难度
                    SectionLabel("难度")
                    Column {
                        Row(Modifier.fillMaxWidth()) {
                            Difficulty.entries.forEach { diff ->
                                val sel = vm.difficulty == diff
                                Column(
                                    modifier = Modifier.weight(1f)
                                        .stageClickable(scaleTo = 0.96f) {
                                            haptics.select()
                                            vm.selectDifficulty(diff)
                                        }
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = diff.label,
                                        fontSize = 18.sp,
                                        fontWeight = if (sel) FontWeight.Black else FontWeight.Normal,
                                        color = if (sel) Color.White else Color(0x80FFFFFF),
                                    )
                                    Box(
                                        Modifier.width(34.dp).height(2.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (sel) Brand.Mint else Color.Transparent),
                                    )
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x14FFFFFF)))
                        Text(
                            text = vm.difficulty.description,
                            fontSize = 11.sp,
                            color = Brand.MintBright.copy(alpha = 0.85f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    // 3. 曲库：两列曲风牌网格
                    SectionLabel("曲库")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        catKeys.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { key ->
                                    val idx = catKeys.indexOf(key)
                                    CategoryTile(
                                        label = catLabels[idx],
                                        desc = when {
                                            key == Categories.MIX -> "12 个分类轮转"
                                            key == Categories.CUSTOM -> "指定歌手任意混搭"
                                            else -> Categories.descOf(key).ifBlank { "分类曲库" }
                                        },
                                        accent = categoryAccent(key, idx),
                                        selected = vm.selectedCategory == key,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        haptics.select()
                                        vm.selectCategory(key)
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    // 自定义歌手（条件展开）：键盘避让 + 回车添加 + 最多 10 个组合预设（载入/重命名/删除）
                    if (vm.selectedCategory == Categories.CUSTOM) {
                        val bringIntoView = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
                        val addInput: () -> Unit = {
                            if (artistInput.isNotBlank()) {
                                val added = vm.addCustomArtists(artistInput)
                                if (added > 0) artistInput = ""
                            }
                        }

                        LaunchedEffect(vm.selectedCategory) {
                            // 选中自定义歌手时把面板滚到键盘上方可视区
                            scope.launch {
                                kotlinx.coroutines.delay(120)
                                listState.animateScrollTo(listState.maxValue)
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0x14FFFFFF))
                                        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                ) {
                                    if (artistInput.isEmpty()) {
                                        Text("歌手名，多个用逗号分隔", fontSize = 13.sp, color = Color(0x66FFFFFF))
                                    }
                                    BasicTextField(
                                        value = artistInput,
                                        onValueChange = { artistInput = it },
                                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                        cursorBrush = SolidColor(Brand.MintBright),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Done,
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                addInput()
                                                focusManager.clearFocus()
                                            },
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bringIntoViewRequester(bringIntoView)
                                            .onFocusChanged { state ->
                                                if (state.isFocused) {
                                                    scope.launch {
                                                        kotlinx.coroutines.delay(320)
                                                        runCatching { bringIntoView.bringIntoView() }
                                                        runCatching { listState.animateScrollTo(listState.maxValue) }
                                                    }
                                                }
                                            },
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Brand.Mint.copy(alpha = 0.2f))
                                        .stageClickable(scaleTo = 0.94f) { addInput() }
                                        .padding(horizontal = 18.dp, vertical = 12.dp),
                                ) {
                                    Text("添加", color = Brand.MintBright, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (vm.customArtists.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    vm.customArtists.forEach { name ->
                                        Text(
                                            text = "$name  ×",
                                            fontSize = 12.sp,
                                            color = Brand.MintBright,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Brand.Mint.copy(alpha = 0.12f))
                                                .stageClickable(scaleTo = 0.94f) { vm.removeCustomArtist(name) }
                                                .padding(horizontal = 11.dp, vertical = 6.dp),
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "已选 ${vm.customArtists.size} 位歌手（点标签移除）",
                                        fontSize = 11.sp,
                                        color = Color(0x80FFFFFF),
                                    )
                                    Text(
                                        "保存为预设",
                                        fontSize = 12.sp,
                                        color = Brand.MintBright,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Brand.Mint.copy(alpha = 0.12f))
                                            .stageClickable(scaleTo = 0.95f) { showSaveComboDialog = true }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }

                            // 组合预设列表（最多 10 个）：点卡片载入，右侧可重命名/删除
                            val combos = state.combos
                            if (combos.isNotEmpty()) {
                                Text(
                                    "组合预设 ${combos.size}/10（点击载入）",
                                    fontSize = 12.sp,
                                    color = Brand.MintBright.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    combos.forEach { combo ->
                                        val isCurrent = vm.comboName == combo.name && vm.customArtists.toSet() == combo.artists.toSet()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isCurrent) Brand.Mint.copy(alpha = 0.14f) else Color(0x0DFFFFFF))
                                                .stageClickable(scaleTo = 0.985f) { vm.applyCombo(combo) }
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    combo.name,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isCurrent) Brand.MintBright else Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    combo.artists.joinToString("、") + " · ${combo.artists.size} 人",
                                                    fontSize = 11.sp,
                                                    color = Color(0x80FFFFFF),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(top = 3.dp),
                                                )
                                            }
                                            Text(
                                                "改名",
                                                fontSize = 12.sp,
                                                color = Color(0xB3FFFFFF),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .stageClickable(scaleTo = 0.93f) {
                                                        renamingComboId = combo.id
                                                        renamingInitial = combo.name
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                            )
                                            Text(
                                                "×",
                                                fontSize = 17.sp,
                                                color = Color(0x73FFFFFF),
                                                modifier = Modifier
                                                    .stageClickable(scaleTo = 0.9f) { vm.deleteCombo(combo.id) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 错误提示
                    vm.startError?.let { err ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brand.Danger.copy(alpha = 0.10f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(err, fontSize = 12.sp, color = Brand.Danger, modifier = Modifier.weight(1f))
                            Text(
                                "重试",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Brand.MintBright,
                                modifier = Modifier.stageClickable(scaleTo = 0.94f) {
                                    vm.clearStartError(); vm.startRun()
                                }.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    }
                    Spacer(Modifier.height(120.dp))
                }
            }
        }

        // 顶部横向渐进模糊带
        // 顶部全宽横向渐进模糊带（贯通屏幕左右、无圆角外框）
        FrostedBand(
            backdrop = backdrop,
            isTop = true,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
        ) {
            Box(Modifier.fillMaxWidth().padding(start = shellStart), contentAlignment = Alignment.TopCenter) {
            Row(
                modifier = Modifier
                    .widthIn(max = form.maxContentWidth)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x14FFFFFF))
                        .border(1.dp, Color(0x22FFFFFF), CircleShape)
                        .stageClickable(scaleTo = 0.92f) { vm.goBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_left),
                        contentDescription = "返回",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("选择玩法", fontSize = 23.sp, fontWeight = FontWeight.Light, color = Color.White, letterSpacing = 2.sp)
                    Text("选好模式，20 首随机歌曲等你猜", fontSize = 11.sp, color = Color(0xB3FFFFFF), modifier = Modifier.padding(top = 2.dp))
                }
            }
            }
        }

        // 底部全宽横向渐进模糊带 + 居中「开始挑战」
        FrostedBand(
            backdrop = backdrop,
            isTop = false,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = shellStart)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (vm.preparing) {
                    Text("正在备题…", fontSize = 15.sp, color = Brand.WhiteDim)
                } else {
                    LineActionButton(
                        text = "开始挑战",
                        onClick = { vm.startRun() },
                        fontSize = 20,
                    )
                }
            }
        }

        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }

    if (showSaveComboDialog) {
        PromptDialog(
            title = "保存歌手组合",
            initial = vm.comboName.ifBlank {
                val list = vm.customArtists
                if (list.size <= 3) list.joinToString("、") else "${list.firstOrNull() ?: ""} 等 ${list.size} 位歌手"
            },
            placeholder = "组合名称（如：薛氏情歌、华语双J）",
            confirmText = "保存",
            onConfirm = { name ->
                vm.saveCurrentCombo(name)
                showSaveComboDialog = false
            },
            onDismiss = { showSaveComboDialog = false },
        )
    }

    val rid = renamingComboId
    if (rid != null) {
        PromptDialog(
            title = "重命名组合",
            initial = renamingInitial,
            placeholder = "输入新的组合名字",
            confirmText = "保存",
            onConfirm = { name ->
                vm.renameCombo(rid, name)
                if (vm.comboName == renamingInitial) vm.comboName = name.trim()
                renamingComboId = null
            },
            onDismiss = { renamingComboId = null },
        )
    }

    if (vm.preparing) PrepStage(vm.prepText)
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = Brand.MintBright.copy(alpha = 0.85f),
        letterSpacing = 1.5.sp,
        modifier = Modifier.padding(start = 0.dp, top = 4.dp, bottom = 2.dp),
    )
}

/** 曲库专属色点：同一色系内少量冷暖变化，保持克制。 */
private fun categoryAccent(key: String, idx: Int): Color = when {
    key == Categories.MIX -> Brand.MintBright
    key == Categories.CUSTOM -> Brand.Gold
    key.contains("yue") -> Color(0xFF8FE3FF)
    key.contains("west") -> Color(0xFFB5B8FF)
    key.contains("jpop") -> Color(0xFFFFAFC4)
    key.contains("kpop") -> Color(0xFFD0A8FF)
    key.contains("rock") -> Color(0xFFFF9B7A)
    key.contains("folk") -> Color(0xFFC6E28F)
    else -> Brand.Mint
}

/**
 * 曲风牌：深色细底 + 左侧色点/小图标 + 曲名与简介。
 * 选中时左侧出现一道 2dp 薄荷竖条，背景微微点亮，字变亮。
 */
@Composable
private fun CategoryTile(
    label: String,
    desc: String,
    accent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Brand.Mint.copy(alpha = 0.11f) else Color(0x0FFFFFFF))
            .border(
                1.dp,
                if (selected) Brand.Mint.copy(alpha = 0.45f) else Color(0x16FFFFFF),
                RoundedCornerShape(14.dp),
            )
            .stageClickable(scaleTo = 0.975f, onClick = onClick),
    ) {
        // 左侧选中竖条
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(vertical = 12.dp)
                    .width(3.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brand.MintBright),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(8.dp).clip(CircleShape)
                    .background(if (selected) accent else accent.copy(alpha = 0.55f)),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                    color = if (selected) Color.White else Color(0xD9FFFFFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = desc,
                    fontSize = 10.sp,
                    color = if (selected) Brand.MintBright.copy(alpha = 0.85f) else Color(0x80FFFFFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
