package com.xune.guesssong.ui

import com.xune.guesssong.ui.design.Palette
import com.xune.guesssong.ui.design.RollingNumber
import com.xune.guesssong.ui.design.StageMotion
import com.xune.guesssong.ui.design.StageType
import com.xune.guesssong.ui.design.pop
import com.xune.guesssong.ui.design.shake


import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GamePhase
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.PlayMode
import com.xune.guesssong.Screen
import com.xune.guesssong.audio.AudioController
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.data.AudioSource
import com.xune.guesssong.data.Song
import com.xune.guesssong.game.AnswerOutcome
import com.xune.guesssong.game.Item
import com.xune.guesssong.game.Question
import com.xune.guesssong.game.Run
import com.xune.guesssong.game.RunSummary
import com.xune.guesssong.game.SummarySong
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import com.xune.guesssong.R
import kotlin.math.abs
import kotlin.math.min

@Composable
fun GameScreen(vm: GameViewModel) {
    val run = vm.run
    if (run == null) {
        LaunchedEffect(Unit) { vm.navigate(Screen.Home) }
        return
    }
    if (vm.showSummary) SummaryContent(vm, run) else GameContent(vm, run)
}

private fun formatClock(ms: Long): String {
    val total = (ms.coerceAtLeast(0) / 1000)
    return "%d:%02d".format(total / 60, total % 60)
}

private fun fmtHistory(at: Long): String = java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(at))

// ============================================================
// 答题页
// ============================================================
@Composable
private fun GameContent(vm: GameViewModel, run: Run) {
    val question = run.current
    val audioState by vm.audio.state.collectAsState()
    val reduce = vm.reduceMotion || LocalReduceMotion.current
    var introActive by remember { mutableStateOf(false) }
    var introNumber by remember { mutableIntStateOf(0) }
    LaunchedEffect(introActive) {
        if (introActive) {
            for (n in 3 downTo 1) {
                introNumber = n
                kotlinx.coroutines.delay(620)
            }
            introNumber = 0
            kotlinx.coroutines.delay(180)
            introActive = false
            vm.playClip()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to Palette.BgTop, 0.5f to Palette.BgBottom, 1f to Color(0xFFEFFBF7)))
            .then(if (vm.answered) Modifier.stageWash(vm.coverColor) else Modifier)
            .onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && vm.phase == GamePhase.REVEALED && !vm.isPaused && !introActive) {
                    val idx = when (e.key) {
                        Key.One -> 0
                        Key.Two -> 1
                        Key.Three -> 2
                        Key.Four -> 3
                        Key.A -> 0
                        Key.B -> 1
                        Key.C -> 2
                        Key.D -> 3
                        else -> -1
                    }
                    if (idx in 0 until question.options.size && idx !in vm.eliminated) {
                        vm.chooseOption(idx)
                        true
                    } else false
                } else false
            },
    ) {
        val wide = maxWidth >= 1024.dp && maxWidth > maxHeight
        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                StageColumn(
                    vm = vm,
                    run = run,
                    audioState = audioState,
                    wide = true,
                    modifier = Modifier.weight(0.55f).fillMaxHeight(),
                    onQuitClick = { vm.askQuit() },
                    onStartClip = { if (!introActive && !vm.started) introActive = true },
                )
                AnswerColumn(
                    vm = vm,
                    run = run,
                    question = question,
                    audioState = audioState,
                    wide = true,
                    modifier = Modifier.weight(0.45f).fillMaxHeight(),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                StageColumn(
                    vm = vm,
                    run = run,
                    audioState = audioState,
                    wide = false,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    onQuitClick = { vm.askQuit() },
                    onStartClip = { if (!introActive && !vm.started) introActive = true },
                )
                AnswerColumn(
                    vm = vm,
                    run = run,
                    question = question,
                    audioState = audioState,
                    wide = false,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
        }

        ScoreFloatOverlay(vm)
        if (vm.isPaused) PauseGameOverlay(onResume = { vm.resumeGame() }, onQuit = { vm.askQuit() })
        if (introActive) IntroCountdownOverlay(number = introNumber)
        ToastHost(vm.toastMessage) { vm.consumeToast() }

        if (vm.quitDialog) {
            ConfirmDialog(
                title = "退出本局？",
                message = "当前进度与得分不会保存，退出后这局作废。",
                confirmText = "退出",
                danger = true,
                onConfirm = { vm.confirmQuit() },
                onDismiss = { vm.cancelQuit() },
            )
        }
    }
}

