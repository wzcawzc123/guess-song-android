package com.xune.guesssong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.BattleSession
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.kit.LineActionButton
import com.xune.guesssong.ui.kit.MistGroup
import com.xune.guesssong.ui.kit.MistSegmented
import com.xune.guesssong.ui.kit.SubSectionLabel
import com.xune.guesssong.ui.kit.VinylDisc
import com.xune.guesssong.ui.design.rememberVinylRotation
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.ceil

@Composable
fun BattleScreen(battle: BattleSession, onExit: () -> Unit) {
    val s = battle.state
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF091B24), Color(0xFF08151D), Color(0xFF050B10))))
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Column(Modifier.fillMaxSize()) {
            // 顶栏：返回 + 标题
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
                            if (battle.code.isNotEmpty()) battle.leave()
                            onExit()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("‹", color = Color.White, fontSize = 26.sp, modifier = Modifier.padding(bottom = 3.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("双机对战", fontSize = 22.sp, fontWeight = FontWeight.Light, color = Color.White, letterSpacing = 2.sp)
                    Text(
                        when {
                            battle.code.isEmpty() -> "局域网 1v1 抢答 · 同一网关下开战"
                            s?.phase == "lobby" || s?.phase == "uploading" -> "房间 ${battle.code} · 等待对手"
                            else -> "房间 ${battle.code} · 第 ${(s?.round ?: 0) + 1} / ${s?.totalRounds ?: 10} 题"
                        },
                        fontSize = 11.sp,
                        color = Brand.MintBright.copy(alpha = 0.85f),
                    )
                }
            }

            when {
                battle.code.isEmpty() -> BattleEntryView(battle)
                s == null || s.phase == "lobby" || s.phase == "uploading" -> BattleRoomLobby(battle)
                s.phase == "finished" -> BattleFinishedView(battle)
                else -> BattlePlayView(battle)
            }
        }

        val err = battle.error
        if (err != null) {
            ToastHost(err) { battle.clearError() }
        }
    }
}

