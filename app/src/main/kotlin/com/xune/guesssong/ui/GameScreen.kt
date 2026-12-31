package com.xune.guesssong.ui

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import androidx.annotation.RawRes
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlin.math.abs
import kotlin.math.sin
import androidx.compose.ui.window.Dialog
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
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.game.AnswerOutcome
import com.xune.guesssong.game.Item
import com.xune.guesssong.game.Question
import com.xune.guesssong.game.Run
import com.xune.guesssong.game.RunSummary
import com.xune.guesssong.game.SummarySong
import com.xune.guesssong.ui.design.ChevronGlyph
import com.xune.guesssong.ui.design.GlassCircleButton
import com.xune.guesssong.ui.design.GlassPanel
import com.xune.guesssong.ui.design.Gloss
import com.xune.guesssong.ui.design.GlossPillButton
import com.xune.guesssong.ui.design.LightSeekBar
import com.xune.guesssong.ui.design.rememberStageHaptics
import com.xune.guesssong.ui.design.StageContentFrame
import com.xune.guesssong.ui.design.rememberIsTablet
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton

// ============================================================
// 入口：答题舞台 / 答对了 / 答错了 / 结算 四个场景
// 视觉对照 hd 包 01_screens/screen_18_quiz_v4、screen_19_correct_v4、
// screen_14_wrong_v2、screen_20_result_v4
// ============================================================

private enum class StageScene { QUIZ, CORRECT, WRONG, SUMMARY }

@Composable
fun GameScreen(vm: GameViewModel) {
    val run = vm.run
    if (run == null) {
        LaunchedEffect(Unit) { vm.navigate(Screen.Home) }
        return
    }
    val question = run.current
    val audioState by vm.audio.state.collectAsState()
    val outcome = vm.outcome
    val scene = when {
        vm.showSummary -> StageScene.SUMMARY
        vm.answered && outcome != null -> if (outcome.correct) StageScene.CORRECT else StageScene.WRONG
        else -> StageScene.QUIZ
    }
    val reduce = vm.reduceMotion || LocalReduceMotion.current
    AnimatedContent(
        targetState = scene,
        transitionSpec = {
            if (reduce) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                val sp: SpringSpec<Float> = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                val enter = when (targetState) {
                    StageScene.CORRECT -> fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = sp)
                    StageScene.WRONG -> fadeIn(tween(220)) + scaleIn(initialScale = 1.05f, animationSpec = sp)
                    StageScene.SUMMARY -> fadeIn(tween(280)) + scaleIn(initialScale = 0.92f, animationSpec = sp)
                    StageScene.QUIZ -> fadeIn(tween(240)) + scaleIn(initialScale = 1.03f, animationSpec = sp)
                }
                enter togetherWith fadeOut(tween(160))
            }
        },
        label = "stageScene",
    ) { target ->
        when (target) {
            StageScene.QUIZ -> QuizStage(vm, run, question, audioState)
            StageScene.CORRECT -> outcome?.let { CorrectPage(vm, run, it.question, it, audioState) }
            StageScene.WRONG -> outcome?.let { WrongPage(vm, run, it.question, it, audioState) }
            StageScene.SUMMARY -> SummaryPage(vm, run)
        }
    }
}

private fun formatClock(ms: Long): String {
    val total = (ms.coerceAtLeast(0) / 1000)
    return "%02d:%02d".format(total / 60, total % 60)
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

/** 高光缎带标题（答对了 / 答错了 / 挑战成功） */
@Composable
private fun RibbonBanner(
    text: String,
    modifier: Modifier = Modifier,
    brush: Brush = Brush.horizontalGradient(listOf(Color(0xFF7CF0DC), Color(0xFF20B49C), Color(0xFF0E9885))),
    textColor: Color = Color.White,
    fontSize: Int = 22,
) {
    Box(modifier.width(214.dp).height(52.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val band = h * 0.74f
            val top = (h - band) / 2f
            val notch = band * 0.32f
            fun build(dy: Float): Path = Path().apply {
                moveTo(0f, top + dy)
                lineTo(w, top + dy)
                lineTo(w - notch, top + band / 2f + dy)
                lineTo(w, top + band + dy)
                lineTo(0f, top + band + dy)
                lineTo(notch, top + band / 2f + dy)
                close()
            }
            // 阴影
            drawPath(build(3.dp.toPx()), Color(0x55106B7A))
            // 缎带主体
            drawPath(build(0f), brush)
            // 顶部高光
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(notch * 0.6f, top + 2.dp.toPx()),
                size = Size(w - notch * 1.2f, band * 0.42f),
                cornerRadius = CornerRadius(band * 0.2f),
            )
        }
        Text(text, color = textColor, fontSize = fontSize.sp, fontWeight = FontWeight.Black)
    }
}

/** 漫画风大标题：白字 + 彩色投影（答错了 / 超时了） */
@Composable
private fun ComicTitle(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    shadowColor: Color = Color(0xFFE6577E),
    fontSize: Int = 30,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(text, color = shadowColor, fontSize = fontSize.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 3.dp, start = 1.dp))
        Text(text, color = textColor, fontSize = fontSize.sp, fontWeight = FontWeight.Black)
    }
}

/** 霓虹倒计时圆环：白环轨道 + 彩色进度弧 */
@Composable
private fun NeonRing(progress: Float, color: Color, seconds: String, textColor: Color, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 6.dp.toPx()
            val r = (size.minDimension - sw) / 2f
            // 底环：暗色轨道
            drawCircle(Color(0x2EFFFFFF), radius = r, center = center, style = Stroke(sw))
            val sweep = 360f * progress.coerceIn(0f, 1f)
            if (sweep > 1f) {
                // 白色发光外圈
                drawArc(
                    color = Color.White.copy(alpha = 0.30f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(sw + 5.dp.toPx(), cap = StrokeCap.Round),
                )
                // 主进度弧
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(sw, cap = StrokeCap.Round),
                )
                val endRad = Math.toRadians((-90.0 + sweep))
                val ex = center.x + (r * Math.cos(endRad)).toFloat()
                val ey = center.y + (r * Math.sin(endRad)).toFloat()
                drawCircle(Color.White, radius = sw * 1.2f, center = Offset(ex, ey))
            }
        }
        Text(seconds, color = textColor, fontSize = 26.sp, fontWeight = FontWeight.Black)
    }
}

