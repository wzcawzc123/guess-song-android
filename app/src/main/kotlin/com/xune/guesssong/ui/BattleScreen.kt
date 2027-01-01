package com.xune.guesssong.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
private fun ModeChipGroup(modes: List<GameMode>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        modes.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { m ->
                    val idx = modes.indexOf(m)
                    val sel = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) Brand.Mint.copy(alpha = 0.28f) else Color(0x0AFFFFFF))
                            .stageClickable(scaleTo = 0.97f) { onSelect(idx) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(m.label, fontSize = 13.sp, color = if (sel) Color.White else Color(0x99FFFFFF), fontWeight = if (sel) FontWeight.Medium else FontWeight.Normal)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun BattleScreen(vm: GameViewModel, battle: BattleSession, onExit: () -> Unit) {
    val s = battle.state
    var confirmLeave by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF091B24), Color(0xFF08151D), Color(0xFF050B10))))
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Column(Modifier.fillMaxSize()) {
            // 顶栏：返回 + 标题 + 右侧房间操作（退出/解散）
            Row(
                modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x14FFFFFF))
                        .stageClickable(scaleTo = 0.92f) {
                            if (battle.code.isNotEmpty()) confirmLeave = true else onExit()
                        },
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
                            battle.code.isEmpty() -> "局域网 1v1 抢答 · 与单机已出歌曲互不干扰"
                            s?.phase == "lobby" || s?.phase == "uploading" -> "房间 ${battle.code} · 准备大厅"
                            else -> "房间 ${battle.code} · 第 ${(s?.round ?: 0) + 1} / ${s?.totalRounds ?: 10} 题"
                        },
                        fontSize = 11.sp,
                        color = Brand.MintBright.copy(alpha = 0.85f),
                    )
                }
                if (battle.code.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x0DFFFFFF))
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

            when {
                battle.code.isEmpty() -> BattleEntryView(vm, battle)
                s == null || s.phase == "lobby" || s.phase == "uploading" -> BattleRoomLobby(vm, battle)
                s.phase == "finished" -> BattleFinishedView(battle)
                else -> BattlePlayView(battle)
            }
        }

        val notice = battle.notice
        if (notice != null) {
            ToastHost(notice) { battle.clearNotice() }
        }

        // 3-2-1 倒计时复用单机令牌组件 CountdownOverlay（带扩散环动画）
        if (s != null && s.phase == "countdown") {
            val n = ceil(battle.remainMs / 1000.0).toInt()
            if (n in 1..3) CountdownOverlay(number = n)
        }

        if (confirmLeave) {
            val isHost = battle.side == "host"
            ConfirmDialog(
                title = if (isHost) "解散这个房间？" else "退出当前房间？",
                message = if (isHost) "解散后双方都会退出本房间，回到创建/加入页面。" else "退出后房主将收到空位通知，可以继续等待其他对手。",
                confirmText = if (isHost) "解散" else "退出",
                dismissText = "取消",
                danger = true,
                onConfirm = {
                    confirmLeave = false
                    battle.leave()
                    if (battle.code.isEmpty()) onExit()
                },
                onDismiss = { confirmLeave = false },
            )
        }
    }
}