@Composable
private fun BattleEntryView(battle: BattleSession) {
    var modeIdx by remember { mutableStateOf(0) }
    var joinCode by remember { mutableStateOf("") }
    val modes = listOf(GameMode.TITLE, GameMode.ARTIST, GameMode.ERA)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
    ) {
        SubSectionLabel("开房间（做房主出题）")
        MistGroup {
            Text("玩法题型", fontSize = 14.sp, color = Color.White, modifier = Modifier.padding(start = 16.dp, top = 14.dp))
            MistSegmented(
                items = modes.map { it.label },
                selectedIndex = modeIdx,
                onSelect = { modeIdx = it },
            )
            Text(
                "曲库：全曲库混搭 · 10 题 · 每题 20 秒，越答得快分越高",
                fontSize = 11.sp,
                color = Brand.WhiteDim,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                LineActionButton(
                    text = if (battle.loading) "正在建房…" else "创建对战房间",
                    onClick = { battle.createRoom(modes[modeIdx]) },
                    fontSize = 18,
                )
            }
        }

        SubSectionLabel("加入房间（输 4 位房号）")
        MistGroup {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp).height(52.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicTextField(
                    value = joinCode,
                    onValueChange = { v -> joinCode = v.filter { it.isDigit() }.take(4) },
                    textStyle = TextStyle(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White,
                        letterSpacing = 10.sp,
                        textAlign = TextAlign.Center,
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    cursorBrush = SolidColor(Brand.Mint),
                    singleLine = true,
                    decorationBox = { inner ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .background(Color(0x0AFFFFFF), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (joinCode.isEmpty()) {
                                Text("输入 4 位房号", color = Color(0x4DFFFFFF), fontSize = 16.sp, letterSpacing = 2.sp)
                            }
                            inner()
                        }
                    },
                )
            }
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                LineActionButton(
                    text = if (battle.loading) "正在加入…" else "加入对战",
                    onClick = { battle.joinRoom(joinCode) },
                    fontSize = 18,
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun BattleRoomLobby(battle: BattleSession) {
    val s = battle.state ?: return
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(30.dp))
        Text("房间号（告诉对方这 4 个数字）", color = Brand.WhiteDim, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = battle.code,
            color = Color.White,
            fontSize = 56.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 14.sp,
            modifier = Modifier.padding(start = 14.dp),
        )
        Spacer(Modifier.height(22.dp))

        MistGroup {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text("房主", color = Brand.WhiteDim, fontSize = 13.sp, modifier = Modifier.width(64.dp))
                Text(s.players.host.name, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text("已就位", color = Brand.MintBright, fontSize = 12.sp)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text("对手", color = Brand.WhiteDim, fontSize = 13.sp, modifier = Modifier.width(64.dp))
                Text(s.players.guest.name, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text(
                    if (s.players.guest.joined) "已加入" else "等待加入…",
                    color = if (s.players.guest.joined) Brand.MintBright else Brand.WhiteDim,
                    fontSize = 12.sp,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        when {
            s.phase == "uploading" -> {
                Text(
                    battle.statusText.ifBlank { "房主正在备题…" },
                    color = Brand.MintBright,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
            }
            battle.side == "host" -> {
                val canStart = s.players.guest.joined
                LineActionButton(
                    text = if (canStart) "开始对战" else "等待对手加入…",
                    onClick = { battle.startAsHost() },
                    fontSize = 20,
                )
            }
            else -> {
                Text("已就位，等待房主开局…", color = Brand.WhiteDim, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(40.dp))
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
        // 顶部对决比分条（纯字与线）
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text("我", color = Brand.MintBright, fontSize = 12.sp)
                Text("${myPlayer.score}", color = Brand.Gold, fontSize = 26.sp, fontWeight = FontWeight.Light)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val sec = ceil(battle.remainMs / 1000.0).toInt().coerceAtLeast(0)
                Text(
                    when (s.phase) {
                        "countdown" -> "准备"
                        "reveal" -> "揭晓"
                        else -> "$sec 秒"
                    },
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Light,
                )
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(120.dp).height(2.dp).background(Color(0x1AFFFFFF))) {
                    val frac = if (s.phase == "playing") (battle.remainMs / 20000f).coerceIn(0f, 1f) else 0f
                    Box(Modifier.fillMaxWidth(frac).height(2.dp).background(Brand.Mint))
                }
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(oppPlayer.name, color = Brand.WhiteDim, fontSize = 12.sp)
                Text("${oppPlayer.score}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                when {
                    s.phase == "reveal" -> if (s.roundResult?.get(mySide)?.correct == true) "回答正确" else "回答错误 / 超时"
                    battle.localChosen != null -> "你已作答"
                    s.opponentAnswered -> "对方已作答，抓紧！"
                    else -> "听音乐，越快答对分越高"
                },
                fontSize = 12.sp,
                color = if (s.opponentAnswered && battle.localChosen == null) Brand.MintBright else Brand.WhiteDim,
            )
            Text(
                if (s.opponentAnswered) "对手：已答" else "对手：思考中",
                fontSize = 12.sp,
                color = if (s.opponentAnswered) Brand.MintBright else Brand.WhiteDim,
            )
        }

        if (s.phase == "countdown") {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val sec = ceil(battle.remainMs / 1000.0).toInt().coerceIn(1, 5)
                    Text("$sec", fontSize = 88.sp, fontWeight = FontWeight.Light, color = Brand.MintBright)
                    Spacer(Modifier.height(10.dp))
                    Text("即将开始第 ${s.round + 1} 题", color = Brand.WhiteDim, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(20.dp))
            return@Column
        }

        // 主区：左/上黑胶 + 题目信息
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val audioSt by battle.audio.state.collectAsState()
            val angle = rememberVinylRotation(periodMs = if (audioSt.isPlaying) 5000 else 12000).value
            VinylDisc(angle = angle, size = 132.dp)
            Spacer(Modifier.height(12.dp))
            if (s.phase == "reveal") {
                Text(q.song.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                Text("${q.song.artist} · 副歌回放中", color = Brand.WhiteDim, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
            } else {
                Text(
                    when {
                        battle.localChosen != null -> "已锁定答案，等待对方作答或倒计时结束"
                        q.mode == GameMode.ARTIST.key -> "听片段，选出歌手的名字"
                        q.mode == GameMode.ERA.key -> "听片段，选出这首歌的年代"
                        else -> "听片段，选出歌名"
                    },
                    color = Brand.WhiteDim,
                    fontSize = 13.sp,
                )
            }
            Spacer(Modifier.height(16.dp))

            // 四个选项（2×2 或竖排自适应：宽屏 2x2，窄屏 2x2 紧凑）
            val letters = listOf("A", "B", "C", "D")
            val oppRes = s.roundResult?.get(oppSide)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                // 按全局下标渲染 2×2
                q.options.take(4).chunked(2).forEachIndexed { rIdx, _ ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    .height(54.dp)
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
                                    Text(
                                        text,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (s.phase == "reveal") {
                val myRes = s.roundResult?.get(mySide)
                val oppRes = s.roundResult?.get(oppSide)
                Spacer(Modifier.height(10.dp))
                Text(
                    "本题：我 +${myRes?.points ?: 0} 分  ·  对方 +${oppRes?.points ?: 0} 分",
                    color = Brand.Gold,
                    fontSize = 12.sp,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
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
        Spacer(Modifier.height(20.dp))
        Text(verdict, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Light, letterSpacing = 4.sp)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text("$myScore", color = Brand.Gold, fontSize = 48.sp, fontWeight = FontWeight.Light)
            Text("  :  ", color = Brand.WhiteDim, fontSize = 32.sp, fontWeight = FontWeight.Light)
            Text("$oppScore", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(14.dp))

        MistGroup {
            s.questions.forEachIndexed { idx, q ->
                val hr = s.allResults?.get(idx)?.get(mySide)
                val gr = s.allResults?.get(idx)?.get(oppSide)
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${idx + 1}", color = Brand.WhiteDim, fontSize = 12.sp, modifier = Modifier.width(24.dp))
                    Column(Modifier.weight(1f)) {
                        Text(q.song.title, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(q.song.artist, color = Brand.WhiteDim, fontSize = 10.sp, maxLines = 1)
                    }
                    Text(
                        "${if (hr?.correct == true) "✓" else "✕"} +${hr?.points ?: 0}",
                        color = if (hr?.correct == true) Brand.MintBright else Brand.Danger,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "${if (gr?.correct == true) "✓" else "✕"} +${gr?.points ?: 0}",
                        color = if (gr?.correct == true) Brand.MintBright else Brand.WhiteDim,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (battle.side == "host") {
            LineActionButton(text = "再来一局", onClick = { battle.rematch() }, fontSize = 19)
        } else {
            Text("等待房主发起再来一局…", color = Brand.WhiteDim, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
}