// ============================================================
// 答题舞台（青绿天空 + 居中大唱片 + 霓虹环 + 大号胶囊选项）
// ============================================================

@Composable
private fun QuizStage(
    vm: GameViewModel,
    run: Run,
    question: Question,
    audioState: AudioController.State,
) {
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

    val playing = vm.playMode == PlayMode.CLIP && audioState.phase == AudioController.Phase.PLAYING
    val urgent = !vm.answered && vm.started && vm.countdownMs <= 5000L
    val warn = !vm.answered && vm.started && vm.countdownMs in 5001L..8000L
    val ringColor = when {
        urgent -> Color(0xFFFF8FA4)
        warn -> Gloss.Gold
        else -> Color(0xFF7CF5E0)
    }
    val ringProgress = if (vm.started) (vm.countdownMs.toFloat() / Scoring.QUESTION_TIME_MS).coerceIn(0f, 1f) else 1f
    val angle = rememberVinylAngle(spinning = playing)
    val seconds = if (vm.started) ((vm.countdownMs + 999) / 1000).coerceAtLeast(0).toString() else (Scoring.QUESTION_TIME_MS / 1000).toString()
    // 倒计时最后 10 秒滴答声
    val ctxTick = LocalContext.current
    val tickReduce = vm.reduceMotion || LocalReduceMotion.current
    LaunchedEffect(seconds, vm.started, vm.answered) {
        if (vm.started && !vm.answered && !tickReduce) {
            val s = seconds.toIntOrNull() ?: 0
            if (s in 1..10) StageSound.play(ctxTick, R.raw.sound_05_countdown_tick)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Gloss.skyBrush)
            .edgeSwipeToExit { vm.askQuit() }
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
        // 背景层次：中心亮光 + 底部声波海 + 星点与音符
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(Color(0x664FE6EA), Color(0x1F5FE6EA), Color.Transparent),
                ),
            ),
        )
        // 底部波海（青绿音符波浪素材；压低不透明度并叠青绿蒙版，去掉素材里的深色星空带）
        Image(
            painter = painterResource(R.drawable.bg_10_teal_waves_wide),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(230.dp)
                .offset(y = 90.dp)
                .graphicsLayer { alpha = 0.75f },
        )
        // 青绿蒙版：把素材里的深色星空带染成主色调
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(300.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x000A4653),
                        0.35f to Color(0x730A4653),
                        1f to Color(0xF20A4653),
                    ),
                ),
        )

        Image(
            painter = painterResource(R.drawable.element_28_music_note_teal_v2),
            contentDescription = null,
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 14.dp, top = 196.dp).size(38.dp).graphicsLayer { alpha = 0.5f; rotationZ = 16f },
        )

        StageContentFrame {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            // ── 顶栏 ──
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.padding(start = 24.dp).size(40.dp).stageClickable(scaleTo = 0.9f) { vm.askQuit() },
                    contentAlignment = Alignment.Center,
                ) {
                    ChevronGlyph(color = Color.White, modifier = Modifier.size(20.dp), pointLeft = true, strokeWidth = 3.5.dp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        if (run.endless) "第 ${run.index + 1} 题" else "第 ${run.index + 1} / ${run.total} 题",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                    )
                    val sub = when {
                        run.review -> "复习局 · 不计分"
                        run.label.isNotBlank() -> run.label
                        else -> ""
                    }
                    if (sub.isNotBlank()) {
                        Text(sub, color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                // 右侧外层与左侧（24+40=64dp）等宽，让中间标题精确居中
                Box(Modifier.width(64.dp), contentAlignment = Alignment.CenterEnd) {
                GlassCircleButton(
                    size = 44.dp,
                    background = Color(0xCCFFFFFF),
                    borderColor = Color.White,
                    onClick = { if (vm.started && !vm.answered) vm.pauseGame() },
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.width(4.dp).height(15.dp).clip(RoundedCornerShape(2.dp)).background(Gloss.Ink))
                        Box(Modifier.width(4.dp).height(15.dp).clip(RoundedCornerShape(2.dp)).background(Gloss.Ink))
                    }
                }
                }
            }

            // 可滚动内容区（小屏/字体放大时兜底）
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                // ── HUD ──
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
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
                            // 未连对时用一个小圆点占位（不显示 Lottie，避免首帧残留）
                            Box(Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text("连对", color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp)
                            Text(
                                if (run.streak > 0) "×${run.streak}" else "0",
                                color = if (run.streak > 0) Gloss.Gold else Color.White.copy(alpha = 0.78f),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                    NeonRing(
                        progress = ringProgress,
                        color = ringColor,
                        seconds = seconds,
                        textColor = if (!vm.started) Color.White.copy(alpha = 0.85f) else ringColor,
                        modifier = Modifier.padding(vertical = 10.dp).size(72.dp),
                    )
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(if (run.review) "复习局" else "得分", color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp)
                        if (run.review) {
                            Text("—", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                        } else {
                            Text("+${run.score}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                val wideTablet = rememberIsTablet() &&
                    androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                if (wideTablet) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1.15f), contentAlignment = Alignment.Center) { VinylStage(angle = angle) }
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            OpSection(vm, question, audioState, playing) { introActive = true }
                        }
                    }
                } else {
                    VinylStage(angle = angle)
                    OpSection(vm, question, audioState, playing) { introActive = true }
                }
            }
        }
        }

        ScoreFloatOverlay(vm)
        if (vm.isPaused) PauseOverlay(onResume = { vm.resumeGame() }, onQuit = { vm.askQuit() })
        if (introActive) IntroOverlay(number = introNumber)
        // 系统返回手势 / 返回键：没开侧栏就开侧栏，已开就收起（不再直接弹退出确认）
        BackHandler(enabled = true) { vm.askQuit() }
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
private fun OpSection(
    vm: GameViewModel,
    question: Question,
    audioState: AudioController.State,
    playing: Boolean,
    onIntroStart: () -> Unit,
) {
                WaveformBars(
                    active = playing || (vm.playMode == PlayMode.CHORUS && audioState.phase == AudioController.Phase.PLAYING),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp).height(30.dp),
                    barCount = 40,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Spacer(Modifier.height(6.dp))

                // ── 操作区：开始按钮 / 操作药丸 ──
                Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
                    if (!vm.started) {
                        GlossPillButton(
                            text = "▶  开始听歌",
                            onClick = onIntroStart,
                            modifier = Modifier.width(196.dp),
                            height = 40.dp,
                            textSize = 17.sp,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StagePill(if (vm.replays > 0) "重听 -15 ×${vm.replays}" else "重听 -15") { vm.replayClip() }
                            if (!vm.revealed) StagePill("显示选项") { vm.revealOptions() }
                            if ((vm.currentQuestion?.sources?.size ?: 0) > 1) StagePill("换音源") { vm.switchSource() }
                        }
                    }
                }

                // 提示信息（单行合并）
                val infoParts = buildList {
                    if (vm.started && vm.stageHint.isNotBlank() && !vm.revealed) add(vm.stageHint)
                    if (vm.sourceLine.isNotBlank()) add(vm.sourceLine)
                }
                val infoLine = infoParts.joinToString(" · ")
                Box(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.Center) {
                    if (vm.playbackError != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("音源不可用：${vm.playbackError}", color = Color(0xFFFFD3DA), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(text = "重试", onClick = { vm.retryPlayback() })
                        }
                    } else if (infoLine.isNotBlank()) {
                        Text(infoLine, color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                }
                vm.hintInfo?.let { h ->
                    Text(
                        "提示 · 歌手 ${h.artist} · ${h.year?.let { "$it 年" } ?: "年份未知"}",
                        color = Gloss.Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .wrapContentSize()
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x33FFD25C))
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))

                ItemRow(vm)
                Spacer(Modifier.height(6.dp))
                OptionsList(vm, question)
                Spacer(Modifier.height(4.dp))
}