@Composable
private fun IntroCountdownOverlay(number: Int) {
    val pulse = remember { Animatable(0.82f) }
    LaunchedEffect(number) {
        pulse.snapTo(0.82f)
        pulse.animateTo(1.12f, tween(280, easing = FastOutSlowInEasing))
        pulse.animateTo(1f, tween(170))
    }
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xCC061D1C)).clickable { },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("GET READY", color = Color(0xFF8FE9D9), fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier.size(150.dp).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
                    .clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF73F0D5), Color(0xFF21B99F))))
                    .border(5.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (number == 0) "GO!" else number.toString(), color = Color(0xFF06443D), fontSize = 68.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(12.dp))
            Text("听清旋律，准备抢答", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PauseGameOverlay(onResume: () -> Unit, onQuit: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xD9061718)).clickable { },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(0.82f).clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1B4542), Color(0xFF102C2A))))
                .border(1.dp, Color(0xFF5BD9C1).copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.icon_03_pause),
                contentDescription = null,
                modifier = Modifier.size(36.dp),
            )
            Spacer(Modifier.height(5.dp))
            Text("游戏已暂停", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("旋律暂停，状态已为你保存", color = Color(0xFFB6D8D1), fontSize = 12.sp)
            Spacer(Modifier.height(22.dp))
            Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(18.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF68E6D0), Color(0xFF20B99F)))).clickable { onResume() }, contentAlignment = Alignment.Center) {
                Text("继续挑战", color = Color(0xFF06443D), fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(9.dp))
            GhostButton(text = "退出本局", onClick = onQuit, modifier = Modifier.fillMaxWidth(), height = 46)
        }
    }
}