@Composable
private fun BattleEntryView(vm: GameViewModel, battle: BattleSession) {
    var modeIdx by remember { mutableStateOf(0) }
    var joinCode by remember { mutableStateOf("") }
    var catIdx by remember { mutableStateOf(0) } // 0=全曲库混搭，1..N=分类，最后=自定义歌手
    var diffIdx by remember { mutableStateOf(0) }
    var customArtistsText by remember { mutableStateOf("") }
    val state by vm.gameState.collectAsState()

    val modes = GameMode.entries
    val diffs = Difficulty.entries
    val catLabels = listOf("全曲库混搭") + Categories.FALLBACK.map { it.label } + "自定义歌手"
    val isCustom = catIdx == catLabels.lastIndex

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
    ) {
        SubSectionLabel("开房间（做房主出题）")
        MistGroup {
            Text("玩法题型（与单机全部 5 种一致）", fontSize = 13.sp, color = Brand.WhiteDim, modifier = Modifier.padding(start = 16.dp, top = 14.dp))
            ModeChipGroup(modes, modeIdx) { modeIdx = it }
            Spacer(Modifier.height(8.dp))
            Text("曲库选择", fontSize = 13.sp, color = Brand.WhiteDim, modifier = Modifier.padding(start = 16.dp))
            // 曲库：横向两列简化列表
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                catLabels.chunked(3).forEachIndexed { r, rowItems ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowItems.forEach { label ->
                            val idx = catLabels.indexOf(label)
                            val sel = catIdx == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (sel) Brand.Mint.copy(alpha = 0.24f) else Color(0x08FFFFFF))
                                    .stageClickable(scaleTo = 0.97f) { catIdx = idx }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, fontSize = 11.sp, color = if (sel) Brand.MintBright else Color.White, maxLines = 1)
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (isCustom) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    BasicTextField(
                        value = customArtistsText,
                        onValueChange = { customArtistsText = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp, color = Color.White),
                        cursorBrush = SolidColor(Brand.Mint),
                        decorationBox = { inner ->
                            Box(
                                Modifier.fillMaxWidth().height(42.dp).background(Color(0x0AFFFFFF), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (customArtistsText.isEmpty()) Text("输入歌手，多个用逗号分隔（如：薛之谦,林俊杰）", fontSize = 11.sp, color = Color(0x59FFFFFF))
                                inner()
                            }
                        },
                    )
                }
            }
            Text("难度", fontSize = 13.sp, color = Brand.WhiteDim, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
            MistSegmented(items = diffs.map { it.label }, selectedIndex = diffIdx, onSelect = { diffIdx = it })
            Text(
                if (modeIdx == 4) "看词猜歌：读两句不含歌名的歌词选歌名" else if (modeIdx == 3) "前奏极速：只听 2 秒前奏，拼手速！"
                else "10 题 · 每题 20 秒，答得越快分越高 · 与单机已出记录隔离",
                fontSize = 11.sp,
                color = Brand.MintBright.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                LineActionButton(
                    text = if (battle.loading) "正在建房…" else "创建对战房间",
                    onClick = {
                        val categoryKey = when {
                            catIdx == 0 -> Categories.MIX
                            isCustom -> Categories.CUSTOM
                            else -> Categories.FALLBACK.getOrNull(catIdx - 1)?.key ?: Categories.MIX
                        }
                        val artists = customArtistsText.split(',', '，', '、').map { it.trim() }.filter { it.isNotEmpty() }
                        battle.createRoom(modes[modeIdx], categoryKey, diffs[diffIdx], artists)
                    },
                    fontSize = 18,
                )
            }
        }

        SubSectionLabel("加入房间（输 4 位房号）")
        MistGroup {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp).height(52.dp), contentAlignment = Alignment.Center) {
                BasicTextField(
                    value = joinCode,
                    onValueChange = { v -> joinCode = v.filter { it.isDigit() }.take(4) },
                    textStyle = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Light, color = Color.White, letterSpacing = 10.sp, textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    cursorBrush = SolidColor(Brand.Mint),
                    singleLine = true,
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth().height(52.dp).background(Color(0x0AFFFFFF), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                            if (joinCode.isEmpty()) Text("输入 4 位房号", color = Color(0x4DFFFFFF), fontSize = 16.sp, letterSpacing = 2.sp)
                            inner()
                        }
                    },
                )
            }
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                LineActionButton(text = if (battle.loading) "正在加入…" else "加入对战", onClick = { battle.joinRoom(joinCode) }, fontSize = 18)
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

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
        Spacer(Modifier.height(16.dp))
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

        // 房主可在大厅直接改题型（双方实时同步看到）
        if (isHost && s.phase == "lobby") {
            Spacer(Modifier.height(12.dp))
            MistGroup {
                Text("题型（当前：${GameMode.from(s.mode).label}）", fontSize = 12.sp, color = Brand.WhiteDim, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                val allModes = GameMode.entries
                ModeChipGroup(allModes, allModes.indexOfFirst { it.key == s.mode }.coerceAtLeast(0)) { newI ->
                    battle.updateRoomConfig(allModes[newI], s.categoryKey, Difficulty.entries.firstOrNull { it.key == s.difficulty } ?: Difficulty.EASY, s.artists)
                }
                Text(
                    "曲库：${catLabelOf(s.categoryKey)} · 难度：${Difficulty.entries.firstOrNull { it.key == s.difficulty }?.label ?: s.difficulty}",
                    fontSize = 11.sp,
                    color = Brand.WhiteDim,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        } else if (!isHost) {
            Spacer(Modifier.height(10.dp))
            Text("题型：${GameMode.from(s.mode).label} · 难度：${Difficulty.entries.firstOrNull { it.key == s.difficulty }?.label ?: s.difficulty}", color = Brand.MintBright, fontSize = 13.sp)
        }

        Spacer(Modifier.height(14.dp))
        when {
            s.phase == "uploading" -> {
                Text(battle.statusText.ifBlank { "房主正在备题…" }, color = Brand.MintBright, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            isHost -> {
                val canStart = s.players.guest.joined
                LineActionButton(text = if (canStart) "开始对战" else "等待对手加入…", onClick = { battle.startAsHost() }, fontSize = 20)
            }
            else -> Text("已就位，等待房主开局…", color = Brand.WhiteDim, fontSize = 14.sp)
        }
        Spacer(Modifier.height(32.dp))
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

    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        // 顶部对决比分条（带头像昵称）
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(myPlayer.avatar, myPlayer.name, 30)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(myPlayer.name.ifBlank { "我" }, color = Brand.MintBright, fontSize = 11.sp, maxLines = 1)
                    Text("${myPlayer.score}", color = Brand.Gold, fontSize = 22.sp, fontWeight = FontWeight.Light)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val sec = ceil(battle.remainMs / 1000.0).toInt().coerceAtLeast(0)
                Text(
                    when (s.phase) {
                        "countdown" -> "准备"
                        "reveal" -> "揭晓"
                        else -> "$sec 秒"
                    },
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Light,
                )
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(110.dp).height(2.dp).background(Color(0x1AFFFFFF))) {
                    val frac = if (s.phase == "playing") (battle.remainMs / 20000f).coerceIn(0f, 1f) else 0f
                    Box(Modifier.fillMaxWidth(frac).height(2.dp).background(Brand.Mint))
                }
            }
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(oppPlayer.name, color = Brand.WhiteDim, fontSize = 11.sp, maxLines = 1)
                    Text("${oppPlayer.score}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                }
                Spacer(Modifier.width(8.dp))
                AvatarBadge(oppPlayer.avatar, oppPlayer.name, 30)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                when {
                    s.phase == "reveal" -> if (s.roundResult?.get(mySide)?.correct == true) "回答正确" else "回答错误 / 超时"
                    battle.localChosen != null -> "你已作答"
                    s.opponentAnswered -> "对方已作答，抓紧！"
                    else -> GameMode.from(q.mode).playingHint()
                },
                fontSize = 12.sp,
                color = if (s.opponentAnswered && battle.localChosen == null) Brand.MintBright else Brand.WhiteDim,
            )
            Text(if (s.opponentAnswered) "对手：已答" else "对手：思考中", fontSize = 12.sp, color = if (s.opponentAnswered) Brand.MintBright else Brand.WhiteDim)
        }

        // 主区
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(8.dp))
            if (q.mode == GameMode.LYRIC.key) {
                // 看词猜歌：题干用与单机一致的 LyricQuizStage 线条歌词令牌
                LyricQuizStage(q.lyrics, size = 148.dp)
            } else {
                val audioSt by battle.audio.state.collectAsState()
                val angle = com.xune.guesssong.ui.design.rememberVinylRotation(periodMs = if (audioSt.isPlaying) 5000 else 12000).value
                VinylDisc(angle = angle, size = 124.dp)
            }
            Spacer(Modifier.height(12.dp))
            if (s.phase == "reveal") {
                Text(q.song.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                Text("${q.song.artist} · 副歌回放中", color = Brand.WhiteDim, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
            }
            Spacer(Modifier.height(12.dp))

            val letters = listOf("A", "B", "C", "D")
            q.options.take(4).chunked(2).forEachIndexed { rIdx, _ ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (c in 0..1) {
                        val idx = rIdx * 2 + c
                        val text = q.options.getOrNull(idx) ?: ""
                        val isCorrect = s.phase == "reveal" && idx == q.correctIndex
                        val isMine = battle.localChosen == idx
                        val bg = when {
                            isCorrect -> Brand.Mint.copy(alpha = 0.32f)
                            s.phase == "reveal" && isMine && !isCorrect -> Brand.Danger.copy(alpha = 0.26f)
                            s.phase == "playing" && isMine -> Brand.Mint.copy(alpha = 0.22f)
                            else -> Color(0x0DFFFFFF)
                        }
                        val bd = when {
                            isCorrect -> Brand.MintBright.copy(alpha = 0.85f)
                            isMine -> Color.White.copy(alpha = 0.85f)
                            else -> Color.Transparent
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(50))
                                .background(bg)
                                .border(1.dp, bd, RoundedCornerShape(50))
                                .stageClickable(scaleTo = 0.97f) { battle.choose(idx) }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(letters[idx], color = Brand.MintBright, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Text(text, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            if (s.phase == "reveal") {
                val myRes = s.roundResult?.get(mySide)
                val oppRes = s.roundResult?.get(oppSide)
                Spacer(Modifier.height(10.dp))
                Text("本题：我 +${myRes?.points ?: 0} 分  ·  对方 +${oppRes?.points ?: 0} 分", color = Brand.Gold, fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BattleFinishedView(battle: BattleSession) {
    val s = battle.state ?: return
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
        Spacer(Modifier.height(10.dp))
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

        Spacer(Modifier.height(14.dp))
        if (battle.side == "host") {
            LineActionButton(text = "再来一局", onClick = { battle.rematch() }, fontSize = 19)
        } else {
            Text("等待房主发起再来一局…（也可点右上角退出）", color = Brand.WhiteDim, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
}