/** 答题页唱片舞台：均衡器剪影 + 光晕 + 霓虹光环 + 旋转黑胶 + 音符徽标 */
@Composable
private fun VinylStage(angle: Float) {
    Box(
        modifier = Modifier.fillMaxWidth().height(186.dp),
        contentAlignment = Alignment.Center,
    ) {

                    // 两侧竖向均衡器剪影
                    Canvas(Modifier.fillMaxWidth().height(132.dp)) {
                        val pattern = floatArrayOf(0.34f, 0.58f, 0.85f, 0.62f, 0.42f)
                        val bw = 4.dp.toPx()
                        val gap = 4.dp.toPx()
                        val margin = 9.dp.toPx()
                        for (side in 0..1) {
                            for (i in pattern.indices) {
                                val x = if (side == 0) margin + i * (bw + gap)
                                else size.width - margin - (i + 1) * bw - i * gap
                                val h = pattern[i] * size.height
                                drawRoundRect(
                                    color = Color(0x552AF0E0),
                                    topLeft = Offset(x, (size.height - h) / 2f),
                                    size = Size(bw, h),
                                    cornerRadius = CornerRadius(bw / 2f),
                                )
                            }
                        }
                    }
                    // 光晕
                    Box(
                        Modifier.size(196.dp).clip(CircleShape).background(
                            Brush.radialGradient(
                                listOf(Color(0x665FF2E6), Color(0x225FF2E6), Color.Transparent),
                            ),
                        ),
                    )
                    // 霓虹光环
                    Canvas(Modifier.size(184.dp)) {
                        drawCircle(Color(0x337DF6EA), style = Stroke(16.dp.toPx()))
                        drawCircle(Color(0x997DF6EA), style = Stroke(6.dp.toPx()))
                        drawCircle(Color(0xFFE9FFFD), style = Stroke(1.6.dp.toPx()))
                    }
                    Image(
                        painter = painterResource(R.drawable.element_05_vinyl_record_big),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(174.dp).graphicsLayer { rotationZ = angle },
                    )
                    // 中心不显示专辑封面（会漏题）：唱片随播放持续旋转，中心是旋转的音符徽标
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .graphicsLayer { rotationZ = angle }
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF19A0AE), Color(0xFF0C6E7E))))
                            .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.element_08_music_note_teal),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.95f)),
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    }
}