@Composable
private fun ScoreFloatOverlay(vm: GameViewModel) {
    val outcome = vm.outcome ?: return
    if (vm.reduceMotion || !outcome.correct || outcome.review || outcome.scoreDelta <= 0) return
    key(outcome) {
        val progress = remember { Animatable(0f) }
        LaunchedEffect(Unit) { progress.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "+${outcome.scoreDelta}",
                color = Palette.MintBright,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .padding(start = 40.dp, bottom = 60.dp)
                    .graphicsLayer {
                        val t = progress.value
                        alpha = 1f - t * t
                        translationY = -140.dp.toPx() * t
                        val sc = 1.15f - 0.45f * t
                        scaleX = sc
                        scaleY = sc
                    },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageColumn(
    vm: GameViewModel,
    run: Run,
    audioState: AudioController.State,
    wide: Boolean,
    modifier: Modifier = Modifier,
    onQuitClick: () -> Unit,
    onStartClip: () -> Unit,
) {
    val reduce = vm.reduceMotion || LocalReduceMotion.current
    val playing = vm.playMode == PlayMode.CLIP && audioState.phase == AudioController.Phase.PLAYING
    // 连对里程碑 / 超时的震动：状态在 VM 里，由这里的 LaunchedEffect 消费
    val haptics = rememberStageHaptics()
    LaunchedEffect(vm.streakBurst) { if (vm.streakBurst > 0) haptics.combo() }
    LaunchedEffect(vm.timeoutSignal) { if (vm.timeoutSignal > 0) haptics.timeout() }
    val urgent = !vm.answered && vm.started && vm.countdownMs <= 5000L
    val warn = !vm.answered && vm.started && vm.countdownMs in 5001L..8000L
    val ringColor = when {
        urgent -> Palette.Danger
        warn -> Palette.Warning
        else -> Palette.Mint
    }
    val ringProgress = if (vm.started) (vm.countdownMs.toFloat() / Scoring.QUESTION_TIME_MS).coerceIn(0f, 1f) else 1f

    // 唱片旋转：播放匀速转，暂停/结束时平滑减速
    val angle = rememberVinylAngle(spinning = playing)

    // 紧急倒计时脉冲
    val pulse = rememberInfiniteTransition(label = "pulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (urgent) 1.03f else 1f,
        animationSpec = infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseScale",
    )

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onQuitClick) {
                Image(painter = painterResource(R.drawable.icon_23_close), contentDescription = "退出本局", modifier = Modifier.size(22.dp))
            }
            Row(modifier = Modifier.weight(1f).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    run.label,
                    color = Palette.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (run.review) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "复习局 · 不计分",
                        color = Palette.Warning,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Palette.WarningSoft)
                            .border(1.dp, Palette.Warning.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            // 无尽模式的题数是动态的，显示「第 X 题」而不是「X / 总数」
            Text(
                if (run.endless) "第 ${run.index + 1} 题" else "第 ${run.index + 1} / ${run.total} 题",
                color = Palette.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            IconButton(onClick = { if (vm.started && !vm.answered) vm.pauseGame() }, modifier = Modifier.size(40.dp)) {
                Image(painter = painterResource(R.drawable.icon_03_pause), contentDescription = "暂停游戏", modifier = Modifier.size(20.dp))
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 4.dp).height(4.dp).clip(CircleShape).background(Palette.SurfaceHigh)) {
            Box(Modifier.fillMaxWidth(((run.index + 1).toFloat() / run.total.coerceAtLeast(1)).coerceIn(0f, 1f)).fillMaxHeight().background(Brush.horizontalGradient(listOf(Palette.MintBright, Palette.Mint))))
        }

        // HUD：连击 / 倒计时圆环 / 得分 —— 对齐目标图的位置（在唱片上方一排）
        Spacer(Modifier.height(if (wide) 6.dp else 4.dp))
        HudRow(vm, run, ringProgress, ringColor)
        Spacer(Modifier.height(if (wide) 4.dp else 2.dp))

        // 唱片舞台（在可用空间内自适应大小）
        BoxWithConstraints(
            modifier = Modifier.weight(1f, fill = wide).fillMaxWidth().padding(vertical = if (wide) 4.dp else 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            val base = if (wide) min(maxWidth.value * 0.78f, maxHeight.value * 0.92f) else min(maxWidth.value * 0.55f, 236f)
            val vinylSize = base.coerceAtLeast(120f).dp
            Box(modifier = Modifier.size(vinylSize * 1.0f).graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }, contentAlignment = Alignment.Center) {
                VinylFlipCard(
                    flipped = vm.answered,
                    modifier = Modifier
                        .size(vinylSize * 0.84f)
                        .clip(CircleShape),
                    front = {
                        // 唱片用素材包的高清位图黑胶（带高光与中心标），比 Canvas 手画的更像效果图
                        Image(
                            painter = painterResource(R.drawable.element_05_vinyl_record_big),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = angle },
                        )
                    },
                    back = {
                        val cover = vm.outcome?.question?.song?.coverUrl ?: vm.currentQuestion?.song?.coverUrl ?: ""
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Palette.Surface)
                                .border(1.dp, Palette.Stroke, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (cover.isNotBlank()) {
                                RemoteImage(url = cover, modifier = Modifier.fillMaxSize(), contentDescription = "歌曲封面")
                            } else {
                                Text("♪", color = Palette.TextTertiary, fontSize = 42.sp)
                            }
                        }
                    },
                )
                // 连对里程碑粒子
                ParticleBurst(trigger = vm.streakBurst, modifier = Modifier.size(vinylSize * 1.6f))
            }
        }

        WaveformBars(
            active = playing || (vm.playMode == PlayMode.CHORUS && audioState.phase == AudioController.Phase.PLAYING),
            modifier = Modifier.width(if (wide) 240.dp else 200.dp).height(if (wide) 30.dp else 24.dp),
            barCount = 24,
        )
        Spacer(Modifier.height(if (wide) 10.dp else 8.dp))

        // 舞台操作按钮（窄屏自动换行）
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (!vm.started) {
                GoldButton(
                    text = "▶ 播放片段",
                    onClick = onStartClip,
                    modifier = Modifier.widthIn(min = 200.dp),
                    height = 54,
                )
            } else if (!vm.answered) {
                GhostButton(
                    text = if (vm.replays > 0) "重听 -15 分 ×${vm.replays}" else "重听（-15 分）",
                    onClick = { vm.replayClip() },
                    height = 48,
                )
                if (!vm.revealed) {
                    GhostButton(text = "显示答案选项", onClick = { vm.revealOptions() }, height = 48)
                }
                if (question_sources(vm) > 1) {
                    GhostButton(text = "换音源", onClick = { vm.switchSource() }, height = 48)
                }
            }
        }

        // 道具提示条
        vm.hintInfo?.let { h ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = "提示 · 歌手 ${h.artist} · ${h.year?.let { "$it 年" } ?: "年份未知"}${if (h.album.isNotBlank()) " · ${h.album}" else ""}",
                color = Palette.MintBright,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Palette.MintSoft)
                    .border(1.dp, Palette.Mint.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }

        if (vm.sourceLine.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(vm.sourceLine, color = Palette.TextTertiary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        vm.playbackError?.let { err ->
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("音源不可用：$err", color = Palette.Danger, fontSize = 12.sp, modifier = Modifier.weight(1f, fill = false))
                TextButton(text = "重试", onClick = { vm.retryPlayback() })
            }
        }
        if (vm.stageHint.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(vm.stageHint, color = Palette.TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun question_sources(vm: GameViewModel): Int = vm.currentQuestion?.sources?.size ?: 0

@Composable
private fun AnswerColumn(
    vm: GameViewModel,
    run: Run,
    question: Question,
    audioState: AudioController.State,
    wide: Boolean,
    modifier: Modifier = Modifier,
) {
    // 揭晓卡位置：揭晓后自动把卡片顶部滚到视野顶端，防止卡顶被滚动区上沿裁掉
    val scrollState = rememberScrollState()
    var revealTopPx by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(vm.answered) {
        if (vm.answered) {
            kotlinx.coroutines.delay(150) // 等面板完成布局
            val target = (revealTopPx - 8f).coerceAtLeast(0f)
            if (vm.reduceMotion) scrollState.scrollTo(target.toInt()) else scrollState.animateScrollTo(target.toInt())
        }
    }
    Column(modifier = modifier) {
        Column(modifier = Modifier.weight(1f).overScrollVertical().scrollEndHaptic().verticalScroll(scrollState).padding(bottom = 8.dp)) {
            OptionsSection(vm, question)
            Spacer(Modifier.height(if (wide) 8.dp else 10.dp))
            ItemsRow(vm, question)
            if (vm.answered && vm.outcome != null) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { revealTopPx = it.positionInParent().y }
                ) {
                    RevealPanel(vm, question, vm.outcome!!, audioState)
                }
            }
        }
        if (vm.answered) {
            Spacer(Modifier.height(6.dp))
            GoldButton(
                text = if (run.isLast || vm.outcome?.summary != null) "查看结算" else "下一题",
                onClick = { vm.next() },
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                height = if (wide) 54 else 58,
            )
        } else {
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun HudRow(vm: GameViewModel, run: Run, ringProgress: Float, ringColor: Color) {
    val urgent = !vm.answered && vm.started && vm.countdownMs <= 5000L
    val hot = run.streak > 0
    val num = if (vm.started) ((vm.countdownMs + 999) / 1000).coerceAtLeast(0).toString() else (Scoring.QUESTION_TIME_MS / 1000).toString()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // ── 左：连击 ──
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("连击", color = Palette.TextSecondary, fontSize = 10.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "×${run.streak}",
                        color = if (hot) Palette.Warning else Palette.TextSecondary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }

        // ── 中：倒计时圆环 ──
        Box(contentAlignment = Alignment.Center) {
            CountdownRing(
                progress = ringProgress,
                color = ringColor,
                modifier = Modifier.size(74.dp),
                stroke = 5.dp,
            )
            Text(
                num,
                color = if (!vm.started) Palette.TextTertiary else ringColor,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
            )
        }

        // ── 右：得分 ──
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                if (run.review) "复习局" else "得分",
                color = Palette.TextSecondary,
                fontSize = 10.sp,
            )
            if (run.review) {
                Text("—", color = Palette.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)
            } else {
                ScorePopText(score = run.score, review = false, trigger = run.score)
            }
        }
    }
}


@Composable
private fun HudCell(modifier: Modifier = Modifier, label: String, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.Surface)
            .border(1.dp, Palette.Stroke, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(label, color = Palette.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun ScorePopText(score: Int, review: Boolean, trigger: Int) {
    val reduce = vmReduceMotion()
    val scale = remember { Animatable(1f) }
    var last by remember { mutableStateOf(trigger) }
    LaunchedEffect(trigger) {
        if (trigger != last && !reduce) {
            scale.snapTo(1f)
            scale.animateTo(1.18f, tween(160, easing = FastOutSlowInEasing))
            scale.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
        last = trigger
    }
    val mod = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }
    if (review) {
        Text(text = "—", color = Palette.TextPrimary, style = StageType.numericLarge, modifier = mod)
    } else {
        // 分数滚动到位，而不是瞬间跳变——「我挣到了这些分」而不是「后台刷新了」
        RollingNumber(
            value = score,
            style = StageType.numericLarge,
            color = Palette.TextPrimary,
            modifier = mod,
            durationMs = if (reduce) 0 else StageMotion.CountUp,
        )
    }
}

@Composable
private fun vmReduceMotion(): Boolean = LocalReduceMotion.current

@Composable
private fun OptionsSection(vm: GameViewModel, question: Question) {
    val single = androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val singleCols = maxWidth < 560.dp
        val opts = question.options
        val rows = if (singleCols) opts.indices.map { listOf(it) } else opts.indices.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { i ->
                        OptionCard(
                            index = i,
                            text = opts[i],
                            vm = vm,
                            question = question,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (row.size == 1 && !singleCols) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun OptionCard(index: Int, text: String, vm: GameViewModel, question: Question, modifier: Modifier = Modifier) {
    val haptics = rememberStageHaptics()
    val reduceMotion = vmReduceMotion()
    val phase = vm.phase
    val answered = phase == GamePhase.ANSWERED
    val revealed = phase == GamePhase.REVEALED || answered
    val eliminated = index in vm.eliminated
    val isCorrect = answered && index == question.correctIndex
    val isChosen = answered && index == vm.chosenIndex
    val outcome = vm.outcome
    val shape = RoundedCornerShape(20.dp)

    val borderColor: Color
    val bgColor: Color
    val letterBg: Color
    val letterColor: Color
    val contentColor: Color
    when {
        isCorrect -> {
            borderColor = Palette.Success.copy(alpha = 0.75f); bgColor = Palette.SuccessSoft
            letterBg = Palette.Success; letterColor = Color(0xFF052313); contentColor = Palette.TextPrimary
        }
        isChosen -> {
            borderColor = Palette.Danger.copy(alpha = 0.75f); bgColor = Palette.DangerSoft
            letterBg = Palette.Danger; letterColor = Color(0xFF2B0606); contentColor = Palette.TextPrimary
        }
        answered -> {
            borderColor = Palette.Stroke; bgColor = Palette.Surface
            letterBg = Palette.SurfaceHigh; letterColor = Palette.TextTertiary; contentColor = Palette.TextTertiary
        }
        revealed -> {
            borderColor = Palette.Stroke; bgColor = Palette.SurfaceHigh
            letterBg = Palette.SurfaceHigh; letterColor = Palette.TextSecondary; contentColor = Palette.TextPrimary
        }
        else -> {
            borderColor = Palette.Stroke; bgColor = Palette.Surface
            letterBg = Palette.SurfaceHigh; letterColor = Palette.TextTertiary; contentColor = Palette.TextTertiary
        }
    }
    val clickable = revealed && !answered && !eliminated
    val letter = listOf("A", "B", "C", "D", "E", "F").getOrElse(index) { "?" }
    Row(
        modifier = modifier
            .graphicsLayer {
                val alpha = when {
                    eliminated && !answered -> 0.35f
                    eliminated && answered && !isCorrect && !isChosen -> 0.35f
                    answered && !isCorrect && !isChosen -> 0.45f
                    else -> 1f
                }
                this.alpha = alpha
            }
            .clip(shape)
            .background(bgColor, shape)
            .border(1.dp, borderColor, shape)
            .then(
                if (clickable) {
                    Modifier.stageClickable(scaleTo = 0.975f) {
                        // 用语义化震动：两者都是「短促但能摸出区别」的波形，
                        // 答对两段上挑、答错一记闷响，闭眼也能分辨
                        if (index == question.correctIndex) haptics.correct() else haptics.wrong()
                        vm.chooseOption(index)
                    }
                } else Modifier
            )
            // 答对弹一下、选错抖两下：把结果「演」出来，而不只是换颜色
            .then(
                when {
                    isCorrect -> Modifier.pop(trigger = if (answered) 1 else 0, enabled = !reduceMotion)
                    isChosen -> Modifier.shake(trigger = if (answered) 1 else 0, enabled = !reduceMotion)
                    else -> Modifier
                },
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier.size(30.dp).clip(CircleShape).background(letterBg).border(1.dp, Palette.Stroke, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(letter, color = letterColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Box(modifier = Modifier.weight(1f)) {
            if (revealed) {
                Text(
                    text = text,
                    color = contentColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (eliminated && !answered) TextDecoration.LineThrough else null,
                )
            } else {
                MaskPlaceholder(vm.phase)
            }
        }
        val mark = when {
            isCorrect -> "✓"
            isChosen -> "✕"
            else -> ""
        }
        if (mark.isNotEmpty()) {
            Text(
                mark,
                color = if (isCorrect) Palette.Success else Palette.Danger,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.width(22.dp),
                textAlign = TextAlign.Center,
            )
        } else if (!revealed) {
            Text("?", color = Palette.TextTertiary, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp), textAlign = TextAlign.Center)
        } else {
            Spacer(Modifier.width(22.dp))
        }
    }
}

@Composable
private fun MaskPlaceholder(phase: GamePhase) {
    val reduce = vmReduceMotion()
    val transition = rememberInfiniteTransition(label = "mask")
    val alpha by transition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "maskAlpha",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Palette.Mint.copy(alpha = if (reduce) 0.18f else alpha)),
            )
        }
    }
}

private fun itemEnabled(vm: GameViewModel, item: Item): Boolean {
    if (vm.answered || item in vm.itemsUsed) return false
    return when (item) {
        Item.FIFTY -> vm.revealed
        Item.HINT -> true
        Item.EXTEND -> vm.started && !vm.revealed
    }
}

@Composable
private fun ItemsRow(vm: GameViewModel, question: Question) {
    val haptics = rememberStageHaptics()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Item.entries.forEach { item ->
            val enabled = itemEnabled(vm, item)
            val used = item in vm.itemsUsed
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (enabled) Palette.SurfaceHigh else Palette.SurfaceSunken, shape)
                    .border(1.dp, if (enabled) Palette.Stroke else Palette.Stroke, shape)
                    .then(if (enabled) Modifier.stageClickable(scaleTo = 0.95f) { haptics.select(); vm.useItem(item) } else Modifier)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .graphicsLayer { alpha = if (enabled) 1f else 0.45f },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(item.label, color = if (enabled) Palette.TextPrimary else Palette.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    if (used) "已用" else "-${item.cost}",
                    color = if (used) Palette.TextTertiary else Palette.Mint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RevealPanel(vm: GameViewModel, question: Question, outcome: AnswerOutcome, audioState: AudioController.State) {
    val uriHandler = LocalUriHandler.current
    val haptics = rememberStageHaptics()
    val song = outcome.question.song
    val review = outcome.review
    val correct = outcome.correct
    val resultColor = if (correct) Palette.Success else if (outcome.timedOut) Palette.Warning else Palette.Danger
    val resultText = if (review) {
        if (correct) (if (outcome.movedOut > 0) "✓ 答对了 · 已移出错题本" else "✓ 答对了") else if (outcome.timedOut) "⏰ 超时未答" else "✕ 答错了"
    } else {
        if (correct) "✓ 答对了  +${outcome.scoreDelta} 分" else if (outcome.timedOut) "⏰ 超时未答" else "✕ 答错了"
    }
    val state by vm.gameState.collectAsState()
    val favorite = state.favorites.any { it.key == song.songKey }
    val bd = outcome.breakdown
    val chorusLen = (question.chorusSeconds * 1000).toLong().coerceAtLeast(1000L)
    val chorusPos = if (vm.playMode == PlayMode.CHORUS) audioState.positionMs.coerceIn(0L, audioState.rangeLengthMs.takeIf { it > 0 } ?: chorusLen) else 0L
    val chorusRange = if (vm.playMode == PlayMode.CHORUS && audioState.rangeLengthMs > 0) audioState.rangeLengthMs else chorusLen
    val chorusProgress = (chorusPos.toFloat() / chorusRange).coerceIn(0f, 1f)
    val chorusPlaying = vm.playMode == PlayMode.CHORUS && audioState.phase == AudioController.Phase.PLAYING
    // 与顶部舞台同款的小唱片：高潮回放时转动
    val miniAngle = rememberVinylAngle(spinning = chorusPlaying, degPerSec = 360f / 4.2f)

    StagePanel(modifier = Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        // ── 头部：唱片 + 歌名信息 + 双平台入口（右上角） ──
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier.size(70.dp).background(
                        Brush.radialGradient(listOf(Palette.Mint.copy(alpha = 0.18f), Color.Transparent)),
                        CircleShape,
                    ),
                )
                MiniVinyl(coverUrl = song.coverUrl, angleDeg = miniAngle, size = 62.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(resultText, color = resultColor, fontSize = 19.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(2.dp))
                // 猜歌名时歌名本身就是答案，直接显示；
                // 猜歌手/猜年代时答案不是歌名，答错才补一行「正确答案：xx」，
                // 答对时答案已经在选项里高亮过，不再重复。
                Text(
                    song.title,
                    color = Palette.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!correct && question.mode != GameMode.TITLE) {
                    Text(
                        "${question.mode.label}答案：${question.correctAnswer}",
                        color = Palette.MintBright,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text(
                    listOfNotNull(song.artist, song.album.takeIf { it.isNotBlank() }, song.releaseYear?.let { "$it" }).joinToString(" · "),
                    color = Palette.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            val hasNetease = song.externalUrl.isNotBlank()
            val hasQq = song.qqMusicUrl.isNotBlank()
            if (hasNetease || hasQq) {
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Top) {
                    if (hasNetease) {
                        FullVersionButton(
                            provider = FullVersionButtonProvider.NETEASE,
                            haptics = haptics,
                            onClick = { runCatching { uriHandler.openUri(song.externalUrl) } },
                        )
                    }
                    if (hasQq) {
                        FullVersionButton(
                            provider = FullVersionButtonProvider.QQMUSIC,
                            haptics = haptics,
                            onClick = { runCatching { uriHandler.openUri(song.qqMusicUrl) } },
                        )
                    }
                }
            }
        }

        // ── 收藏 + 得分拆解（一行流式） ──
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = { haptics.select(); vm.toggleFavorite(song) }, modifier = Modifier.size(36.dp)) {
                Icon(
                    painter = painterResource(if (favorite) R.drawable.icon_08_heart else R.drawable.icon_35_heart_pink),
                    contentDescription = if (favorite) "取消收藏" else "收藏",
                    tint = if (favorite) Palette.Danger else Palette.TextSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (review) {
                    BreakdownChip("复习局 · 不计分", Palette.MintBright, Palette.MintSoft)
                    if (outcome.movedOut > 0) BreakdownChip("移出错题本 +1", Palette.Success, Palette.SuccessSoft)
                } else {
                    if (correct) {
                        BreakdownChip("基础分 +${bd.base}", Palette.Success, Palette.SuccessSoft)
                        BreakdownChip("时间奖励 +${bd.timeBonus}", Palette.Success, Palette.SuccessSoft)
                        if (bd.streakBonus > 0) BreakdownChip("连对加分 +${bd.streakBonus}", Palette.Success, Palette.SuccessSoft)
                        if (bd.replayPenalty > 0) BreakdownChip("重听 -${bd.replayPenalty}", Palette.Danger, Palette.DangerSoft)
                        if (bd.itemPenalty > 0) BreakdownChip("道具 -${bd.itemPenalty}", Palette.Danger, Palette.DangerSoft)
                        BreakdownChip("本题 +${outcome.scoreDelta}", Palette.MintBright, Palette.MintSoft)
                    } else {
                        if (bd.itemPenalty > 0) BreakdownChip("道具 -${bd.itemPenalty}", Palette.Danger, Palette.DangerSoft)
                        BreakdownChip("本题 +0", Palette.MintBright, Palette.MintSoft)
                    }
                }
            }
        }

        // ── 高潮回放：歌词窗 + 进度条 + 控制按钮 ──
        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Palette.SurfaceHigh))
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("高潮回放", color = Palette.TextSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("${formatClock(chorusPos)} / ${formatClock(chorusRange)}", color = Palette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        // 歌词窗：当前行居中高亮，随回放滚动（无歌词的试听源自动折叠）
        if (question.lyrics.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            LyricRoller(
                lines = question.lyrics,
                currentMs = (question.chorusStartSec * 1000).toLong() + chorusPos,
            )
        }
        Spacer(Modifier.height(6.dp))
        StageSeekBar(
            progress = chorusProgress,
            onSeek = { vm.seekChorus(it) },
            enabled = vm.playMode == PlayMode.CHORUS,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            GhostButton(
                text = "5 秒",
                onClick = { vm.nudgeChorus(-5000L) },
                height = 46,
                insideH = 12,
                insideV = 6,
                cornerRadius = 23,
                leadingIcon = MiuixIcons.Symbol.ChevronBackward,
                modifier = Modifier.weight(1f),
            )
            when {
                vm.playMode != PlayMode.CHORUS || audioState.phase == AudioController.Phase.PREPARING -> {
                    GoldButton(
                        text = "…",
                        onClick = {},
                        enabled = false,
                        height = 46,
                        insideH = 12,
                        insideV = 6,
                        cornerRadius = 23,
                        modifier = Modifier.weight(1.15f),
                    )
                }
                else -> {
                    val label = if (chorusPlaying) "暂停" else if (audioState.phase == AudioController.Phase.ENDED) "重播" else "播放"
                    GoldButton(
                        text = label,
                        onClick = { vm.toggleChorus() },
                        height = 46,
                        insideH = 12,
                        insideV = 6,
                        cornerRadius = 23,
                        modifier = Modifier.weight(1.15f),
                    )
                }
            }
            GhostButton(
                text = "5 秒",
                onClick = { vm.nudgeChorus(5000L) },
                height = 46,
                insideH = 12,
                insideV = 6,
                cornerRadius = 23,
                trailingIcon = MiuixIcons.Symbol.ChevronForward,
                modifier = Modifier.weight(1f),
            )
        }
        if (audioState.phase == AudioController.Phase.PREPARING && vm.playMode == PlayMode.CHORUS) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                InfiniteProgressIndicator(modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("正在缓冲高潮片段…", color = Palette.TextSecondary, fontSize = 12.sp)
            }
        }
    }
}

/** 揭晓卡右上角的完整版外链入口：网易云 / QQ 音乐各自独立的品牌图标按钮 */
private enum class FullVersionButtonProvider(val label: String) {
    NETEASE("网易云"),
    QQMUSIC("QQ音乐"),
}

@Composable
private fun FullVersionButton(provider: FullVersionButtonProvider, haptics: StageHaptics, onClick: () -> Unit) {
    val label = provider.label
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .stageClickable(scaleTo = 0.9f) { haptics.select(); onClick() }
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    when (provider) {
                        FullVersionButtonProvider.NETEASE -> Color(0xFFE8382F).copy(alpha = 0.16f)
                        FullVersionButtonProvider.QQMUSIC -> Color(0xFFFFD400)
                    },
                )
                .border(
                    1.dp,
                    when (provider) {
                        FullVersionButtonProvider.NETEASE -> Color(0xFFE8382F).copy(alpha = 0.5f)
                        FullVersionButtonProvider.QQMUSIC -> Color(0xFFFFD400)
                    },
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            when (provider) {
                FullVersionButtonProvider.NETEASE -> Icon(
                    painter = painterResource(id = R.drawable.ic_netease_cloud_music),
                    contentDescription = "在网易云音乐听完整版",
                    tint = Color(0xFFFF5B4E),
                    modifier = Modifier.size(24.dp),
                )
                FullVersionButtonProvider.QQMUSIC -> Text(
                    text = "♪",
                    color = Color(0xFF00A866),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    style = TextStyle(fontWeight = FontWeight.Black),
                    modifier = Modifier.offset(y = (-1).dp),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = Palette.TextTertiary,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun BreakdownChip(text: String, color: Color, bg: Color) {
    Text(
        text = text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    )
}

// ============================================================
// 结算页
// ============================================================
@Composable
private fun SummaryContent(vm: GameViewModel, run: Run) {
    val summary: RunSummary = vm.summary ?: return
    val reduce = vm.reduceMotion || LocalReduceMotion.current
    val uriHandler = LocalUriHandler.current
    val state by vm.gameState.collectAsState()
    val favorites = remember(state.favorites) { state.favorites.map { it.key }.toSet() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Palette.BgTop, Palette.BgBottom, Color(0xFFEFFBF7)))),
    ) {
        val wide = maxWidth >= 1024.dp && maxWidth > maxHeight
        val grade = gradeOf(summary.correct, summary.total)

        val left: @Composable () -> Unit = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (summary.review) {
                    StampSeal(letter = "复", word = "复习完成", color = Palette.Success)
                    SummaryBadge("复习局 · 不计分", Palette.Warning, Palette.WarningSoft)
                    Spacer(Modifier.height(8.dp))
                    Text("答对 ${summary.correct} / ${summary.total}", color = Palette.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("移出错题本 ", color = Palette.TextSecondary, fontSize = 15.sp)
                        Text("${summary.movedOut}", color = Palette.Mint, fontSize = 40.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 4.dp))
                        Text(" 首", color = Palette.TextSecondary, fontSize = 15.sp)
                    }
                    if (summary.movedOutSongs.isNotEmpty()) {
                        Text("已移出：${summary.movedOutSongs.joinToString("、")}", color = Palette.TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp))
                    } else {
                        Text("答对错题后会自动移出错题本；没答对的题继续留在本里。", color = Palette.TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp))
                    }
                } else {
                    // 等级徽章：新素材里的 3D 徽章（S 皇冠 / A 金牌 / B 金星 / C 铜星 / D 鼓励礼盒）
                    val badgeRes = when (grade.first) {
                        "S" -> R.drawable.badge_15_crown_gold_big
                        "A" -> R.drawable.badge_03_medal_gold
                        "B" -> R.drawable.badge_05_star_gold
                        "C" -> R.drawable.badge_07_star_bronze
                        else -> R.drawable.badge_25_gift_pastel
                    }
                    Image(
                        painter = painterResource(badgeRes),
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    StampSeal(letter = grade.first, word = grade.second)
                    SummaryBadge("${summary.label} · ${summary.difficulty.label}", Palette.MintBright, Palette.MintSoft)
                    Spacer(Modifier.height(8.dp))
                    Text("本局得分", color = Palette.TextSecondary, fontSize = 11.sp, letterSpacing = 2.sp)
                    CountUpScore(target = summary.score, color = Palette.Mint, fontSize = 72.sp)
                    if (summary.isNewBest) {
                        Spacer(Modifier.height(4.dp))
                        val pulse = rememberInfiniteTransition(label = "newbest")
                        val sc by pulse.animateFloat(1f, 1.05f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "bestPulse")
                        Text(
                            "★ NEW BEST · 刷新最佳单局",
                            color = Palette.OnMint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .graphicsLayer { if (!reduce) { scaleX = sc; scaleY = sc } }
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(Palette.Mint, Palette.MintBright)))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("答对 ${summary.correct} / ${summary.total} · 正确率 ${if (summary.total > 0) summary.correct * 100 / summary.total else 0}%", color = Palette.TextSecondary, fontSize = 14.sp)
                }
            }
        }

        val songsList: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                songsListItems(vm, summary, favorites, uriHandler)
            }
        }

        val actions: @Composable () -> Unit = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                GhostButton(text = "回首页", onClick = { vm.quitRun() }, modifier = Modifier.weight(1f), height = 56)
                GoldButton(text = "再来一局", onClick = { vm.playAgain() }, modifier = Modifier.weight(1f), height = 56)
            }
        }

        if (wide) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 18.dp)) {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    Box(modifier = Modifier.weight(0.36f).fillMaxHeight(), contentAlignment = Alignment.Center) { left() }
                    Column(modifier = Modifier.weight(0.64f).fillMaxHeight()) {
                        Text("本局歌曲", color = Palette.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) { songsList() }
                    }
                }
                actions()
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.height(14.dp))
                    left()
                    Spacer(Modifier.height(16.dp))
                    Text("本局歌曲", color = Palette.TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                    songsList()
                    Spacer(Modifier.height(10.dp))
                }
                actions()
            }
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
}

