package com.xune.guesssong.ui

import android.content.Context
import android.media.MediaPlayer
import androidx.annotation.RawRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.PlayMode
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.audio.AudioController
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.game.AnswerOutcome
import com.xune.guesssong.game.Item
import com.xune.guesssong.game.Question
import com.xune.guesssong.game.Run
import com.xune.guesssong.game.RunSummary
import com.xune.guesssong.game.SummarySong
import com.xune.guesssong.ui.design.DarkSummary
import com.xune.guesssong.ui.design.LightMintPage
import com.xune.guesssong.ui.design.Palette
import com.xune.guesssong.ui.design.PinkPage
import com.xune.guesssong.ui.design.StageDark
import com.xune.guesssong.ui.design.rememberStageHaptics
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import kotlin.math.abs

// ============================================================
// 入口：答题舞台 / 答对了 / 答错了 / 结算 四个场景
// ============================================================

@Composable
fun GameScreen(vm: GameViewModel) {
    val run = vm.run
    if (run == null) {
        LaunchedEffect(Unit) { vm.navigate(Screen.Home) }
        return
    }
    val question = run.current
    val audioState by vm.audio.state.collectAsState()
    if (vm.showSummary) {
        SummaryPage(vm, run)
    } else if (vm.answered && vm.outcome != null) {
        val outcome = vm.outcome!!
        if (outcome.correct) {
            CorrectPage(vm, run, outcome.question, outcome, audioState)
        } else {
            WrongPage(vm, run, outcome.question, outcome)
        }
    } else {
        QuizStage(vm, run, question, audioState)
    }
}

private fun formatClock(ms: Long): String {
    val total = (ms.coerceAtLeast(0) / 1000)
    return "%d:%02d".format(total / 60, total % 60)
}

/** 极简音效播放：一次一个实例，播完释放；任何失败都静默（无音效不影响游戏） */
private object StageSound {
    private var player: MediaPlayer? = null

    fun play(context: Context, @RawRes res: Int) {
        runCatching {
            player?.release()
            val mp = MediaPlayer.create(context.applicationContext, res) ?: return
            mp.setOnCompletionListener { done ->
                runCatching { done.release() }
                if (player === done) player = null
            }
            player = mp
            mp.start()
        }
    }
}

/** 播放 assets/lottie 下的动画；iterations 传 1（一次）或 LottieConstants.IterateForever */
@Composable
private fun RawLottie(
    asset: String,
    modifier: Modifier = Modifier,
    iterations: Int = 1,
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset(asset))
    val progress by animateLottieCompositionAsState(composition = composition, iterations = iterations)
    LottieAnimation(composition = composition, progress = { progress }, modifier = modifier, contentScale = ContentScale.Fit)
}

/** 缎带标题：中间带文字的燕尾缎带（答对了 / 答错了 / 挑战完成） */
@Composable
private fun RibbonTitle(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    fontSize: Int = 22,
    brush: Brush = Brush.horizontalGradient(listOf(Color(0xFF3ED7B8), Color(0xFF12A48C))),
) {
    Box(modifier = modifier.width(240.dp).height(56.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val band = h * 0.66f
            val top = (h - band) / 2f
            val notch = band * 0.30f
            val path = Path().apply {
                moveTo(0f, top)
                lineTo(w, top)
                lineTo(w - notch, top + band / 2f)
                lineTo(w, top + band)
                lineTo(0f, top + band)
                lineTo(notch, top + band / 2f)
                close()
            }
            drawPath(path, brush)
        }
        Text(text, color = textColor, fontSize = fontSize.sp, fontWeight = FontWeight.Black)
    }
}

// ============================================================
// 答题舞台（深青底 · 唱片居中 · 倒计时环）
// ============================================================