@Composable
private fun StagePill(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(Color(0x40063E4A))
            .border(1.dp, Color(0x66FFFFFF), shape)
            .stageClickable(scaleTo = 0.95f) { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun rememberClickSfx(): () -> Unit {
    val ctx = LocalContext.current
    return remember(ctx) { { StageSound.play(ctx, R.raw.sound_01_click) } }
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
private fun ItemRow(vm: GameViewModel) {
    val haptics = rememberStageHaptics()
    val clickSfx = rememberClickSfx()
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Item.entries.forEach { item ->
            val enabled = itemEnabled(vm, item)
            val used = item in vm.itemsUsed
            val iconRes = when (item) {
                Item.FIFTY -> R.drawable.prop_48_5050
                Item.HINT -> R.drawable.prop_49_singer_year
                Item.EXTEND -> R.drawable.prop_50_extend_time
            }
            Column(
                modifier = Modifier.weight(1f).graphicsLayer { alpha = if (enabled) 1f else if (used) 0.42f else 0.55f },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                        .border(1.5.dp, if (enabled) Color(0x99FFFFFF) else Color(0x44FFFFFF), CircleShape)
                        .then(if (enabled) Modifier.stageClickable(scaleTo = 0.92f) { clickSfx(); haptics.select(); vm.useItem(item) } else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    ItemGlyph(item = item, color = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(2.dp))
                Text(item.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    if (used) "已使用" else "剩余 1 次 · -${item.cost}",
                    color = if (used) Color.White.copy(alpha = 0.45f) else Gloss.Gold,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun OptionsList(vm: GameViewModel, question: Question) {
    val haptics = rememberStageHaptics()
    val clickSfx = rememberClickSfx()
    val revealed = vm.revealed
    val answered = vm.answered
    val letter = listOf("A", "B", "C", "D", "E", "F")
    // 平板（宽 ≥ 600dp）改 2×2 网格：竖排四条在宽屏上会被拉成横贯全屏的扁条。
    val isTablet = rememberIsTablet()
    // 选项渲染抽成 lambda，手机竖排 / 平板 2×2 共用同一份实现，避免两套样式走样。
    val renderOption: @Composable (Int) -> Unit = { index ->
            val text = question.options[index]
            val eliminated = index in vm.eliminated
            val isCorrect = answered && index == question.correctIndex
            val isChosen = answered && index == vm.chosenIndex
            val clickable = revealed && !answered && !eliminated
            val shape = RoundedCornerShape(50)
            val bgBrush: Brush
            val borderColor: Color
            val contentColor: Color
            val badgeBg: Color
            val badgeText: Color
            when {
                isCorrect -> {
                    bgBrush = Brush.verticalGradient(listOf(Color(0xFF83F1DC), Color(0xFF20B79E)))
                    borderColor = Color.White.copy(alpha = 0.9f); contentColor = Color(0xFF043B36); badgeBg = Color.White.copy(alpha = 0.92f); badgeText = Color(0xFF0B8E7B)
                }
                isChosen -> {
                    bgBrush = Brush.verticalGradient(listOf(Color(0xFFFFA1B8), Color(0xFFEA5E7E)))
                    borderColor = Color.White.copy(alpha = 0.85f); contentColor = Color.White; badgeBg = Color.White.copy(alpha = 0.24f); badgeText = Color.White
                }
                answered -> {
                    bgBrush = Brush.verticalGradient(listOf(Color(0x33F4FEFC), Color(0x22F4FEFC)))
                    borderColor = Color(0x33FFFFFF); contentColor = Color.White.copy(alpha = 0.55f); badgeBg = Color(0x33FFFFFF); badgeText = Color.White.copy(alpha = 0.55f)
                }
                else -> {
                    bgBrush = Brush.linearGradient(listOf(Color(0xFFFCFEFF), Color(0xFFE8F7F4)))
                    borderColor = Color.White; contentColor = Color(0xFF0D4A54); badgeBg = Color(0xFF1FC5AA); badgeText = Color.White
                }
            }
            val alpha = when {
                eliminated && !answered -> 0.35f
                eliminated && answered && !isCorrect && !isChosen -> 0.35f
                answered && !isCorrect && !isChosen -> 0.5f
                else -> 1f
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .graphicsLayer { this.alpha = alpha }
                    .shadow(6.dp, shape, clip = false, ambientColor = Color(0x33106B7A), spotColor = Color(0x33106B7A))
                    .clip(shape)
                    .background(bgBrush, shape)
                    .border(1.5.dp, borderColor, shape)
                    .then(
                        if (clickable) {
                            Modifier.stageClickable(scaleTo = 0.975f) {
                                clickSfx()
                                if (index == question.correctIndex) haptics.correct() else haptics.wrong()
                                vm.chooseOption(index)
                            }
                        } else Modifier,
                    )
                    .padding(start = 10.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(
                        if (answered) {
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.82f)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF3ED4B8), Color(0xFF17A78F)))
                        },
                    ).border(1.dp, Color(0x33FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(letter.getOrElse(index) { "?" }, color = badgeText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (revealed) {
                        Text(
                            text = text,
                            color = contentColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (eliminated && !answered) TextDecoration.LineThrough else null,
                        )
                    } else {
                        MaskedBars(color = Color(0xFF3CBCAC), modifier = Modifier.fillMaxWidth().height(22.dp).padding(end = 42.dp))
                    }
                }
                when {
                    isCorrect -> Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                        Text("✓", color = Color(0xFF129A84), fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                    isChosen -> Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                        Text("✕", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                    else -> {}
                }
            }
    }
    if (isTablet) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            question.options.indices.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { idx ->
                        Box(Modifier.weight(1f)) { renderOption(idx) }
                    }
                    // 奇数个选项时补一个空位，保持两列对齐
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            question.options.indices.forEach { index -> renderOption(index) }
        }
    }
}

// ============================================================
// 答对了（青绿天空 + 大皇冠 + 三栏统计 + 玻璃 progress 条 + 歌词）
// ============================================================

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
    LaunchedEffect(outcome) {
        StageSound.play(context, R.raw.sound_02_correct)
        if (run.streak >= 2) StageSound.play(context, R.raw.sound_04_streak_up)
    }

    val chorusLen = (question.chorusSeconds * 1000).toLong().coerceAtLeast(1000L)
    val chorusPos = if (vm.playMode == PlayMode.CHORUS) {
        audioState.positionMs.coerceIn(0L, audioState.rangeLengthMs.takeIf { it > 0 } ?: chorusLen)
    } else 0L
    val chorusRange = if (vm.playMode == PlayMode.CHORUS && audioState.rangeLengthMs > 0) audioState.rangeLengthMs else chorusLen
    val chorusProgress = if (vm.playMode == PlayMode.CHORUS) (chorusPos.toFloat() / chorusRange).coerceIn(0f, 1f) else 0f
    val chorusPlaying = vm.playMode == PlayMode.CHORUS && audioState.phase == AudioController.Phase.PLAYING
    val answeredCount = (run.index + 1).coerceAtLeast(1)
    val accuracy = (run.correct * 100 / answeredCount).coerceIn(0, 100)

    Box(Modifier.fillMaxSize().edgeSwipeToExit { vm.askQuit() }) {
        Image(
            painter = painterResource(R.drawable.bg_04_sky_city_v2),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x3310606E), Color(0x5509404E), Color(0x77062F3C))),
            ),
        )
        StageContentFrame {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
        ) {
            // 顶栏：返回（弹退出确认）+ 歌名
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.padding(start = 24.dp).size(40.dp).stageClickable(scaleTo = 0.9f) { vm.askQuit() },
                    contentAlignment = Alignment.Center,
                ) {
                    ChevronGlyph(color = Color.White, modifier = Modifier.size(20.dp), pointLeft = true, strokeWidth = 3.5.dp)
                }
                Text(
                    song.title,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                )
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                // 皇冠动画 + 高光缎带
                Box(Modifier.fillMaxWidth().height(106.dp)) {
                    RawLottie(
                        asset = "lottie/lottie_01_correct_crown_stars.json",
                        modifier = Modifier.align(Alignment.TopCenter).size(140.dp),
                    )
                    Image(
                        painter = painterResource(R.drawable.badge_47_crown_gold_v4),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp).size(48.dp),
                    )
                    RibbonBanner("答对了!", modifier = Modifier.align(Alignment.BottomCenter))
                }
                Spacer(Modifier.height(4.dp))

                // 圆形封面 + 旋转黑胶外框 + 光晕
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(218.dp).clip(CircleShape).background(
                                Brush.radialGradient(listOf(Color(0x665FF2E6), Color(0x1F5FF2E6), Color.Transparent)),
                            ),
                        )
                        // 旋转黑胶外框
                        val vinylSpin = rememberInfiniteTransition(label = "vinylSpin")
                        val vinylAngle by vinylSpin.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
                            label = "vinylAngle",
                        )
                        Image(
                            painter = painterResource(R.drawable.element_05_vinyl_record_big),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(210.dp).graphicsLayer { rotationZ = vinylAngle },
                        )
                        // 白环 + 封面（跟着黑胶一起转）
                        Box(
                            Modifier
                                .size(120.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(4.dp, Color.White, CircleShape)
                                .padding(3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.fillMaxSize().clip(CircleShape).background(Color(0xFFBDEBE6)).graphicsLayer { rotationZ = vinylAngle },
                                contentAlignment = Alignment.Center,
                            ) {
                                val cover = song.coverUrl
                                if (cover.isNotBlank()) {
                                    RemoteImage(url = cover, modifier = Modifier.fillMaxSize().clip(CircleShape), contentDescription = "歌曲封面")
                                } else {
                                    Text("♪", color = Color(0xFF3E7C88), fontSize = 24.sp, modifier = Modifier.align(Alignment.Center))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    song.title,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    listOfNotNull(song.artist, song.album.takeIf { it.isNotBlank() }).joinToString(" · "),
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (question.mode != GameMode.TITLE) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${question.mode.label}：${question.correctAnswer}",
                        color = Gloss.Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(10.dp))

                // 三栏统计
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("本题得分", "+${outcome.scoreDelta}", Gloss.Gold, Modifier.weight(1f))
                    StatTile("连击", "×${run.streak}", Gloss.Gold, Modifier.weight(1f))
                    StatTile("正确率", "$accuracy%", Color.White, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))

                // 玻璃胶囊播放器：播放/暂停 + 进度条 + 快退/快进 + 时间
                ChorusPlayerBar(
                    vm = vm,
                    audioState = audioState,
                    pos = chorusPos,
                    range = chorusRange,
                    progress = chorusProgress,
                    playing = chorusPlaying,
                    modifier = Modifier.fillMaxWidth(),
                )

                // 歌词
                if (question.lyrics.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    NowLyric(
                        lines = question.lyrics,
                        currentMs = (question.chorusStartSec * 1000).toLong() + chorusPos,
                    )
                }

                Spacer(Modifier.height(10.dp))
                // 收藏 / 分享 / 外链
                Spacer(Modifier.height(8.dp))
            }

            // 收藏/分享固定在底部按钮上方，不随内容滚动，避免被裁半截
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                ) {
                SmallGlassPill(
                    text = if (favorite) "已收藏" else "收藏",
                    iconRes = if (favorite) R.drawable.icon_08_heart else R.drawable.icon_35_heart_pink,
                    active = favorite,
                ) {
                    haptics.select()
                    val on = vm.toggleFavorite(song)
                    if (on) StageSound.play(context, R.raw.sound_08_favorite_sparkle)
            }
                Spacer(Modifier.width(8.dp))
                SmallGlassPill(text = "分享", iconRes = R.drawable.icon_22_share) {
                    shareSong(context, "我在《听歌猜歌名》答对了《${song.title}》—— ${song.artist}")
            }
                if (song.externalUrl.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    SmallGlassPill(text = "网易云", iconRes = R.drawable.ic_netease_cloud_music, tint = null) {
                        runCatching { uriHandler.openUri(song.externalUrl) }
                    }
            }
                }
            Spacer(Modifier.height(6.dp))
            GlossPillButton(
                text = if (run.isLast || outcome.summary != null) "查看结算  ▶" else "下一题  ▶",
                onClick = { vm.next() },
                modifier = Modifier.padding(bottom = 8.dp),
                height = 54.dp,
                textSize = 20.sp,
            )
        }
        }
        BackHandler(enabled = true) { vm.askQuit() }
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

        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
}

