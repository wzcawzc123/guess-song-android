package com.xune.guesssong.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.BattleSession
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.game.Categories
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.ConfirmDialog
import com.xune.guesssong.ui.kit.CountdownOverlay
import com.xune.guesssong.ui.kit.LineActionButton
import com.xune.guesssong.ui.kit.LyricQuizStage
import com.xune.guesssong.ui.kit.MistGroup
import com.xune.guesssong.ui.kit.MistSegmented
import com.xune.guesssong.ui.kit.SubSectionLabel
import com.xune.guesssong.ui.kit.VinylDisc
import com.xune.guesssong.ui.kit.FrostedBand
import com.xune.guesssong.ui.kit.SharedStageBackdrop
import com.xune.guesssong.ui.kit.CollapsibleCategoryPicker
import com.xune.guesssong.ui.kit.defaultCategoryOptions
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.ceil

@Composable
private fun decodeAvatar(b64: String): androidx.compose.ui.graphics.ImageBitmap? {
    if (b64.isBlank()) return null
    return remember(b64) {
        runCatching {
            val raw = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(raw, 0, raw.size)?.asImageBitmap()
        }.getOrNull()
    }
}

@Composable
private fun AvatarBadge(b64: String, name: String, sizeDp: Int = 38) {
    val bmp = decodeAvatar(b64)
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Brand.Mint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(bitmap = bmp, contentDescription = name, modifier = Modifier.size(sizeDp.dp).clip(CircleShape))
        } else {
            Text(name.take(1), color = Brand.MintBright, fontSize = (sizeDp * 0.42).toInt().sp, fontWeight = FontWeight.Medium)
        }
    }
}

private fun catLabelOf(key: String): String = when (key) {
    "mix" -> "全曲库混搭"
    "custom" -> "自定义歌手"
    else -> Categories.FALLBACK.firstOrNull { it.key == key }?.label ?: key
}