@Composable
private fun SummaryBadge(text: String, color: Color, bg: Color) {
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Composable
private fun songsListItems(vm: GameViewModel, summary: RunSummary, favorites: Set<String>, uriHandler: androidx.compose.ui.platform.UriHandler) {
    summary.songs.forEach { item ->
        key(item.song.songKey) {
            SongRow(
                song = item.song,
                playing = vm.previewKey == item.song.songKey,
                loading = vm.previewLoadingKey == item.song.songKey,
                favorite = item.song.songKey in favorites,
                verdict = item.correct,
                onPreview = { vm.togglePreview(item.song, null) },
                onFavorite = { vm.toggleFavorite(item.song) },
                onOpen = item.song.externalUrl.takeIf { it.isNotBlank() }?.let { url -> { runCatching { uriHandler.openUri(url) } } },
            )
        }
    }
}

private fun gradeOf(correct: Int, total: Int): Pair<String, String> {
    val ratio = if (total > 0) correct.toFloat() / total else 0f
    return when {
        ratio >= 0.9f -> "S" to "天籁之音"
        ratio >= 0.7f -> "A" to "金曲达人"
        ratio >= 0.5f -> "B" to "资深歌迷"
        ratio >= 0.3f -> "C" to "入门听众"
        else -> "D" to "再接再厉"
    }
}