private fun shareSong(context: Context, text: String) {
    runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, "分享").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
private fun StatTile(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x2EFFFFFF))
            .border(1.dp, Color(0x59FFFFFF), RoundedCornerShape(16.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
        Text(value, color = valueColor, fontSize = 17.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun SmallGlassPill(
    text: String,
    iconRes: Int,
    active: Boolean = false,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (active) Color(0x55FFFFFF) else Color(0x2EFFFFFF), shape)
            .border(1.dp, Color(0x66FFFFFF), shape)
            .stageClickable(scaleTo = 0.95f) { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            colorFilter = tint?.let { ColorFilter.tint(it) },
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun NowLyric(lines: List<com.xune.guesssong.data.LyricLine>, currentMs: Long) {
    val idx = lines.indexOfLast { it.ms <= currentMs }
    // 三行歌词视图：上一行已唱过（暗淡）、当前行正在唱（金色高亮加粗）、下一行待唱（半亮）
    val prev = if (idx >= 1) lines[idx - 1].text else null
    val cur = if (idx >= 0) lines.getOrNull(idx)?.text
        else if (lines.isNotEmpty()) "♪ 高潮回放" else null
    val next = if (idx >= 0) lines.getOrNull(idx + 1)?.text
        else lines.firstOrNull()?.text
    Column(
        modifier = Modifier.fillMaxWidth().height(72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (prev != null) {
            Text(
                prev,
                color = Color(0xFFFFE8A3).copy(alpha = 0.38f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
        }
        Text(
            cur ?: "",
            color = Color(0xFFFFE8A3),
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (next != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                next,
                color = Color(0xFFFFE8A3).copy(alpha = 0.62f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ============================================================
// 答错了（星夜粉紫天空 + 漫画标题 + 白环封面 + 粉红主按钮）
// ============================================================

@Composable
private fun WrongPage(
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
    LaunchedEffect(outcome) { StageSound.play(context, R.raw.sound_03_wrong) }

    // 高潮回放：有歌词就滚歌词，没歌词就退化成进度条播放器（播放 / 快进快退）
    val chorusLen = (question.chorusSeconds * 1000).toLong().coerceAtLeast(1000L)
    val chorusPos = if (vm.playMode == PlayMode.CHORUS) {
        audioState.positionMs.coerceIn(0L, audioState.rangeLengthMs.takeIf { it > 0 } ?: chorusLen)
    } else 0L
    val chorusRange = if (vm.playMode == PlayMode.CHORUS && audioState.rangeLengthMs > 0) audioState.rangeLengthMs else chorusLen
    val chorusProgress = if (vm.playMode == PlayMode.CHORUS) (chorusPos.toFloat() / chorusRange).coerceIn(0f, 1f) else 0f
    val chorusPlaying = vm.playMode == PlayMode.CHORUS && audioState.phase == AudioController.Phase.PLAYING

    val chosenText = when {
        outcome.timedOut -> "超时未作答"
        else -> question.options.getOrNull(vm.questionChosenIndex ?: -1) ?: "—"
    }
    val correctText = question.correctAnswer

    Box(Modifier.fillMaxSize().edgeSwipeToExit { vm.askQuit() }) {
        Image(
            painter = painterResource(R.drawable.bg_06_night_silhouette),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x661B2A5E),
                    0.42f to Color(0x40E58FB4),
                    0.72f to Color(0x2458B7DA),
                    1f to Color(0x66123456),
                ),
            ),
        )
        StageContentFrame {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
        ) {
            // 顶栏：返回（弹退出确认）+ 歌名
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.padding(start = 24.dp).size(40.dp).stageClickable(scaleTo = 0.9f) { vm.askQuit() },
                    contentAlignment = Alignment.Center,
                ) {
                    ChevronGlyph(color = Color.White, modifier = Modifier.size(20.dp), pointLeft = true, strokeWidth = 3.5.dp)
                }
                Text(
                    song.title,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                )
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 呼吸的粉色叉号徽标（替代 lottie_02 的不稳定渲染）
                    val breath = rememberInfiniteTransition(label = "wrongBreath")
                    val bs by breath.animateFloat(
                        initialValue = 0.88f,
                        targetValue = 1.06f,
                        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "wrongBreathScale",
                    )
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .graphicsLayer { scaleX = bs; scaleY = bs }
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFFFFB1C6), Color(0xFFE5658A)))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.size(30.dp)) {
                            val sw = 6.dp.toPx()
                            val m = 3.dp.toPx()
                            drawLine(Color.White, Offset(m, m), Offset(size.width - m, size.height - m), sw, cap = StrokeCap.Round)
                            drawLine(Color.White, Offset(size.width - m, m), Offset(m, size.height - m), sw, cap = StrokeCap.Round)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    ComicTitle(if (outcome.timedOut) "超时了…" else "答错了…")
                }
                Spacer(Modifier.height(4.dp))

                // 旋转黑胶外框 + 白环封面
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(186.dp), contentAlignment = Alignment.Center) {
                        val vinylSpin = rememberInfiniteTransition(label = "vinylSpinW")
                        val vinylAngle by vinylSpin.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
                            label = "vinylAngleW",
                        )
                        Image(
                            painter = painterResource(R.drawable.element_05_vinyl_record_big),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(186.dp).graphicsLayer { rotationZ = vinylAngle },
                        )
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(4.dp, Color.White, CircleShape)
                                .padding(3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.fillMaxSize().clip(CircleShape).background(Color(0xFFBDEBE6)).graphicsLayer { rotationZ = vinylAngle }) {
                                val cover = song.coverUrl
                                if (cover.isNotBlank()) {
                                    RemoteImage(url = cover, modifier = Modifier.fillMaxSize().clip(CircleShape), contentDescription = "歌曲封面")
                                } else {
                                    Text("♪", color = Color(0xFF3E7C88), fontSize = 24.sp, modifier = Modifier.align(Alignment.Center))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    song.title,
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    song.artist,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))

                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 20,
                    padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("你选择", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, modifier = Modifier.width(58.dp))
                        Text(
                            chosenText,
                            color = Color(0xFFFFB4C6),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("正确答案", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, modifier = Modifier.width(58.dp))
                        Text(
                            correctText,
                            color = Color(0xFF8FF2DF),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (question.mode != GameMode.TITLE) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${song.title} · ${song.artist}",
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x26FFFFFF)))
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("本题得分", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(
                            "${outcome.scoreDelta}",
                            color = Color(0xFFFFE4EC),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    val bd = outcome.breakdown
                    if (bd.itemPenalty > 0) {
                        Text("道具费用 -${bd.itemPenalty}", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))

                // 高潮回放播放条（歌词缺失时只显示进度条，不空着）
                ChorusPlayerBar(
                    vm = vm,
                    audioState = audioState,
                    pos = chorusPos,
                    range = chorusRange,
                    progress = chorusProgress,
                    playing = chorusPlaying,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (question.lyrics.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    NowLyric(
                        lines = question.lyrics,
                        currentMs = (question.chorusStartSec * 1000).toLong() + chorusPos,
                    )
                }
                Spacer(Modifier.height(10.dp))

                // 收藏 / 完整版
                Spacer(Modifier.height(8.dp))
            }

            // 收藏/分享固定在底部按钮上方，不随内容滚动，避免被裁半截
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                ) {
                SmallGlassPill(
                    text = if (favorite) "已收藏" else "收藏歌曲",
                    iconRes = if (favorite) R.drawable.icon_08_heart else R.drawable.icon_35_heart_pink,
                    active = favorite,
                ) {
                    haptics.select()
                    val on = vm.toggleFavorite(song)
                    if (on) StageSound.play(context, R.raw.sound_08_favorite_sparkle)
            }
                if (song.externalUrl.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    SmallGlassPill(text = "听完整版", iconRes = R.drawable.ic_netease_cloud_music, tint = null) {
                        runCatching { uriHandler.openUri(song.externalUrl) }
                    }
            }
                }
            Spacer(Modifier.height(6.dp))
            GlossPillButton(
                text = if (run.isLast || outcome.summary != null) "查看结算  ▶" else "下一题  ▶",
                onClick = { vm.next() },
                brush = Gloss.pinkButtonBrush,
                modifier = Modifier.padding(bottom = 8.dp),
                height = 54.dp,
                textSize = 20.sp,
            )
        }
        }
        BackHandler(enabled = true) { vm.askQuit() }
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

        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
}

// ============================================================
// 结算（青绿天空 + 奖杯 + 白玻璃统计面板 + 奖励 + 当前段位）
// ============================================================

@Composable
private fun SummaryPage(vm: GameViewModel, run: Run) {
    val summary: RunSummary = vm.summary ?: return
    val context = LocalContext.current
    val bestStreak = remember(summary) { bestStreakOf(summary.songs) }
    val accuracy = Scoring.accuracy(summary.correct, summary.total)
    var showSongs by remember { mutableStateOf(false) }
    LaunchedEffect(summary) { StageSound.play(context, R.raw.sound_06_settlement_fanfare) }

    val score = summary.score
    val levelName = Scoring.levelOf(score)
    val levelNum = Scoring.levelNumber(score)
    val nextAt = Scoring.nextLevelAt(score)
    val levelProgress = Scoring.levelProgress(score)

    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_04_sky_city_v2),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x33105E6E), Color(0x55083F4E), Color(0x77052F3D))),
            ),
        )
        StageContentFrame {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(40.dp).stageClickable(scaleTo = 0.9f) { vm.quitRun() },
                    contentAlignment = Alignment.Center,
                ) {
                    ChevronGlyph(color = Color.White, modifier = Modifier.size(20.dp), pointLeft = true, strokeWidth = 3.5.dp)
                }
                Text(
                    "本局结算",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(40.dp))
            }

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                // 奖杯 + 缎带
                Box(Modifier.fillMaxWidth().height(146.dp)) {
                    Image(
                        painter = painterResource(R.drawable.badge_21_trophy_gold),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.align(Alignment.TopCenter).size(102.dp),
                    )
                    RibbonBanner(
                        text = when {
                            summary.review -> "复习完成"
                            summary.isNewBest -> "新纪录 · 挑战成功"
                            else -> "挑战成功"
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                        brush = Brush.horizontalGradient(listOf(Color(0xFFFFE896), Color(0xFFF5BC40), Color(0xFFD89824))),
                        textColor = Color(0xFF543300),
                        fontSize = 20,
                    )
                }
                Spacer(Modifier.height(2.dp))

                // 三栏白卡
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xEBFFFFFF))
                        .border(1.5.dp, Color.White, RoundedCornerShape(24.dp))
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        SummaryStatCol(
                            label = if (summary.review) "答对" else "总分",
                            value = if (summary.review) "${summary.correct}/${summary.total}" else "$score",
                            modifier = Modifier.weight(1f),
                        )
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0x220E5A66)))
                        SummaryStatCol("正确率", "$accuracy%", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0x220E5A66)))
                        SummaryStatCol("最高连击", "$bestStreak", Modifier.weight(1f))
                    }
                    if (summary.review && summary.movedOut > 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "移出错题本 ${summary.movedOut} 首",
                            color = Color(0xFF129381),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                // 获得奖励
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("✦", color = Color(0xFFFFE28A), fontSize = 13.sp)
                    Spacer(Modifier.width(6.dp))
                    Text("获得奖励", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(6.dp))
                    Text("✦", color = Color(0xFFFFE28A), fontSize = 13.sp)
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RewardTileLight(R.drawable.badge_42_star_reward, "答对", "${summary.correct}", Modifier.weight(1f))
                    RewardTileLight(R.drawable.badge_46_star_coin, "连对", "$bestStreak", Modifier.weight(1f))
                    RewardTileLight(R.drawable.badge_45_gem_purple_reward, "题数", "${summary.total}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))

                if (!summary.review) {
                    // 当前段位
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xEBFFFFFF))
                            .border(1.5.dp, Color.White, RoundedCornerShape(22.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.badge_47_crown_gold_v4),
                            contentDescription = null,
                            modifier = Modifier.size(50.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text("当前段位", color = Gloss.InkSoft, fontSize = 10.sp, modifier = Modifier.padding(bottom = 2.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(levelName, color = Gloss.Ink, fontSize = 17.sp, fontWeight = FontWeight.Black)
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "Lv.$levelNum",
                                    color = Color(0xFF129381),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            Box(
                                Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)).background(Color(0xFFDFF2EF)),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(levelProgress.coerceIn(0f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFF7DEFDA), Color(0xFF1BAE96)))),
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text("$score / $nextAt", color = Gloss.InkSoft, fontSize = 9.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // 查看本局歌曲
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .stageClickable(scaleTo = 0.95f) { showSongs = true }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.icon_10_list),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "本局歌曲 ${summary.songs.size} 首 · 查看 ›",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlossPillButton(
                    text = "再来一局",
                    onClick = { vm.playAgain() },
                    height = 54.dp,
                    textSize = 20.sp,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xD9FFFFFF))
                        .border(1.5.dp, Color.White, RoundedCornerShape(50))
                        .stageClickable(scaleTo = 0.975f) { vm.quitRun() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("返回大厅", color = Gloss.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        }
        if (showSongs) {
            SummarySongsDialog(summary) { showSongs = false }
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
}

@Composable
private fun SummaryStatCol(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Gloss.Ink, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(2.dp))
        Text(label, color = Gloss.InkSoft, fontSize = 11.sp)
    }
}