@Composable
fun BattleScreen(vm: GameViewModel, battle: BattleSession, onExit: () -> Unit) {
    val s = battle.state
    var confirmLeave by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    val backdrop = rememberLayerBackdrop()
    val inRoom = battle.code.isNotEmpty()
    var entryMode by remember { mutableStateOf(GameMode.TITLE) }
    var entryCategory by remember { mutableStateOf(Categories.MIX) }
    var entryRounds by remember { mutableStateOf(10) }
    var entryArtistsText by remember { mutableStateOf("") }
    // 逐级返回：结算成绩单 -> 等待大厅 -> 建房/加入页（确认退房） -> 首页
    val handleBack: () -> Unit = back@{
        if (battle.code.isEmpty()) { onExit(); return@back }
        val curPhase = battle.state?.phase
        if (curPhase == "finished" && !battle.inWaitingRoom) {
            battle.backToLobby()
        } else {
            confirmLeave = true
        }
    }
    BackHandler(enabled = true) { handleBack() }

    Box(Modifier.fillMaxSize().edgeSwipeToExit { handleBack() }) {
        // 背景 + 内容统一放进磨砂采样层：顶栏磨砂模糊能看到下方滑过的内容
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            SharedStageBackdrop()
            Box(Modifier.fillMaxSize()) {
                when {
                    battle.code.isEmpty() -> BattleEntryView(
                        vm = vm,
                        battle = battle,
                        selectedMode = entryMode, onModeChange = { entryMode = it },
                        categoryKey = entryCategory, onCategoryChange = { entryCategory = it },
                        rounds = entryRounds, onRoundsChange = { entryRounds = it },
                        customArtistsText = entryArtistsText, onCustomArtistsChange = { entryArtistsText = it },
                    )
                    s == null || s.phase == "lobby" || s.phase == "uploading" || (s.phase == "finished" && battle.inWaitingRoom) -> BattleRoomLobby(vm, battle)
                    s.phase == "finished" -> BattleFinishedView(vm, battle)
                    else -> BattlePlayView(battle)
                }
            }
        }

        // 顶部全宽横向渐进模糊带（FrostedBand 统一令牌，与排行榜/我的页一致）
        FrostedBand(
            backdrop = backdrop,
            isTop = true,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x14FFFFFF))
                        .stageClickable(scaleTo = 0.92f) { handleBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_arrow_left),
                        contentDescription = "返回",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("双机对战", fontSize = 22.sp, fontWeight = FontWeight.Light, color = Color.White, letterSpacing = 2.sp)
                    Text(
                        when {
                            battle.code.isEmpty() -> "局域网 1v1 抢答"
                            s?.phase == "lobby" || s?.phase == "uploading" || (s?.phase == "finished" && battle.inWaitingRoom) -> "房间 ${battle.code} · 准备大厅"
                            s?.phase == "finished" -> "房间 ${battle.code} · 本局结算"
                            else -> "房间 ${battle.code} · 第 ${(s?.round ?: 0) + 1} / ${s?.totalRounds ?: 10} 题"
                        },
                        fontSize = 11.sp,
                        color = Brand.MintBright.copy(alpha = 0.85f),
                    )
                }
                if (!inRoom) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x14FFFFFF))
                            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(50))
                            .stageClickable(scaleTo = 0.94f) { showJoinDialog = true }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text("加入房间", color = Brand.MintBright, fontSize = 12.sp)
                    }
                }
                if (battle.code.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x14FFFFFF))
                            .stageClickable(scaleTo = 0.94f) { confirmLeave = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            if (battle.side == "host") "解散房间" else "退出房间",
                            color = Brand.Danger.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        if (!inRoom) {
            FrostedBand(
                backdrop = backdrop,
                isTop = false,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (battle.loading) {
                        Text("正在创建房间…", fontSize = 15.sp, color = Brand.WhiteDim)
                    } else {
                        LineActionButton(
                            text = "创建房间",
                            onClick = {
                                val artists = entryArtistsText.split(',', '，', '、').map { it.trim() }.filter { it.isNotEmpty() }
                                battle.createRoom(entryMode, entryCategory, entryRounds, artists)
                            },
                            fontSize = 20,
                        )
                    }
                }
            }
        }

        // 结算成绩单：底部固定「返回等待房间」（与其他三处同一磨砂底栏 + LineActionButton）
        if (inRoom && s != null && s.phase == "finished" && !battle.inWaitingRoom) {
            FrostedBand(
                backdrop = backdrop,
                isTop = false,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LineActionButton(text = "返回等待房间", onClick = { battle.backToLobby() }, fontSize = 20)
                }
            }
        }

        // 准备大厅：底部「开始对战」与选玩法/建房完全统一的磨砂底栏 + LineActionButton
        val inLobbyView = inRoom && s != null &&
            (s.phase == "lobby" || s.phase == "uploading" || (s.phase == "finished" && battle.inWaitingRoom))
        if (inLobbyView) {
            val st = s ?: return@Box
            val isHost = battle.side == "host"
            val bothReady = (st.inLobby["host"] ?: true) && (st.inLobby["guest"] ?: true) &&
                st.players.guest.joined && (st.phase == "lobby" || st.phase == "uploading")
            FrostedBand(
                backdrop = backdrop,
                isTop = false,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    when {
                        st.phase == "uploading" -> {
                            Text("正在备题…", fontSize = 15.sp, color = Brand.WhiteDim)
                            Text(stRunText(battle.statusText), fontSize = 11.sp, color = Color(0x80FFFFFF))
                        }
                        isHost && bothReady -> {
                            LineActionButton(text = "开始对战", onClick = { battle.startAsHost() }, fontSize = 20)
                        }
                        isHost -> {
                            Text(
                                if (st.players.guest.joined) "等待对手返回" else "等待对手加入",
                                fontSize = 15.sp,
                                color = Brand.WhiteDim,
                            )
                        }
                        else -> {
                            Text("等待房主开局", fontSize = 15.sp, color = Brand.WhiteDim)
                        }
                    }
                }
            }
        }

        val notice = battle.notice
        if (notice != null) {
            ToastHost(notice) { battle.clearNotice() }
        }

        if (s != null && s.phase == "countdown") {
            val n = ceil(battle.remainMs / 1000.0).toInt()
            if (n in 1..3) CountdownOverlay(number = n)
        }

        if (showJoinDialog) {
            JoinRoomDialog(
                loading = battle.loading,
                onJoin = { codeText ->
                    showJoinDialog = false
                    battle.joinRoom(codeText)
                },
                onDismiss = { showJoinDialog = false },
            )
        }

        if (confirmLeave) {
            val isHost = battle.side == "host"
            ConfirmDialog(
                title = if (isHost) "退出并解散房间？" else "退出当前房间？",
                message = if (isHost) "你是房主，退出后本房间会解散，双方都将回到创建/加入页面。若想保留房间换玩法，可在结算页点「返回等待房间」。" else "退出后房主将收到空位通知，可以继续等待其他对手。",
                confirmText = if (isHost) "解散退出" else "退出房间",
                dismissText = "取消",
                danger = true,
                onConfirm = {
                    confirmLeave = false
                    battle.leave()
                },
                onDismiss = { confirmLeave = false },
            )
        }
    }
}