@Composable
private fun QuizStage(
    vm: GameViewModel,
    run: Run,
    question: Question,
    audioState: AudioController.State,
) {
    val reduce = vm.reduceMotion || LocalReduceMotion.current
    val playing = vm.playMode == PlayMode.CLIP && audioState.phase == AudioController.Phase.PLAYING
    val haptics = rememberStageHaptics()
    LaunchedEffect(vm.streakBurst) { if (vm.streakBurst > 0) haptics.combo() }
    LaunchedEffect(vm.timeoutSignal) { if (vm.timeoutSignal > 0) haptics.timeout() }

    var introActive by remember { mutableStateOf(false) }
    var introNumber by remember { mutableIntStateOf(0) }
    LaunchedEffect(introActive) {
        if (introActive) {
            for (n in 3 downTo 1) {
                introNumber = n
                kotlinx.coroutines.delay(620)
            }
            introNumber = 0
            kotlinx.coroutines.delay(160)
            introActive = false
            vm.playClip()
        }
    }

    val urgent = !vm.answered && vm.started && vm.countdownMs <= 5000L
    val warn = !vm.answered && vm.started && vm.countdownMs in 5001L..8000L
    val ringColor = when {
        urgent -> Color(0xFFFF7C8C)
        warn -> StageDark.Gold
        else -> StageDark.Mint
    }
    val ringProgress = if (vm.started) (vm.countdownMs.toFloat() / Scoring.QUESTION_TIME_MS).coerceIn(0f, 1f) else 1f
    val angle = rememberVinylAngle(spinning = playing)
    val seconds = if (vm.started) ((vm.countdownMs + 999) / 1000).coerceAtLeast(0).toString() else (Scoring.QUESTION_TIME_MS / 1000).toString()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StageDark.background)
            .onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && vm.revealed && !vm.answered && !vm.isPaused && !introActive) {
                    val idx = when (e.key) {
                        Key.One, Key.A -> 0
                        Key.Two, Key.B -> 1
                        Key.Three, Key.C -> 2
                        Key.Four, Key.D -> 3
                        else -> -1
                    }
                    if (idx in 0 until question.options.size && idx !in vm.eliminated) {
                        haptics.select()
                        vm.chooseOption(idx)
                        true
                    } else false
                } else false
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp),
        ) {
            // ── 顶栏：退出 / 题号 / 暂停 ──
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(42.dp).stageClickable(scaleTo = 0.9f) { vm.askQuit() },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(22.dp)) {
                        val w = size.width
                        val h = size.height
                        val sw = 3.2.dp.toPx()
                        drawLine(Color.White.copy(alpha = 0.92f), Offset(w * 0.64f, h * 0.08f), Offset(w * 0.26f, h * 0.5f), sw, cap = StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = 0.92f), Offset(w * 0.26f, h * 0.5f), Offset(w * 0.64f, h * 0.92f), sw, cap = StrokeCap.Round)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        if (run.endless) "第 ${run.index + 1} 题" else "第 ${run.index + 1} / ${run.total} 题",
                        color = StageDark.Text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (run.review) {
                        Text("复习局 · 不计分", color = StageDark.Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    } else if (run.label.isNotBlank() && run.label != "每日挑战" && run.label != "无尽模式") {
                        Text(run.label, color = StageDark.Faint, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (vm.started) Color(0xFF6FE3CC) else Color(0x556FE3CC))
                        .stageClickable(scaleTo = 0.92f) { if (vm.started && !vm.answered) vm.pauseGame() },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.width(4.5.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF0A4A52)))
                        Box(Modifier.width(4.5.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF0A4A52)))
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            ) {
            // ── HUD：连击 / 倒计时环 / 得分 ──
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    if (run.streak > 0) {
                        RawLottie(
                            asset = "lottie/lottie_03_streak_flame.json",
                            modifier = Modifier.size(30.dp),
                            iterations = LottieConstants.IterateForever,
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.badge_36_crown_small),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp).graphicsLayer { alpha = 0.45f },
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text("连击", color = StageDark.Sub, fontSize = 10.sp)
                        Text(
                            "×${run.streak}",
                            color = if (run.streak > 0) StageDark.Gold else StageDark.Sub,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Box(contentAlignment = Alignment.Center) {
                    CountdownRing(
                        progress = ringProgress,
                        color = ringColor,
                        modifier = Modifier.size(80.dp),
                        stroke = 5.dp,
                    )
                    Text(seconds, color = if (!vm.started) StageDark.Sub else ringColor, fontSize = 28.sp, fontWeight = FontWeight.Black)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(if (run.review) "复习局" else "得分", color = StageDark.Sub, fontSize = 10.sp)
                    if (run.review) {
                        Text("—", color = StageDark.Text, fontSize = 21.sp, fontWeight = FontWeight.Black)
                    } else {
                        ScoreBumpText(run.score)
                    }
                }
            }

            // ── 唱片舞台 ──
            Box(
                modifier = Modifier.fillMaxWidth().height(250.dp),
                contentAlignment = Alignment.Center,
            ) {
                val vinyl = 198.dp
                Box(
                    modifier = Modifier
                        .size(vinyl * 1.30f)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(StageDark.Mint.copy(alpha = 0.20f), StageDark.Mint.copy(alpha = 0.06f), Color.Transparent),
                            ),
                        ),
                )
                // 唱片外圈光环：薄荷色扫掠渐变描边，像舞台灯打在唱片边缘
                Canvas(Modifier.size(vinyl * 1.16f)) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                StageDark.Mint.copy(alpha = 0.0f),
                                StageDark.Mint.copy(alpha = 0.55f),
                                StageDark.Mint.copy(alpha = 0.06f),
                                StageDark.Mint.copy(alpha = 0.45f),
                                StageDark.Mint.copy(alpha = 0.0f),
                            ),
                        ),
                        style = Stroke(width = 2.2.dp.toPx()),
                    )
                }
                Image(
                    painter = painterResource(R.drawable.element_05_vinyl_record_big),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(vinyl).graphicsLayer { rotationZ = angle },
                )
                val cover = question.song.coverUrl
                Box(
                    modifier = Modifier
                        .size(vinyl * 0.42f)
                        .clip(CircleShape)
                        .background(Color(0xFF0D474F))
                        .border(2.dp, Color(0x66FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (cover.isNotBlank()) {
                        RemoteImage(url = cover, modifier = Modifier.fillMaxSize().clip(CircleShape), contentDescription = "歌曲封面")
                    } else {
                        Text("♪", color = StageDark.Sub, fontSize = 30.sp)
                    }
                }
            }

            WaveformBars(
                active = playing || (vm.playMode == PlayMode.CHORUS && audioState.phase == AudioController.Phase.PLAYING),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 60.dp).height(22.dp),
                barCount = 30,
                color = StageDark.Mint,
            )
            Spacer(Modifier.height(6.dp))

            // ── 舞台操作药丸 ──
            if (!vm.started) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF6FE6CF), Color(0xFF22B99F))))
                        .stageClickable(scaleTo = 0.96f) { if (!introActive) introActive = true }
                        .padding(horizontal = 30.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.icon_02_play), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("开始听歌", color = Color(0xFF043D37), fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StagePill(if (vm.replays > 0) "重听 -15 ×${vm.replays}" else "重听 -15") { vm.replayClip() }
                    if (!vm.revealed) {
                        Spacer(Modifier.width(8.dp))
                        StagePill("显示选项") { vm.revealOptions() }
                    }
                    if ((vm.currentQuestion?.sources?.size ?: 0) > 1) {
                        Spacer(Modifier.width(8.dp))
                        StagePill("换音源") { vm.switchSource() }
                    }
                }
            }

            // 提示 / 音源 / 错误
            vm.hintInfo?.let { h ->
                Spacer(Modifier.height(6.dp))
                Text(
                    "提示 · 歌手 ${h.artist} · ${h.year?.let { "$it 年" } ?: "年份未知"}",
                    color = StageDark.Gold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x26F6C453))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
            if (vm.sourceLine.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(vm.sourceLine, color = StageDark.Faint, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            vm.playbackError?.let { err ->
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("音源不可用：$err", color = Color(0xFFFF9AA6), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(text = "重试", onClick = { vm.retryPlayback() })
                }
            }
            if (vm.stageHint.isNotBlank() && vm.started && !vm.revealed) {
                Spacer(Modifier.height(2.dp))
                Text(
                    vm.stageHint,
                    color = StageDark.Sub,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(6.dp))
            ItemRowDark(vm)
            Spacer(Modifier.height(6.dp))
            OptionsDark(vm, question)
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
private fun CircleGlyph(
    iconRes: Int,
    label: String,
    modifier: Modifier = Modifier,
    bg: Color = Color(0x1FFFFFFF),
    border: Color = Color(0x33FFFFFF),
    tintAlpha: Float = 1f,
    size: Dp = 42.dp,
    square: Boolean = false,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    val shape = if (square) RoundedCornerShape(14.dp) else CircleShape
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .stageClickable(scaleTo = 0.92f) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = label,
            contentScale = ContentScale.Fit,
            colorFilter = tint?.let { ColorFilter.tint(it) },
            modifier = Modifier.size(size * 0.52f).graphicsLayer { alpha = tintAlpha },
        )
    }
}

@Composable
private fun StagePill(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x1FFFFFFF))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(50))
            .stageClickable(scaleTo = 0.95f) { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(text, color = StageDark.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ScoreBumpText(score: Int) {
    val reduce = LocalReduceMotion.current
    val scale = remember { Animatable(1f) }
    var last by remember { mutableIntStateOf(score) }
    LaunchedEffect(score) {
        if (score != last && !reduce) {
            scale.snapTo(1f)
            scale.animateTo(1.18f, tween(160, easing = FastOutSlowInEasing))
            scale.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
        last = score
    }
    Text(
        "$score",
        color = StageDark.Text,
        fontSize = 21.sp,
        fontWeight = FontWeight.Black,
        modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
    )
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
                color = StageDark.Gold,
                fontSize = 32.sp,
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

@Composable
private fun IntroCountdownOverlay(number: Int) {
    val pulse = remember { Animatable(0.82f) }
    LaunchedEffect(number) {
        pulse.snapTo(0.82f)
        pulse.animateTo(1.12f, tween(280, easing = FastOutSlowInEasing))
        pulse.animateTo(1f, tween(170))
    }
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xE6062630)).clickable { },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("GET READY", color = StageDark.Mint, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF73F0D5), Color(0xFF21B99F))))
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
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF154C58), Color(0xFF0A2C36))))
                .border(1.dp, Color(0x665BD9C1), RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(R.drawable.icon_03_pause), contentDescription = null, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(5.dp))
            Text("游戏已暂停", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("旋律暂停，状态已为你保存", color = StageDark.Sub, fontSize = 12.sp)
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF68E6D0), Color(0xFF20B99F))))
                    .clickable { onResume() },
                contentAlignment = Alignment.Center,
            ) {
                Text("继续挑战", color = Color(0xFF06443D), fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(9.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x1AFFFFFF))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
                    .clickable { onQuit() },
                contentAlignment = Alignment.Center,
            ) {
                Text("退出本局", color = StageDark.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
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
private fun ItemRowDark(vm: GameViewModel) {
    val haptics = rememberStageHaptics()
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Item.entries.forEach { item ->
            val enabled = itemEnabled(vm, item)
            val used = item in vm.itemsUsed
            val iconRes = when (item) {
                Item.FIFTY -> R.drawable.prop_48_5050
                Item.HINT -> R.drawable.prop_49_singer_year
                Item.EXTEND -> R.drawable.prop_50_extend_time
            }
            val shape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { alpha = if (enabled) 1f else if (used) 0.45f else 0.62f }
                    .clip(shape)
                    .background(if (enabled) Color(0x1CFFFFFF) else Color(0x0DFFFFFF), shape)
                    .border(1.dp, if (enabled) StageDark.Mint.copy(alpha = 0.55f) else Color(0x22FFFFFF), shape)
                    .then(
                        if (enabled) Modifier.stageClickable(scaleTo = 0.95f) { haptics.select(); vm.useItem(item) } else Modifier,
                    )
                    .padding(vertical = 7.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = item.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    item.label,
                    color = if (used) StageDark.Faint else StageDark.Text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (used) "已使用" else "剩余 1 次 · -${item.cost}",
                    color = if (used) StageDark.Faint else StageDark.Gold,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun OptionsDark(vm: GameViewModel, question: Question) {
    val haptics = rememberStageHaptics()
    val revealed = vm.revealed
    val answered = vm.answered
    val letter = listOf("A", "B", "C", "D", "E", "F")
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        question.options.forEachIndexed { index, text ->
            val eliminated = index in vm.eliminated
            val isCorrect = answered && index == question.correctIndex
            val isChosen = answered && index == vm.chosenIndex
            val clickable = revealed && !answered && !eliminated
            val bg: Color
            val border: Color
            val contentColor: Color
            val badgeBg: Color
            val badgeText: Color
            when {
                isCorrect -> {
                    bg = Color(0xFF169E86); border = Color(0xFF6BE6CE); contentColor = Color.White; badgeBg = Color.White.copy(alpha = 0.22f); badgeText = Color.White
                }
                isChosen -> {
                    bg = Color(0xFFCF5E76); border = Color(0xFFFFA1B2); contentColor = Color.White; badgeBg = Color.White.copy(alpha = 0.22f); badgeText = Color.White
                }
                answered -> {
                    bg = Color(0x22FFFFFF); border = Color(0x22FFFFFF); contentColor = StageDark.Faint; badgeBg = Color(0x22FFFFFF); badgeText = StageDark.Faint
                }
                else -> {
                    bg = StageDark.OptionIdle; border = StageDark.OptionBorder; contentColor = StageDark.OptionText; badgeBg = Color(0xFFD6F1EB); badgeText = Color(0xFF128E7A)
                }
            }
            val alpha = when {
                eliminated && !answered -> 0.35f
                eliminated && answered && !isCorrect && !isChosen -> 0.35f
                answered && !isCorrect && !isChosen -> 0.45f
                else -> 1f
            }
            val shape = RoundedCornerShape(50)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { this.alpha = alpha }
                    .clip(shape)
                    .background(bg, shape)
                    .border(1.dp, border, shape)
                    .then(
                        if (clickable) {
                            Modifier.stageClickable(scaleTo = 0.975f) {
                                if (index == question.correctIndex) {
                                    haptics.correct()
                                } else {
                                    haptics.wrong()
                                }
                                vm.chooseOption(index)
                            }
                        } else Modifier,
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(letter.getOrElse(index) { "?" }, color = badgeText, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f)) {
                    if (revealed) {
                        Text(
                            text = text,
                            color = contentColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (eliminated && !answered) TextDecoration.LineThrough else null,
                        )
                    } else {
                        Text("••••••", color = contentColor.copy(alpha = 0.55f), fontSize = 15.sp, letterSpacing = 2.sp)
                    }
                }
                when {
                    isCorrect -> Text("✓", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    isChosen -> Text("✕", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    !revealed -> Text("?", color = contentColor.copy(alpha = 0.65f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================
// 答对了（浅青底 · 皇冠缎带 · 歌曲 + 得分 + 歌词回放）
// ============================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CorrectPage(
    vm: GameViewModel,
    run: Run,
    question: Question,
    outcome: AnswerOutcome,
    audioState: AudioController.State,
) {
    val context = LocalContext.current
    val state by vm.gameState.collectAsState()
    val song = question.song
    val favorite = state.favorites.any { it.key == song.songKey }
    val haptics = rememberStageHaptics()
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(outcome) { StageSound.play(context, R.raw.sound_02_correct) }

    val chorusLen = (question.chorusSeconds * 1000).toLong().coerceAtLeast(1000L)
    val chorusPos = if (vm.playMode == PlayMode.CHORUS) {
        audioState.positionMs.coerceIn(0L, audioState.rangeLengthMs.takeIf { it > 0 } ?: chorusLen)
    } else 0L
    val chorusRange = if (vm.playMode == PlayMode.CHORUS && audioState.rangeLengthMs > 0) audioState.rangeLengthMs else chorusLen
    val chorusProgress = if (vm.playMode == PlayMode.CHORUS) (chorusPos.toFloat() / chorusRange).coerceIn(0f, 1f) else 0f
    val chorusPlaying = vm.playMode == PlayMode.CHORUS && audioState.phase == AudioController.Phase.PLAYING
    val angle = rememberVinylAngle(spinning = chorusPlaying, degPerSec = 90f)

    Box(Modifier.fillMaxSize().background(LightMintPage.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            ) {
                // 皇冠 + 星星 + 缎带
                Box(Modifier.fillMaxWidth().height(100.dp)) {
                    RawLottie(
                        asset = "lottie/lottie_01_correct_crown_stars.json",
                        modifier = Modifier.align(Alignment.TopCenter).size(144.dp),
                    )
                    RibbonTitle(
                        text = "答对了!",
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
                Spacer(Modifier.height(2.dp))

                // 圆形封面 + 薄荷圆环
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(158.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(4.dp, Color(0xFF2BC8AE), CircleShape)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().clip(CircleShape).background(Color(0xFFCDEFE8)),
                            contentAlignment = Alignment.Center,
                        ) {
                            val cover = song.coverUrl
                            if (cover.isNotBlank()) {
                                RemoteImage(url = cover, modifier = Modifier.fillMaxSize().clip(CircleShape), contentDescription = "歌曲封面")
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.element_05_vinyl_record_big),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = angle },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    song.title,
                    color = LightMintPage.Ink,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    listOfNotNull(
                        song.artist,
                        song.album.takeIf { it.isNotBlank() },
                        song.releaseYear?.let { "$it" },
                    ).joinToString(" · "),
                    color = LightMintPage.Muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (question.mode != GameMode.TITLE) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${question.mode.label}：${question.correctAnswer}",
                        color = LightMintPage.Success,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(10.dp))

                // 本题得分 | 连击
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(LightMintPage.Card)
                        .border(1.dp, LightMintPage.Stroke, RoundedCornerShape(22.dp))
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ScoreBlock(
                        label = "本题得分",
                        value = "+${outcome.scoreDelta}",
                        valueColor = LightMintPage.Success,
                        modifier = Modifier.weight(1f),
                    )
                    Box(Modifier.width(1.dp).height(34.dp).background(LightMintPage.Stroke))
                    ScoreBlock(
                        label = "连击",
                        value = "×${run.streak}",
                        valueColor = LightMintPage.Gold,
                        modifier = Modifier.weight(1f),
                    )
                }

                // 得分拆解小药丸
                val bd = outcome.breakdown
                val chips = buildList {
                    if (bd.base > 0) add("基础 +${bd.base}")
                    if (bd.timeBonus > 0) add("时间 +${bd.timeBonus}")
                    if (bd.streakBonus > 0) add("连对 +${bd.streakBonus}")
                    if (bd.replayPenalty > 0) add("重听 -${bd.replayPenalty}")
                    if (bd.itemPenalty > 0) add("道具 -${bd.itemPenalty}")
                }
                if (chips.isNotEmpty() || outcome.movedOut > 0) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        chips.forEach { c ->
                            Text(
                                c,
                                color = LightMintPage.Success,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(LightMintPage.SuccessSoft)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (outcome.movedOut > 0) {
                            Text(
                                "移出错题本 +${outcome.movedOut}",
                                color = LightMintPage.MintDeep,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0x221FC5AA))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 收藏 + 完整版外链
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SmallActionPill(
                        iconRes = if (favorite) R.drawable.icon_08_heart else R.drawable.icon_35_heart_pink,
                        text = if (favorite) "已收藏" else "收藏歌曲",
                        active = favorite,
                        onClick = {
                            haptics.select()
                            val on = vm.toggleFavorite(song)
                            if (on) StageSound.play(context, R.raw.sound_08_favorite_sparkle)
                        },
                    )
                    if (song.externalUrl.isNotBlank()) {
                        SmallActionPill(iconRes = R.drawable.ic_netease_cloud_music, text = "网易云", active = false) {
                            runCatching { uriHandler.openUri(song.externalUrl) }
                        }
                    }
                    if (song.qqMusicUrl.isNotBlank()) {
                        SmallActionPill(iconRes = R.drawable.icon_09_music_note, text = "QQ音乐", active = false) {
                            runCatching { uriHandler.openUri(song.qqMusicUrl) }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 高潮回放（深青小面板：歌词窗 + 进度条 + 控制键）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF0F606C), Color(0xFF083F4B))))
                        .padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Image(painterResource(R.drawable.element_12_equalizer_bars), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("高潮回放", color = StageDark.Sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(
                            "${formatClock(chorusPos)} / ${formatClock(chorusRange)}",
                            color = StageDark.Text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (question.lyrics.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        LyricRoller(
                            lines = question.lyrics,
                            currentMs = (question.chorusStartSec * 1000).toLong() + chorusPos,
                            modifier = Modifier.fillMaxWidth(),
                            visibleRows = 2,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    StageSeekBar(
                        progress = chorusProgress,
                        onSeek = { vm.seekChorus(it) },
                        enabled = vm.playMode == PlayMode.CHORUS,
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayCircleSmall(R.drawable.button_21_prev_track, "后退 5 秒", 42.dp) { vm.nudgeChorus(-5000L) }
                        Spacer(Modifier.width(22.dp))
                        PlayCircleSmall(
                            iconRes = if (chorusPlaying) R.drawable.icon_03_pause else R.drawable.button_22_play_round,
                            label = if (chorusPlaying) "暂停回放" else "播放高潮",
                            size = 54.dp,
                        ) { vm.toggleChorus() }
                        Spacer(Modifier.width(22.dp))
                        PlayCircleSmall(R.drawable.button_23_next_track, "前进 5 秒", 42.dp) { vm.nudgeChorus(5000L) }
                    }
                    if (audioState.phase == AudioController.Phase.PREPARING && vm.playMode == PlayMode.CHORUS) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            InfiniteProgressIndicator(modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("正在缓冲高潮片段…", color = StageDark.Sub, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            PrimaryPillButton(
                text = if (run.isLast || outcome.summary != null) "查看结算" else "下一题  ▶",
                onClick = { vm.next() },
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
}

@Composable
private fun ScoreBlock(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = LightMintPage.Muted, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, color = valueColor, fontSize = 22.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun SmallActionPill(
    iconRes: Int,
    text: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (active) LightMintPage.SuccessSoft else Color.White)
            .border(1.dp, if (active) LightMintPage.Mint else LightMintPage.Stroke, shape)
            .stageClickable(scaleTo = 0.96f) { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, color = if (active) LightMintPage.MintDeep else LightMintPage.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PlayCircleSmall(iconRes: Int, label: String, size: Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFF63E0C8), Color(0xFF1DAF97))))
            .stageClickable(scaleTo = 0.92f) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(iconRes), contentDescription = label, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
private fun PrimaryPillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberStageHaptics()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(Color(0xFF68E2CA), Color(0xFF1BAE95))))
            .stageClickable(scaleTo = 0.975f) {
                haptics.submit()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
    }
}

// ============================================================
// 答错了（粉红底 · 哭脸蛋 · 你选择 / 正确答案）
// ============================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WrongPage(
    vm: GameViewModel,
    run: Run,
    question: Question,
    outcome: AnswerOutcome,
) {
    val context = LocalContext.current
    val state by vm.gameState.collectAsState()
    val song = question.song
    val favorite = state.favorites.any { it.key == song.songKey }
    val haptics = rememberStageHaptics()
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(outcome) { StageSound.play(context, R.raw.sound_03_wrong) }

    val chosenText = when {
        outcome.timedOut -> "超时未作答"
        else -> question.options.getOrNull(vm.chosenIndex ?: -1) ?: "—"
    }
    val correctText = question.correctAnswer

    Box(Modifier.fillMaxSize().background(PinkPage.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
        ) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.Center) {
                    RibbonTitle(
                        text = if (outcome.timedOut) "超时了…" else "答错了…",
                        brush = Brush.horizontalGradient(listOf(Color(0xFFF08BA0), Color(0xFFCE4F6C))),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "别灰心，下一题继续加油！",
                    color = PinkPage.Muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(2.dp))
                Image(
                    painter = painterResource(R.drawable.character_16_state_chibi_confused_transparent),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(244.dp),
                )
                Spacer(Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(PinkPage.Card)
                        .border(1.dp, PinkPage.Stroke, RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("你选择", color = PinkPage.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(
                            chosenText,
                            color = PinkPage.RoseDeep,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(2f),
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("正确答案", color = PinkPage.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(
                            correctText,
                            color = LightMintPage.Success,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(2f),
                        )
                    }
                    if (question.mode != GameMode.TITLE) {
                        Spacer(Modifier.height(6.dp))
                        Text("${song.title} · ${song.artist}", color = PinkPage.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(PinkPage.Stroke))
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("本题得分", color = PinkPage.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(
                            "${outcome.scoreDelta}",
                            color = PinkPage.RoseDeep,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    val bd = outcome.breakdown
                    if (bd.itemPenalty > 0) {
                        Text("道具费用 -${bd.itemPenalty}", color = PinkPage.Muted, fontSize = 11.sp)
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 歌曲小卡：上排封面 + 歌名 / 歌手（可换行不截断），下排收藏 / 听完整版
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(PinkPage.Card)
                        .border(1.dp, PinkPage.Stroke, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(52.dp).clip(CircleShape).background(Color(0xFFCDEFE8)),
                            contentAlignment = Alignment.Center,
                        ) {
                            val cover = song.coverUrl
                            if (cover.isNotBlank()) {
                                RemoteImage(url = cover, modifier = Modifier.fillMaxSize().clip(CircleShape), contentDescription = "歌曲封面")
                            } else {
                                Text("♪", color = PinkPage.Muted, fontSize = 20.sp)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(song.title, color = PinkPage.Ink, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(1.dp))
                            Text(
                                listOfNotNull(song.artist, song.album.takeIf { it.isNotBlank() }).joinToString(" · "),
                                color = PinkPage.Muted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SmallActionPill(
                            iconRes = if (favorite) R.drawable.icon_08_heart else R.drawable.icon_35_heart_pink,
                            text = if (favorite) "已收藏" else "收藏歌曲",
                            active = favorite,
                        ) {
                            haptics.select()
                            val on = vm.toggleFavorite(song)
                            if (on) StageSound.play(context, R.raw.sound_08_favorite_sparkle)
                        }
                        if (song.externalUrl.isNotBlank()) {
                            SmallActionPill(iconRes = R.drawable.ic_netease_cloud_music, text = "网易云 · 听完整版", active = false) {
                                runCatching { uriHandler.openUri(song.externalUrl) }
                            }
                        }
                        if (song.qqMusicUrl.isNotBlank()) {
                            SmallActionPill(iconRes = R.drawable.icon_09_music_note, text = "QQ音乐", active = false) {
                                runCatching { uriHandler.openUri(song.qqMusicUrl) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            PrimaryPillButton(
                text = if (run.isLast || outcome.summary != null) "查看结算  ▶" else "下一题  ▶",
                onClick = { vm.next() },
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
}

// ============================================================
// 结算页（深色星空 · 挑战完成 · 总分 + 正确率 / 最高连击）
// ============================================================

@Composable
private fun SummaryPage(vm: GameViewModel, run: Run) {
    val summary: RunSummary = vm.summary ?: return
    val context = LocalContext.current
    val reduce = vm.reduceMotion || LocalReduceMotion.current
    val bestStreak = remember(summary) { bestStreakOf(summary.songs) }
    val accuracy = Scoring.accuracy(summary.correct, summary.total)
    LaunchedEffect(summary) { StageSound.play(context, R.raw.sound_06_settlement_fanfare) }

    Box(Modifier.fillMaxSize().background(DarkSummary.background)) {
        Image(
            painter = painterResource(R.drawable.bg_18_star_sky),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.45f },
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x77000000), Color(0x9906151F), Color(0xE603111A))),
            ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
        ) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().height(240.dp)) {
                    Image(
                        painter = painterResource(R.drawable.character_14_state_chibi_cheer_transparent),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .height(230.dp)
                            // 立绘下缘 alpha 渐隐（DstIn：源不透明处保留），融进星空背景
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0f to Color.Black,
                                        0.78f to Color.Black,
                                        1f to Color.Transparent,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    RibbonTitle(
                        text = if (summary.review) "复习完成" else if (summary.isNewBest) "新纪录 · 挑战完成" else "挑战完成",
                        textColor = Color(0xFF4A2A00),
                        fontSize = 21,
                        brush = Brush.horizontalGradient(listOf(Color(0xFFFFDD7A), Color(0xFFF3B233))),
                    )
                }
                Spacer(Modifier.height(12.dp))

                // 总分 + 正确率 / 最高连击
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(DarkSummary.Card)
                        .border(1.dp, DarkSummary.CardBorder, RoundedCornerShape(26.dp))
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    if (summary.review) {
                        Text("复习局 · 不计分", color = DarkSummary.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("答对", color = DarkSummary.Sub, fontSize = 12.sp)
                            Spacer(Modifier.width(8.dp))
                            Text("${summary.correct}", color = DarkSummary.Text, fontSize = 42.sp, fontWeight = FontWeight.Black)
                            Text(" / ${summary.total}", color = DarkSummary.Sub, fontSize = 16.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("移出错题本 ${summary.movedOut} 首", color = DarkSummary.Sub, fontSize = 12.sp)
                    } else {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("总分", color = DarkSummary.Sub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 9.dp))
                            Spacer(Modifier.width(10.dp))
                            CountUpNumber(summary.score, reduce, color = DarkSummary.Gold)
                            if (summary.isNewBest) {
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "NEW",
                                    color = Color(0xFF3A2400),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier
                                        .padding(bottom = 10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFFFFDD7A), Color(0xFFF3B233))))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            SummaryStat("正确率", "$accuracy%", Modifier.weight(1f))
                            Box(Modifier.width(1.dp).height(34.dp).background(DarkSummary.CardBorder))
                            SummaryStat("最高连击", "$bestStreak", Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))

                // 本局收获
                Text(
                    "★ 本局收获 ★",
                    color = DarkSummary.Gold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RewardTile(R.drawable.badge_42_star_reward, "答对", "${summary.correct}", Modifier.weight(1f))
                    RewardTile(R.drawable.badge_46_star_coin, "连对", "$bestStreak", Modifier.weight(1f))
                    RewardTile(R.drawable.badge_45_gem_purple_reward, "题数", "${summary.total}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))

                // 本局歌曲：默认收起，点开再展开列表（首屏保持清爽）
                var songsOpen by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(DarkSummary.Card)
                        .border(1.dp, DarkSummary.CardBorder, RoundedCornerShape(50))
                        .stageClickable(scaleTo = 0.98f) { songsOpen = !songsOpen }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("本局歌曲", color = DarkSummary.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        if (songsOpen) "收起 ▴" else "${summary.songs.size} 首 · 展开 ▾",
                        color = DarkSummary.Sub,
                        fontSize = 12.sp,
                    )
                }
                if (songsOpen) {
                    Spacer(Modifier.height(8.dp))
                    summary.songs.forEachIndexed { i, item ->
                        key(i, item.song.songKey) {
                            SummarySongRow(item)
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            Column(
                modifier = Modifier.padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PrimaryPillButton(
                    text = "再来一局",
                    onClick = { vm.playAgain() },
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x14FFFFFF))
                        .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(50))
                        .stageClickable(scaleTo = 0.975f) { vm.quitRun() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("返回首页", color = DarkSummary.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = DarkSummary.Text, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(2.dp))
        Text(label, color = DarkSummary.Sub, fontSize = 11.sp)
    }
}

@Composable
private fun RewardTile(iconRes: Int, label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(DarkSummary.Card)
            .border(1.dp, DarkSummary.CardBorder, RoundedCornerShape(20.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(4.dp))
        Text("$label ×$value", color = DarkSummary.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SummarySongRow(item: SummarySong) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSummary.Card)
            .border(1.dp, DarkSummary.CardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (item.correct) Color(0x3327C3A3) else Color(0x33E5657F)),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (item.correct) "✓" else "✕", color = if (item.correct) DarkSummary.Mint else Color(0xFFFF8DA0), fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(item.song.title, color = DarkSummary.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.song.artist, color = DarkSummary.Sub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CountUpNumber(target: Int, reduce: Boolean, color: Color) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        if (reduce) anim.snapTo(target.toFloat()) else anim.animateTo(target.toFloat(), tween(700, easing = FastOutSlowInEasing))
    }
    Text("${anim.value.toInt()}", color = color, fontSize = 46.sp, fontWeight = FontWeight.Black)
}

private fun bestStreakOf(songs: List<SummarySong>): Int {
    var cur = 0
    var best = 0
    songs.forEach { s ->
        if (s.correct) {
            cur += 1
            if (cur > best) best = cur
        } else {
            cur = 0
        }
    }
    return best
}