@Composable
private fun RewardTileLight(iconRes: Int, label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xE6FFFFFF))
            .border(1.5.dp, Color.White, RoundedCornerShape(18.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(2.dp))
        Text("×$value", color = Gloss.Ink, fontSize = 15.sp, fontWeight = FontWeight.Black)
        Text(label, color = Gloss.InkSoft, fontSize = 9.sp)
    }
}

@Composable
private fun SummarySongsDialog(summary: RunSummary, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFF7FDFB))
                .padding(16.dp),
        ) {
            Text("本局歌曲", color = Gloss.Ink, fontSize = 18.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                summary.songs.forEachIndexed { i, item ->
                    key(i, item.song.songKey) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (item.correct) Color(0x3327C3A3) else Color(0x33E5657F)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (item.correct) "✓" else "✕",
                                    color = if (item.correct) Color(0xFF129A84) else Color(0xFFD95270),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.song.title, color = Gloss.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.song.artist, color = Gloss.InkSoft, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            GlossPillButton(text = "关闭", onClick = onDismiss, height = 44.dp, textSize = 16.sp)
        }
    }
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

// ============================================================
// 浮层：加分飘字 / 开场倒数 / 暂停
// ============================================================

@Composable
private fun ScoreFloatOverlay(vm: GameViewModel) {
    val outcome = vm.outcome ?: return
    if (vm.reduceMotion || !outcome.correct || outcome.review || outcome.scoreDelta <= 0) return
    key(outcome) {
        val progress = remember { Animatable(0f) }
        LaunchedEffect(Unit) { progress.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            RawLottie(
                asset = "lottie/lottie_04_score_float_star.json",
                modifier = Modifier.padding(start = 30.dp, bottom = 70.dp).size(130.dp),
            )
            Text(
                text = "+${outcome.scoreDelta}",
                color = Gloss.Gold,
                fontSize = 34.sp,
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
private fun IntroOverlay(number: Int) {
    val pulse = remember { Animatable(0.82f) }
    LaunchedEffect(number) {
        pulse.snapTo(0.82f)
        pulse.animateTo(1.12f, tween(280, easing = FastOutSlowInEasing))
        pulse.animateTo(1f, tween(170))
    }
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xD9053C48)).clickable { },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("GET READY", color = Gloss.MintBright, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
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
private fun PauseOverlay(onResume: () -> Unit, onQuit: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xD9051F29)).clickable { },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF155968), Color(0xFF0A3642))))
                .border(1.dp, Color(0x665BD9C1), RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 暂停图标
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.width(7.dp).height(26.dp).clip(RoundedCornerShape(3.dp)).background(Gloss.MintBright))
                Box(Modifier.width(7.dp).height(26.dp).clip(RoundedCornerShape(3.dp)).background(Gloss.MintBright))
            }
            Spacer(Modifier.height(8.dp))
            Text("游戏已暂停", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Text("旋律暂停，状态已为你保存", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
            Spacer(Modifier.height(20.dp))
            GlossPillButton(text = "继续挑战", onClick = onResume, height = 50.dp, textSize = 18.sp)
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x26FFFFFF))
                    .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(50))
                    .stageClickable(scaleTo = 0.95f) { onQuit() },
                contentAlignment = Alignment.Center,
            ) {
                Text("退出本局", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}


/** 未揭晓选项里的「频率跳动」占位条：一排小竖条按相位起伏 */
@Composable
private fun MaskedBars(color: Color, modifier: Modifier = Modifier, barCount: Int = 3) {
    val reduce = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "maskedBars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "maskedBarsPhase",
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { i ->
            val alpha = if (reduce) 0.5f else (0.35f + 0.55f * abs(kotlin.math.sin((phase * 6.2832f + i * 1.3f))))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.5f))))
            )
        }
    }
}