@Composable
private fun BattleEntryView(
    vm: GameViewModel,
    battle: BattleSession,
    selectedMode: GameMode,
    onModeChange: (GameMode) -> Unit,
    categoryKey: String,
    onCategoryChange: (String) -> Unit,
    rounds: Int,
    onRoundsChange: (Int) -> Unit,
    customArtistsText: String,
    onCustomArtistsChange: (String) -> Unit,
) {
    val catOptions = remember { defaultCategoryOptions() }
    val isCustom = categoryKey == Categories.CUSTOM
    val scrollState = rememberScrollState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val bringIntoView = remember { BringIntoViewRequester() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    LaunchedEffect(isCustom) {
        if (isCustom) {
            kotlinx.coroutines.delay(180)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(124.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
        // 与单机选玩法页完全一致的「玩法」列表（同一共享组件）
        com.xune.guesssong.ui.kit.ChoiceSectionLabel("玩法")
        com.xune.guesssong.ui.kit.GameModeChoiceList(
            selectedMode = selectedMode,
            onSelect = { onModeChange(it) },
        )

        // 题数：与单机「难度」同一款下划线横排选择
        com.xune.guesssong.ui.kit.ChoiceSectionLabel("题数")
        Column {
            com.xune.guesssong.ui.kit.UnderlineChoiceRow(
                labels = listOf("10 题", "20 题"),
                selectedIndex = if (rounds == 20) 1 else 0,
                onSelect = { idx -> onRoundsChange(if (idx == 1) 20 else 10) },
            )
            Text(
                text = "$rounds 题 · 每题 20 秒，答得越快分越高",
                fontSize = 11.sp,
                color = Brand.MintBright.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        // 曲库：与单机共用 CollapsibleCategoryPicker
        com.xune.guesssong.ui.kit.ChoiceSectionLabel("曲库")
        CollapsibleCategoryPicker(
            options = catOptions,
            selectedKey = categoryKey,
            onSelect = { onCategoryChange(it) },
        )
        if (isCustom) {
            BasicTextField(
                value = customArtistsText,
                onValueChange = { onCustomArtistsChange(it) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                textStyle = TextStyle(fontSize = 14.sp, color = Color.White),
                cursorBrush = SolidColor(Brand.MintBright),
                modifier = Modifier.fillMaxWidth()
                    .bringIntoViewRequester(bringIntoView)
                    .onFocusChanged { st ->
                        if (st.isFocused) {
                            scope.launch {
                                kotlinx.coroutines.delay(320)
                                runCatching { bringIntoView.bringIntoView() }
                                runCatching { scrollState.animateScrollTo(scrollState.maxValue) }
                            }
                        }
                    }
                    .background(Color(0x0AFFFFFF), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (customArtistsText.isEmpty()) Text("歌手名，多个用逗号分隔", fontSize = 13.sp, color = Color(0x66FFFFFF))
                        inner()
                    }
                },
            )
        }

        }
        Spacer(Modifier.height(120.dp))
    }
}

@Composable
private fun JoinRoomDialog(
    loading: Boolean,
    onJoin: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var codeText by remember { mutableStateOf("") }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .imePadding()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xF2141B1E))
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(24.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("加入房间", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color.White)
            Text("输入房主告诉你的 4 位房号，进入同一房间对战", fontSize = 12.sp, color = Color(0x99FFFFFF))
            BasicTextField(
                value = codeText,
                onValueChange = { v -> codeText = v.filter { it.isDigit() }.take(4) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (codeText.length == 4 && !loading) onJoin(codeText)
                }),
                textStyle = TextStyle(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                    letterSpacing = 12.sp,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(Brand.MintBright),
                modifier = Modifier.fillMaxWidth().height(64.dp),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(Color(0x10FFFFFF), RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (codeText.isEmpty()) {
                            Text("输入 4 位房号", color = Color(0x55FFFFFF), fontSize = 15.sp, letterSpacing = 2.sp)
                        }
                        inner()
                    }
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x14FFFFFF))
                        .stageClickable(scaleTo = 0.97f) { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("取消", color = Color.White, fontSize = 14.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (codeText.length == 4 && !loading) Brand.Mint else Brand.Mint.copy(alpha = 0.3f))
                        .stageClickable(scaleTo = 0.97f) {
                            if (codeText.length == 4 && !loading) onJoin(codeText)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (loading) "加入中…" else "加入",
                        color = if (codeText.length == 4 && !loading) Color(0xFF06201A) else Color(0xAAFFFFFF),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

private fun stRunText(t: String): String = t.ifBlank { "房主正在准备对战题目" }

@Composable
private fun BattleRoomLobby(vm: GameViewModel, battle: BattleSession) {
    val s = battle.state ?: return
    val isHost = battle.side == "host"
    var showKickConfirm by remember { mutableStateOf(false) }
    var modeIdx by remember(s.mode) { mutableStateOf(GameMode.entries.indexOfFirst { it.key == s.mode }.coerceAtLeast(0)) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(124.dp))
        Text("房间号（告诉对方这 4 个数字）", color = Brand.WhiteDim, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text(battle.code, color = Color.White, fontSize = 50.sp, fontWeight = FontWeight.Light, letterSpacing = 12.sp, modifier = Modifier.padding(start = 12.dp))
        Spacer(Modifier.height(16.dp))

        MistGroup {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(s.players.host.avatar, s.players.host.name, 38)
                Spacer(Modifier.width(12.dp))
                Text(s.players.host.name, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text("房主", color = Brand.MintBright, fontSize = 12.sp)
            }
            Box(Modifier.fillMaxWidth().padding(start = 68.dp).height(0.5.dp).background(Color(0x0DFFFFFF)))
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(s.players.guest.avatar, s.players.guest.name, 38)
                Spacer(Modifier.width(12.dp))
                Text(
                    if (s.players.guest.joined) s.players.guest.name else "等待对手加入…",
                    color = if (s.players.guest.joined) Color.White else Brand.WhiteDim,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f),
                )
                if (s.players.guest.joined) {
                    Text(if (isHost) "移出" else "挑战者", color = if (isHost) Brand.Danger else Brand.MintBright, fontSize = 12.sp,
                        modifier = if (isHost) Modifier.stageClickable { showKickConfirm = true }.padding(4.dp) else Modifier)
                } else {
                    Text("空位", color = Brand.WhiteDim, fontSize = 12.sp)
                }
            }
        }

        // 表情静音开关（放在房间里，只影响接收；自己仍可发）
        val muted by battle.muteOpponentReactions.collectAsState()
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("接收对手表情", color = Brand.WhiteDim, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(
                if (muted) "已关闭" else "已开启",
                color = if (muted) Brand.WhiteDim else Brand.MintBright,
                fontSize = 12.sp,
                modifier = Modifier.stageClickable { battle.setMuteReactions(!muted) }.padding(6.dp),
            )
        }

        val hostInLobby = s.inLobby["host"] ?: true
        val guestInLobby = s.inLobby["guest"] ?: true
        val bothInLobby = hostInLobby && guestInLobby && s.players.guest.joined && (s.phase == "lobby" || s.phase == "uploading")

        // 当前已选配置总览（固定在头像卡片下方，三种状态一致可见）
        Spacer(Modifier.height(18.dp))
        Text(
            text = "${GameMode.from(s.mode).label} · ${catLabelOf(s.categoryKey)} · ${s.rounds} 题",
            color = Brand.MintBright,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (s.categoryKey == Categories.CUSTOM && s.artists.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = s.artists.joinToString("、"),
                color = Color(0x99FFFFFF),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(0.6.dp).background(Color(0x14FFFFFF)))

        Spacer(Modifier.height(20.dp))
        if (s.phase != "uploading") {
            if (!s.players.guest.joined) {
                Text("等待对手加入房间…", color = Color(0xB3FFFFFF), fontSize = 12.sp)
            } else if (!bothInLobby) {
                Text("等待对手返回等待房间…（双方都返回后才能开始新一局）", color = Color(0xB3FFFFFF), fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(14.dp))
        }

        if (isHost && bothInLobby) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                com.xune.guesssong.ui.kit.ChoiceSectionLabel("玩法")
                com.xune.guesssong.ui.kit.GameModeChoiceList(
                    selectedMode = GameMode.from(s.mode),
                    onSelect = { m -> battle.updateRoomConfig(m, s.categoryKey, s.rounds, s.artists) },
                )
                com.xune.guesssong.ui.kit.ChoiceSectionLabel("题数")
                com.xune.guesssong.ui.kit.UnderlineChoiceRow(
                    labels = listOf("10 题", "20 题"),
                    selectedIndex = if (s.rounds == 20) 1 else 0,
                    onSelect = { idx ->
                        battle.updateRoomConfig(GameMode.from(s.mode), s.categoryKey, if (idx == 1) 20 else 10, s.artists)
                    },
                )
                com.xune.guesssong.ui.kit.ChoiceSectionLabel("曲库")
                CollapsibleCategoryPicker(
                    options = defaultCategoryOptions(),
                    selectedKey = s.categoryKey,
                    onSelect = { key -> battle.updateRoomConfig(GameMode.from(s.mode), key, s.rounds, s.artists) },
                )
            }
        }

        Spacer(Modifier.height(130.dp))
    }

    if (showKickConfirm) {
        ConfirmDialog(
            title = "移出对手？",
            message = "将「${s.players.guest.name}」移出房间，对方会回到建房/加入页面，你可以继续等其他对手。",
            confirmText = "移出",
            dismissText = "取消",
            danger = true,
            onConfirm = {
                showKickConfirm = false
                battle.kickOpponent()
            },
            onDismiss = { showKickConfirm = false },
        )
    }
}

@Composable
private fun BattlePlayView(battle: BattleSession) {
    val s = battle.state ?: return
    val mySide = battle.side ?: "host"
    val oppSide = if (mySide == "host") "guest" else "host"
    val myPlayer = if (mySide == "host") s.players.host else s.players.guest
    val oppPlayer = if (mySide == "host") s.players.guest else s.players.host
    val q = s.questions.getOrNull(s.round) ?: return

    // 表情飞行锚点（头像中心、黑胶中心）
    var myAvatarPos by remember { mutableStateOf(Offset.Zero) }
    var oppAvatarPos by remember { mutableStateOf(Offset.Zero) }
    var vinylPos by remember { mutableStateOf(Offset.Zero) }
    var reactionOpen by remember { mutableStateOf(false) }
    LaunchedEffect(s.round) { reactionOpen = false }

    // 表情命中头像的回弹
    val myHitScale = remember { Animatable(1f) }
    val oppHitScale = remember { Animatable(1f) }
    val myHitTilt = remember { Animatable(0f) }
    val oppHitTilt = remember { Animatable(0f) }
    val hitScope = androidx.compose.runtime.rememberCoroutineScope()

    val isWide = com.xune.guesssong.ui.design.rememberTabletLandscape()

    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(top = 68.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (isWide) {
                // 平板横屏：左「比分 + 黑胶舞台」，右「回合刻度 + 字与线选项」
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 1120.dp)
                        .padding(horizontal = 36.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(0.44f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        BattleScoreHeader(
                            myName = myPlayer.name, myAvatar = myPlayer.avatar, myScore = myPlayer.score,
                            oppName = oppPlayer.name, oppAvatar = oppPlayer.avatar, oppScore = oppPlayer.score,
                            phase = s.phase, remainMs = battle.remainMs,
                            onMyAvatar = { myAvatarPos = it }, myHitScale = myHitScale.value, myHitTilt = myHitTilt.value,
                            onOppAvatar = { oppAvatarPos = it }, oppHitScale = oppHitScale.value, oppHitTilt = oppHitTilt.value,
                        )
                        BattleVinylAndStatus(
                            battle = battle, vinylSize = 168.dp,
                            onVinylPos = { vinylPos = it },
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.56f)
                            .padding(start = 40.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        BattleRoundRuler(
                            total = s.totalRounds, current = s.round,
                            history = battle.roundHistory, mySide = mySide,
                        )
                        Spacer(Modifier.height(18.dp))
                        BattleOptionsFlow(
                            options = q.options, correctIndex = q.correctIndex,
                            phase = s.phase, myChosen = battle.localChosen,
                            rowHeight = 58.dp, onChoose = battle::choose,
                        )
                        ReactionDock(
                            expanded = reactionOpen,
                            onToggle = { reactionOpen = !reactionOpen },
                            left = battle.reactionsLeft,
                            visible = s.phase == "countdown" || s.phase == "playing" || s.phase == "reveal",
                            onSend = { kind -> battle.emitReaction(kind) },
                        )
                    }
                }
            } else {
                // 手机竖屏 / 平板竖屏：一条中轴贯穿，左右对台
                val playScroll = rememberScrollState()
                LaunchedEffect(reactionOpen) {
                    if (reactionOpen) {
                        // 等面板高度动画（240ms）结束再滚到底，确保滚到真实最大偏移
                        kotlinx.coroutines.delay(250)
                        playScroll.animateScrollTo(playScroll.maxValue)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 560.dp)
                        .verticalScroll(playScroll)
                        .padding(horizontal = 22.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BattleScoreHeader(
                        myName = myPlayer.name, myAvatar = myPlayer.avatar, myScore = myPlayer.score,
                        oppName = oppPlayer.name, oppAvatar = oppPlayer.avatar, oppScore = oppPlayer.score,
                        phase = s.phase, remainMs = battle.remainMs,
                        onMyAvatar = { myAvatarPos = it }, myHitScale = myHitScale.value, myHitTilt = myHitTilt.value,
                        onOppAvatar = { oppAvatarPos = it }, oppHitScale = oppHitScale.value, oppHitTilt = oppHitTilt.value,
                    )
                    Spacer(Modifier.height(12.dp))
                    BattleRoundRuler(
                        total = s.totalRounds, current = s.round,
                        history = battle.roundHistory, mySide = mySide,
                    )
                    Spacer(Modifier.height(8.dp))
                    BattleVinylAndStatus(
                        battle = battle, vinylSize = 136.dp,
                        onVinylPos = { vinylPos = it },
                    )
                    Spacer(Modifier.height(14.dp))
                    BattleOptionsFlow(
                        options = q.options, correctIndex = q.correctIndex,
                        phase = s.phase, myChosen = battle.localChosen,
                        rowHeight = 52.dp, onChoose = battle::choose,
                    )
                    Spacer(Modifier.height(4.dp))
                    ReactionDock(
                        expanded = reactionOpen,
                        onToggle = { reactionOpen = !reactionOpen },
                        left = battle.reactionsLeft,
                        visible = s.phase == "countdown" || s.phase == "playing" || s.phase == "reveal",
                        onSend = { kind -> battle.emitReaction(kind) },
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }
        }

        ReactionFlightLayer(
            events = battle.reactionFx,
            myAvatar = myAvatarPos,
            oppAvatar = oppAvatarPos,
            vinylCenter = vinylPos,
            onImpact = { ev ->
                val hitTarget = if (ev.mine) oppHitScale else myHitScale
                val tiltTarget = if (ev.mine) oppHitTilt else myHitTilt
                hitScope.launch {
                    kotlinx.coroutines.coroutineScope {
                        launch {
                            hitTarget.snapTo(1f)
                            hitTarget.animateTo(1.22f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessHigh))
                            hitTarget.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
                        }
                        launch {
                            tiltTarget.snapTo(0f)
                            tiltTarget.animateTo(if (ev.mine) -9f else 9f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessHigh))
                            tiltTarget.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
                        }
                    }
                }
            },
            onDone = battle::consumeReactionFx,
        )
    }
}

/** 对阵头：左我右对手，金色分数（对手 60% 透明度分主客），中间是倒计时数字 */
@Composable
private fun BattleScoreHeader(
    myName: String, myAvatar: String, myScore: Int,
    oppName: String, oppAvatar: String, oppScore: Int,
    phase: String, remainMs: Long,
    onMyAvatar: (Offset) -> Unit, myHitScale: Float, myHitTilt: Float,
    onOppAvatar: (Offset) -> Unit, oppHitScale: Float, oppHitTilt: Float,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .onGloballyPositioned { c ->
                        onMyAvatar(c.positionInRoot() + Offset(c.size.width / 2f, c.size.height / 2f))
                    }
                    .graphicsLayer {
                        scaleX = myHitScale
                        scaleY = myHitScale
                        rotationZ = myHitTilt
                    },
            ) {
                AvatarBadge(myAvatar, myName, 32)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(myName.ifBlank { "我" }, color = Brand.MintBright, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$myScore", color = Brand.Gold, fontSize = 26.sp, fontWeight = FontWeight.Light)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 12.dp)) {
            val sec = ceil(remainMs / 1000.0).toInt().coerceAtLeast(0)
            Text(
                when (phase) {
                    "countdown" -> "准备"
                    "reveal" -> "揭晓"
                    else -> "$sec"
                },
                color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light,
            )
            Text(
                when (phase) {
                    "countdown" -> "即将开始"
                    "reveal" -> "副歌回放"
                    else -> "秒"
                },
                color = Brand.WhiteDim, fontSize = 10.sp,
            )
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
            Column(horizontalAlignment = Alignment.End) {
                Text(oppName, color = Brand.WhiteDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$oppScore", color = Brand.Gold.copy(alpha = 0.6f), fontSize = 26.sp, fontWeight = FontWeight.Light)
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .onGloballyPositioned { c ->
                        onOppAvatar(c.positionInRoot() + Offset(c.size.width / 2f, c.size.height / 2f))
                    }
                    .graphicsLayer {
                        scaleX = oppHitScale
                        scaleY = oppHitScale
                        rotationZ = oppHitTilt
                    },
            ) {
                AvatarBadge(oppAvatar, oppName, 32)
            }
        }
    }
}

/**
 * 回合刻度尺：一条 1px 细横线代表整场对局。
 * 我赢的回合在线上挑一道向上的薄荷刻，对手赢的回合向下压一道暗红刻，当前回合是一道长白刻。
 */
@Composable
private fun BattleRoundRuler(
    total: Int,
    current: Int,
    history: Map<Int, Map<String, com.xune.guesssong.data.BattleSideResult>>,
    mySide: String,
) {
    val oppSide = if (mySide == "host") "guest" else "host"
    val count = total.coerceIn(1, 30)
    Canvas(Modifier.fillMaxWidth().height(32.dp)) {
        val midY = size.height / 2f
        val left = 4.dp.toPx()
        val right = size.width - 4.dp.toPx()
        drawLine(Color(0x1FFFFFFF), Offset(left, midY), Offset(right, midY), strokeWidth = 1.5f)
        val step = if (count > 1) (right - left) / (count - 1) else 0f
        for (i in 0 until count) {
            val x = left + i * step
            when {
                i == current -> {
                    drawLine(Color(0x55FFFFFF), Offset(x, midY - 11.dp.toPx()), Offset(x, midY + 11.dp.toPx()), strokeWidth = 4.dp.toPx())
                    drawLine(Color.White, Offset(x, midY - 11.dp.toPx()), Offset(x, midY + 11.dp.toPx()), strokeWidth = 2.5f)
                }
                history.containsKey(i) -> {
                    val r = history[i]
                    val meOk = r?.get(mySide)?.correct == true
                    val opOk = r?.get(oppSide)?.correct == true
                    when {
                        meOk && !opOk -> drawLine(Brand.Mint, Offset(x, midY - 10.dp.toPx()), Offset(x, midY), strokeWidth = 3f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        opOk && !meOk -> drawLine(Brand.Danger.copy(alpha = 0.8f), Offset(x, midY), Offset(x, midY + 10.dp.toPx()), strokeWidth = 3f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        else -> drawLine(Color(0x66FFFFFF), Offset(x, midY - 3.dp.toPx()), Offset(x, midY + 3.dp.toPx()), strokeWidth = 2f)
                    }
                }
                else -> drawLine(Color(0x33FFFFFF), Offset(x, midY - 3.dp.toPx()), Offset(x, midY + 3.dp.toPx()), strokeWidth = 2f)
            }
        }
    }
}

/** 中轴黑胶：细竖轴穿盘而过，外圈 1px 细环倒计时，下方是作答状态或揭晓文字流 */
@Composable
private fun BattleVinylAndStatus(
    battle: BattleSession,
    vinylSize: androidx.compose.ui.unit.Dp,
    onVinylPos: (Offset) -> Unit,
) {
    val s = battle.state ?: return
    val mySide = battle.side ?: "host"
    val oppSide = if (mySide == "host") "guest" else "host"
    val q = s.questions.getOrNull(s.round) ?: return
    val audioSt by battle.audio.state.collectAsState()
    val angle = com.xune.guesssong.ui.design.rememberVinylRotation(periodMs = if (audioSt.isPlaying) 5000 else 12000).value

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(vinylSize + 40.dp),
            contentAlignment = Alignment.Center,
        ) {
            // 中轴细线（被黑胶遮住中间段，只露出上下两截）
            Canvas(Modifier.fillMaxSize()) {
                drawLine(
                    color = Color(0x16FFFFFF),
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = 1.5f,
                )
            }
            // 倒计时细环
            if (s.phase == "playing") {
                val frac = (battle.remainMs / 20000f).coerceIn(0f, 1f)
                val ringColor = if (frac * 20f <= 3f) Brand.Gold else Brand.Mint
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f - 4.dp.toPx()
                    drawArc(
                        color = Color(0x14FFFFFF),
                        startAngle = -90f, sweepAngle = 360f, useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
                    )
                    drawArc(
                        color = ringColor.copy(alpha = 0.85f),
                        startAngle = -90f, sweepAngle = 360f * frac, useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 1.5.dp.toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        ),
                    )
                }
            }
            Box(
                modifier = Modifier.onGloballyPositioned { c ->
                    onVinylPos(c.positionInRoot() + Offset(c.size.width / 2f, c.size.height / 2f))
                },
            ) {
                if (q.mode == GameMode.LYRIC.key) {
                    LyricQuizStage(q.lyrics, size = vinylSize)
                } else {
                    VinylDisc(angle = angle, size = vinylSize)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().heightIn(min = 60.dp), contentAlignment = Alignment.TopCenter) {
            if (s.phase == "reveal") {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(q.song.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(q.song.artist, color = Brand.WhiteDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                    val myPts = s.roundResult?.get(mySide)?.points ?: 0
                    val opPts = s.roundResult?.get(oppSide)?.points ?: 0
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("我 +$myPts", color = Brand.MintBright, fontSize = 11.sp)
                        Text("  ·  ", color = Color(0x44FFFFFF), fontSize = 11.sp)
                        Text("对手 +$opPts", color = Brand.WhiteDim, fontSize = 11.sp)
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (s.opponentAnswered) Brand.MintBright else Color(0x33FFFFFF)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            battle.localChosen != null && s.opponentAnswered -> "双方已作答"
                            battle.localChosen != null -> "你已作答 · 等对手"
                            s.opponentAnswered -> "对手已作答 · 抓紧"
                            else -> GameMode.from(q.mode).playingHint()
                        },
                        fontSize = 12.sp,
                        color = if (s.opponentAnswered && battle.localChosen == null) Brand.MintBright else Brand.WhiteDim,
                    )
                }
            }
        }
    }
}

/** 选项四行文字流：去掉胶囊卡片，用字母 + 文字 + 左侧竖条 + 极细分隔线表达状态 */
@Composable
private fun BattleOptionsFlow(
    options: List<String>,
    correctIndex: Int,
    phase: String,
    myChosen: Int?,
    rowHeight: androidx.compose.ui.unit.Dp,
    onChoose: (Int) -> Unit,
) {
    val letters = listOf("A", "B", "C", "D")
    Column(Modifier.fillMaxWidth()) {
        options.take(4).forEachIndexed { idx, text ->
            val revealing = phase == "reveal"
            val isCorrect = revealing && idx == correctIndex
            val isMine = myChosen == idx
            val wrongMine = revealing && isMine && !isCorrect

            val barColor = when {
                isCorrect -> Brand.MintBright
                wrongMine -> Brand.Danger.copy(alpha = 0.85f)
                !revealing && isMine -> Brand.Mint
                else -> Color.Transparent
            }
            val letterColor = when {
                isCorrect || (!revealing && isMine) -> Brand.MintBright
                wrongMine -> Brand.Danger.copy(alpha = 0.85f)
                revealing -> Color(0x40FFFFFF)
                else -> Brand.MintBright.copy(alpha = 0.75f)
            }
            val textColor = when {
                isCorrect -> Brand.MintBright
                wrongMine -> Color(0x88FFFFFF)
                revealing -> Color(0x42FFFFFF)
                !revealing && isMine -> Color.White
                else -> Color(0xE0FFFFFF)
            }

            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .stageClickable(enabled = phase == "playing", scaleTo = 0.99f) { onChoose(idx) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(2.dp).height(20.dp).background(barColor))
                    Spacer(Modifier.width(14.dp))
                    Text(letters[idx], color = letterColor, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(22.dp))
                    Text(
                        text, color = textColor,
                        fontSize = 15.sp,
                        fontWeight = if (isCorrect || (!revealing && isMine)) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isCorrect) {
                        Text("正确答案", color = Brand.MintBright.copy(alpha = 0.85f), fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp))
                    } else if (wrongMine) {
                        Text("你的选择", color = Brand.Danger.copy(alpha = 0.75f), fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color(0x12FFFFFF)))
            }
        }
    }
}