/** 道具手绘图标：50:50 分叉线 / 麦克风 / 时钟，不用素材贴图 */
@Composable
private fun ItemGlyph(item: Item, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 2.2.dp.toPx()
        when (item) {
            Item.FIFTY -> {
                // 50:50：左半圆实心 + 右半圆空心（一半一半）
                val r = w * 0.34f
                drawArc(
                    color = color,
                    startAngle = 90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.5f - r, h * 0.5f - r),
                    size = Size(r * 2, r * 2),
                )
                drawArc(
                    color = color,
                    startAngle = 270f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.5f - r, h * 0.5f - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            Item.HINT -> {
                // 麦克风：椭圆 + 支架
                val mic = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(w * 0.35f, h * 0.12f, w * 0.65f, h * 0.55f))
                }
                drawPath(mic, color, style = Stroke(stroke, cap = StrokeCap.Round))
                drawLine(color, Offset(w * 0.5f, h * 0.55f), Offset(w * 0.5f, h * 0.75f), stroke, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.35f, h * 0.75f), Offset(w * 0.65f, h * 0.75f), stroke, cap = StrokeCap.Round)
                drawArc(
                    color, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(w * 0.32f, h * 0.32f),
                    size = androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.36f),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            Item.EXTEND -> {
                // 时钟：圆 + 指针 + 外圈
                drawCircle(color, radius = w * 0.35f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(stroke))
                drawLine(color, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.25f), stroke, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.72f, h * 0.55f), stroke, cap = StrokeCap.Round)
                drawCircle(color, radius = stroke * 0.7f, center = Offset(w * 0.5f, h * 0.5f))
            }
        }
    }
}