@Composable
private fun BattleFinishedView(vm: GameViewModel, battle: BattleSession) {
    val s = battle.state ?: return
    val persisted by vm.store.state.collectAsState()
    val favKeys = persisted.favorites.map { it.key }.toSet()
    val mySide = battle.side ?: "host"
    val oppSide = if (mySide == "host") "guest" else "host"
    val myScore = if (mySide == "host") s.players.host.score else s.players.guest.score
    val oppScore = if (mySide == "host") s.players.guest.score else s.players.host.score
    val verdict = when {
        myScore > oppScore -> "你赢了"
        myScore < oppScore -> "惜败一筹"
        else -> "平分秋色"
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(124.dp))
        Text(verdict, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Light, letterSpacing = 4.sp)
        Spacer(Modifier.height(12.dp))

        // 比分头：头像昵称与得分一一对齐
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(if (mySide == "host") s.players.host.avatar else s.players.guest.avatar, if (mySide == "host") s.players.host.name else s.players.guest.name, 38)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("我 · " + (if (mySide == "host") s.players.host.name else s.players.guest.name), color = Brand.MintBright, fontSize = 11.sp, maxLines = 1)
                    Text("$myScore", color = Brand.Gold, fontSize = 30.sp, fontWeight = FontWeight.Light)
                }
            }
            Text("VS", color = Brand.WhiteDim, fontSize = 16.sp, fontWeight = FontWeight.Light)
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (mySide == "host") s.players.guest.name else s.players.host.name, color = Color.White, fontSize = 11.sp, maxLines = 1)
                    Text("$oppScore", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                }
                Spacer(Modifier.width(10.dp))
                AvatarBadge(if (mySide == "host") s.players.guest.avatar else s.players.host.avatar, if (mySide == "host") s.players.guest.name else s.players.host.name, 38)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "回到等待房间后可更换玩法、题数与曲库，无需重新建房",
            color = Brand.WhiteDim,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))

        // 歌单：每首歌下方细线 + 固定列宽得分，视觉对齐
        MistGroup {
            // 表头
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                Spacer(Modifier.width(24.dp))
                Text("曲目", color = Brand.WhiteDim, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text("我", color = Brand.MintBright, fontSize = 11.sp, modifier = Modifier.width(68.dp), textAlign = TextAlign.End)
                Text("对手", color = Brand.WhiteDim, fontSize = 11.sp, modifier = Modifier.width(68.dp), textAlign = TextAlign.End)
            }
            s.questions.forEachIndexed { idx, q ->
                val hr = s.allResults?.get(idx)?.get(mySide)
                val gr = s.allResults?.get(idx)?.get(oppSide)
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${idx + 1}", color = Brand.WhiteDim, fontSize = 12.sp, modifier = Modifier.width(24.dp))
                        Column(Modifier.weight(1f).padding(end = 6.dp)) {
                            Text(q.song.title, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(q.song.artist, color = Brand.WhiteDim, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(
                            "${if (hr?.correct == true) "✓" else "✕"}+${hr?.points ?: 0}",
                            color = if (hr?.correct == true) Brand.MintBright else Brand.Danger.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            modifier = Modifier.width(68.dp),
                            textAlign = TextAlign.End,
                        )
                        Text(
                            "${if (gr?.correct == true) "✓" else "✕"}+${gr?.points ?: 0}",
                            color = if (gr?.correct == true) Brand.MintBright else Color(0x66FFFFFF),
                            fontSize = 12.sp,
                            modifier = Modifier.width(68.dp),
                            textAlign = TextAlign.End,
                        )
                    }
                    // 收藏 / 分享 / 听完整版：全部复用现有能力（收藏夹、系统分享、直达音乐 App）
                    Row(
                        Modifier.fillMaxWidth().padding(start = 24.dp, bottom = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val ctx = LocalContext.current
                        val fav = favKeys.contains(q.song.songKey)
                        val dim = Color(0x59FFFFFF)
                        Text(
                            if (fav) "已收藏" else "收藏",
                            color = if (fav) Brand.Gold else dim,
                            fontSize = 11.sp,
                            modifier = Modifier.stageClickable { vm.toggleFavorite(q.song) }.padding(vertical = 2.dp),
                        )
                        Text("·", color = Color(0x26FFFFFF), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 9.dp))
                        Text(
                            "分享",
                            color = dim,
                            fontSize = 11.sp,
                            modifier = Modifier.stageClickable {
                                shareText(ctx, "我在《弦音》对战里猜到了《${q.song.title}》—— ${q.song.artist}")
                            }.padding(vertical = 2.dp),
                        )
                        Text("·", color = Color(0x26FFFFFF), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 9.dp))
                        val fullUrl = fullVersionUrlOf(q.song.id, q.song.qqMusicUrl, q.song.externalUrl)
                        Text(
                            "听完整版",
                            color = if (fullUrl.isBlank()) Color(0x26FFFFFF) else dim,
                            fontSize = 11.sp,
                            modifier = if (fullUrl.isBlank()) Modifier else
                                Modifier.stageClickable { openFullVersion(ctx, fullUrl) }.padding(vertical = 2.dp),
                        )
                    }

                    // 用户点名的「歌名下方的线条」：每首歌下方一条细线（最后一首也保留轻微收边线或去除）
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp)
                            .height(0.6.dp)
                            .background(Color(0x14FFFFFF)),
                    )
                }
            }
        }

        Spacer(Modifier.height(140.dp))
    }
}
