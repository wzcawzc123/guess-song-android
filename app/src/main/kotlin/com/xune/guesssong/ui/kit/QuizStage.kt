package com.xune.guesssong.ui.kit

import android.media.MediaPlayer
import androidx.annotation.RawRes
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import com.xune.guesssong.game.Item
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.PlayMode
import com.xune.guesssong.R
import com.xune.guesssong.audio.AudioController
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.game.Question
import com.xune.guesssong.game.Run
import com.xune.guesssong.ui.LocalReduceMotion
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.design.LiveWaveform
import com.xune.guesssong.ui.design.RingProgress
import com.xune.guesssong.ui.design.rememberBreath
import com.xune.guesssong.ui.design.rememberIsTablet
import com.xune.guesssong.ui.design.rememberStageHaptics
import com.xune.guesssong.ui.design.rememberVinylRotation
import com.xune.guesssong.ui.kit.StageBeams
import com.xune.guesssong.ui.kit.StickerBadge
import com.xune.guesssong.ui.kit.StageFloor
import com.xune.guesssong.ui.kit.ThickButton
import com.xune.guesssong.ui.stageClickable
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

/**
 * 答题舞台（夜幕版）。
 *
 * 全部视觉自绘 + 复用 VinylDisc，不使用旧素材包。
 * 布局：顶栏 / HUD（连对·倒计时·得分）/ 唱片+波形 / 操作药丸 / 道具 / 选项。
 */

/** 极简音效播放：一次一个实例，播完释放；任何失败都静默（无音效不影响游戏）。 */
internal object StageSound {
    private var player: MediaPlayer? = null

    fun play(context: android.content.Context, @RawRes res: Int) {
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

@Composable
internal fun rememberClickSfx(): () -> Unit {
    val ctx = LocalContext.current
    return remember(ctx) { { StageSound.play(ctx, R.raw.sound_01_click) } }
}

@Composable
fun QuizStage(
    vm: GameViewModel,
    run: Run,
    question: Question,
    audioState: AudioController.State,
) {
    val haptics = rememberStageHaptics()
    val clickSfx = rememberClickSfx()
    val reduce = vm.reduceMotion || LocalReduceMotion.current
    val form = rememberDeviceForm()
    val tabletWide = form.isLandscapeTwoPane

    LaunchedEffect(vm.streakBurst) { if (vm.streakBurst > 0) haptics.combo() }
    LaunchedEffect(vm.timeoutSignal) { if (vm.timeoutSignal > 0) haptics.timeout() }

    // 开场 3-2-1：倒计时结束才真正开始播放片段
    var introActive by remember { mutableStateOf(false) }
    var introNumber by remember { mutableIntStateOf(0) }
    LaunchedEffect(introActive) {
        if (introActive) {
            for (n in 3 downTo 1) {
                introNumber = n
                haptics.tick()
                delay(620)
            }
            introNumber = 0
            delay(160)
            introActive = false
            vm.playClip()
        }
    }

    val playing = vm.playMode == PlayMode.CLIP && audioState.phase == AudioController.Phase.PLAYING
    val chorusPlaying = vm.playMode == PlayMode.CHORUS && audioState.phase == AudioController.Phase.PLAYING
    val urgent = !vm.answered && vm.started && vm.countdownMs <= 5000L
    val warn = !vm.answered && vm.started && vm.countdownMs in 5001L..8000L
    val ringColor = if (urgent || warn) Brand.MintBright else Brand.Mint
    val ringProgress =
        if (vm.started) (vm.countdownMs.toFloat() / Scoring.QUESTION_TIME_MS).coerceIn(0f, 1f) else 1f
    val seconds =
        if (vm.started) ((vm.countdownMs + 999) / 1000).coerceAtLeast(0).toString()
        else (Scoring.QUESTION_TIME_MS / 1000).toString()

    // 倒计时最后 10 秒滴答
    val ctx = LocalContext.current
    LaunchedEffect(seconds, vm.started, vm.answered) {
        if (vm.started && !vm.answered && !reduce) {
            val s = seconds.toIntOrNull() ?: 0
            if (s in 1..10) StageSound.play(ctx, R.raw.sound_05_countdown_tick)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && vm.revealed && !vm.answered && !vm.isPaused && !introActive) {
                    val idx = when (e.key) {
                        Key.One, Key.A -> 0
                        Key.Two, Key.B -> 1
                        Key.Three, Key.C -> 2
                        Key.Four, Key.D -> 3
                        else -> -1
                    }
                    if (idx in question.options.indices && idx !in vm.eliminated) {
                        haptics.select()
                        vm.chooseOption(idx)
                        true
                    } else false
                } else false
            },
    ) {
        SharedStageBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = if (tabletWide) 40.dp else 16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            QuizTopBar(
                title = if (run.endless) "第 ${run.index + 1} 题" else "第 ${run.index + 1} / ${run.total} 题",
                subtitle = when {
                    run.review -> "复习局 · 不计分"
                    run.label.isNotBlank() -> run.label
                    else -> ""
                },
                onQuit = { vm.askQuit() },
                onPause = { if (vm.started && !vm.answered) vm.pauseGame() },
            )

            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (!tabletWide) {
                    QuizHud(
                        streak = run.streak,
                        ringProgress = ringProgress,
                        ringColor = ringColor,
                        seconds = seconds,
                        started = vm.started,
                        scoreText = if (run.review) "—" else "+${run.score}",
                        scoreLabel = if (run.review) "复习局" else "得分",
                    )
                }

                if (tabletWide) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1040.dp)
                            .fillMaxWidth()
                            .weight(1f)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(40.dp),
                    ) {
                        Box(Modifier.weight(0.9f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (question.mode == GameMode.LYRIC) {
                                LyricQuizStage(question.lyrics, size = if (!form.isTablet) 170.dp else 240.dp)
                            } else {
                                Turntable(active = playing || chorusPlaying, size = if (!form.isTablet) 170.dp else if (form.heightDp >= 700) 280.dp else 230.dp)
                            }
                        }
                        Column(Modifier.weight(1.1f)) {
                            QuizHud(
                                streak = run.streak,
                                ringProgress = ringProgress,
                                ringColor = ringColor,
                                seconds = seconds,
                                started = vm.started,
                                scoreText = if (run.review) "—" else "+${run.score}",
                                scoreLabel = if (run.review) "复习局" else "得分",
                            )
                            Spacer(Modifier.height(8.dp))
                            QuizControls(vm, question, audioState, playing, chorusPlaying) {
                                introActive = true
                                clickSfx()
                            }
                            Spacer(Modifier.height(8.dp))
                            ItemRow(vm)
                            Spacer(Modifier.height(10.dp))
                            OptionsList(vm, question)
                        }
                    }
                } else {
                    val cfg = LocalConfiguration.current
                    val tabletPortrait = form.isTablet
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = if (tabletPortrait) 560.dp else 2000.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(Modifier.height(if (tabletPortrait) 36.dp else 26.dp))
                            if (question.mode == GameMode.LYRIC) {
                                LyricQuizStage(
                                    question.lyrics,
                                    size = if (tabletPortrait) 210.dp else 165.dp,
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                )
                            } else {
                                Turntable(
                                    active = playing || chorusPlaying,
                                    size = if (tabletPortrait) 232.dp else 186.dp,
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                )
                            }
                            Spacer(Modifier.height(if (tabletPortrait) 18.dp else 10.dp))
                            QuizControls(vm, question, audioState, playing, chorusPlaying) {
                                introActive = true
                                clickSfx()
                            }
                            Spacer(Modifier.height(10.dp))
                            ItemRow(vm)
                            Spacer(Modifier.height(14.dp))
                            OptionsList(vm, question)
                            Spacer(Modifier.height(if (tabletPortrait) 36.dp else 28.dp))
                        }
                    }
                }
            }
        }

        if (introActive) CountdownOverlay(number = introNumber)
    }
}

// ============================================================
// 背景
// ============================================================

/** 夜幕 + 中央聚光 + 底部声波弧。计时紧迫时聚光转红，形成「舞台在催你」的压迫感。 */
@Composable
private fun QuizBackdrop(urgent: Boolean) {
    val breath by rememberBreath(periodMs = 2800, low = 0.88f)
    val glow = if (urgent) Brand.Danger else Brand.Mint
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(520.dp)
                .graphicsLayer { scaleX = breath; scaleY = breath }
                .background(
                    Brush.radialGradient(
                        listOf(glow.copy(alpha = 0.20f), glow.copy(alpha = 0.05f), Color.Transparent),
                        radius = 780f,
                    ),
                ),
        )
        StageFloor(Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            // 底部同心声波弧：比粒子更「舞台」，又不抢内容
            val baseY = size.height * 1.02f
            val midX = size.width / 2f
            repeat(5) { i ->
                val r = size.width * (0.55f + i * 0.22f)
                drawArc(
                    color = Brand.MintBright.copy(alpha = 0.055f - i * 0.009f),
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(midX - r, baseY - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(1.4f),
                )
            }
        }
    }
}

// ============================================================
// 顶栏 / HUD
// ============================================================

@Composable
private fun QuizTopBar(
    title: String,
    subtitle: String,
    onQuit: () -> Unit,
    onPause: () -> Unit,
) {
    val haptics = rememberStageHaptics()
    Row(
        modifier = Modifier.fillMaxWidth().height(46.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(60.dp), contentAlignment = Alignment.CenterStart) {
            RoundIconButton(onClick = { haptics.select(); onQuit() }) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_left),
                    contentDescription = "退出",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = Brand.WhiteDim,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(Modifier.width(60.dp), contentAlignment = Alignment.CenterEnd) {
            RoundIconButton(onClick = { haptics.select(); onPause() }) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(2) {
                        Box(
                            Modifier
                                .width(4.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundIconButton(
    size: Dp = 38.dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brand.Glass)
            .border(1.dp, Brand.GlassStroke, CircleShape)
            .stageClickable(scaleTo = 0.90f, haptic = false, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** 三列 HUD：连对 / 倒计时 / 得分。左右等宽，中间精确居中。 */
@Composable
private fun QuizHud(
    streak: Int,
    ringProgress: Float,
    ringColor: Color,
    seconds: String,
    started: Boolean,
    scoreText: String,
    scoreLabel: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (streak > 0) Brand.Gold.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_fire),
                    contentDescription = null,
                    tint = if (streak > 0) Brand.Gold else Brand.WhiteDim,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text("连对", color = Brand.WhiteDim, fontSize = 9.sp)
                Text(
                    text = if (streak > 0) "×$streak" else "0",
                    color = if (streak > 0) Brand.Gold else Brand.WhiteDim,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }

        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            RingProgress(
                progress = ringProgress,
                stroke = 5.dp,
                color = ringColor,
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = seconds,
                color = if (started) ringColor else Brand.WhiteDim,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black,
            )
        }

        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(scoreLabel, color = Brand.WhiteDim, fontSize = 9.sp)
            Text(
                text = scoreText,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

// ============================================================
// 唱片 + 波形
// ============================================================

/** 舞台主视觉：呼吸聚光 + 落地阴影 + 旋转黑胶 + 上方实时波形。 */
@Composable
private fun Turntable(
    active: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val angle by rememberVinylRotation(periodMs = if (active) 3200 else 14000)
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        LiveWaveform(
            modifier = Modifier.width(size * 0.52f).height(14.dp),
            bars = 26,
            active = active,
            color = Brand.Mint.copy(alpha = 0.5f),
            peakColor = Brand.MintBright,
            periodMs = 3600,
        )
        Spacer(Modifier.height(8.dp))
        VinylDisc(angle = angle, size = size, tiltDeg = 20f)
    }
}

// ============================================================
// 操作区 / 道具 / 选项
// ============================================================

@Composable
private fun QuizControls(
    vm: GameViewModel,
    question: Question,
    audioState: AudioController.State,
    playing: Boolean,
    chorusPlaying: Boolean,
    onIntroStart: () -> Unit,
) {
    val haptics = rememberStageHaptics()
    val clickSfx = rememberClickSfx()

    // 固定槽高：未开局 CTA 与开局后操作行同槽垂直居中，切换时下方道具/选项零位移
    Box(modifier = Modifier.fillMaxWidth().height(58.dp), contentAlignment = Alignment.Center) {
    if (!vm.started) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            LineActionButton(text = "开始听歌", onClick = onIntroStart, fontSize = 21)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StagePill(
                text = if (vm.replays > 0) "重听 -15 ×${vm.replays}" else "重听 -15",
                iconRes = R.drawable.ic_refresh,
            ) { clickSfx(); vm.replayClip() }
            // 已显示后保留原位占位（不可见不点击），避免「重听/换音源」横向回缩跳动
            Box(modifier = Modifier.graphicsLayer { alpha = if (vm.revealed) 0f else 1f }) {
                StagePill(text = "显示选项", iconRes = R.drawable.ic_question) {
                    if (!vm.revealed) {
                        haptics.select()
                        clickSfx()
                        vm.revealOptions()
                    }
                }
            }
            if ((vm.currentQuestion?.sources?.size ?: 0) > 1) {
                StagePill(text = "换音源", iconRes = R.drawable.ic_audio_waves) {
                    clickSfx(); vm.switchSource()
                }
            }
        }
    }
    }

    // 信息行：状态提示 + 音源；出错时给重试
    val infoParts = buildList {
        if (vm.started && vm.stageHint.isNotBlank() && !vm.revealed) add(vm.stageHint)
        if (vm.sourceLine.isNotBlank()) add(vm.sourceLine)
    }
    val infoLine = infoParts.joinToString(" · ")
    Box(Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.Center) {
        if (vm.playbackError != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brand.Danger.copy(alpha = 0.16f))
                    .stageClickable(scaleTo = 0.96f) { vm.retryPlayback() }
                    .padding(horizontal = 12.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "音源不可用 · 点击重试",
                    color = Color(0xFFFFC2CE),
                    fontSize = 10.sp,
                    maxLines = 1,
                )
            }
        } else if (infoLine.isNotBlank()) {
            Text(
                text = infoLine,
                color = Brand.WhiteDim,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }

    vm.hintInfo?.let { h ->
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brand.Gold.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_info),
                    contentDescription = null,
                    tint = Brand.Gold,
                    modifier = Modifier.size(11.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "歌手 ${h.artist} · ${h.year?.let { "$it 年" } ?: "年份未知"}",
                    color = Brand.Gold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** 操作药丸：玻璃底 + 小图标 + 文案。 */
@Composable
private fun StagePill(text: String, iconRes: Int, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .stageClickable(scaleTo = 0.95f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Brand.MintBright,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
        Box(Modifier.width(22.dp).height(1.5.dp).background(Brand.Mint.copy(alpha = 0.7f)))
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
private fun ItemRow(vm: GameViewModel) {
    val haptics = rememberStageHaptics()
    val clickSfx = rememberClickSfx()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Item.entries.forEach { item ->
            val enabled = itemEnabled(vm, item)
            val used = item in vm.itemsUsed
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (enabled) {
                                Modifier.stageClickable(scaleTo = 0.95f) {
                                    clickSfx(); haptics.select(); vm.useItem(item)
                                }
                            } else Modifier,
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(
                            when (item) {
                                Item.FIFTY -> R.drawable.ic_cards
                                Item.HINT -> R.drawable.ic_info
                                Item.EXTEND -> R.drawable.ic_lightning
                            },
                        ),
                        contentDescription = null,
                        tint = if (enabled) Brand.MintBright else Brand.WhiteDim,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (used) "${item.label}·已用" else item.label,
                        color = if (enabled) Color(0xD9FFFFFF) else Brand.WhiteDim,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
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
    val isTablet = rememberDeviceForm().let { it.isTablet || it.isLandscapeTwoPane }
    // 选项实现只写一次，手机竖排 / 平板 2×2 共用，避免两套样式走样
    val renderOption: @Composable (Int) -> Unit = { index ->
        val text = question.options[index]
        val eliminated = index in vm.eliminated
        val isCorrect = answered && index == question.correctIndex
        val isChosen = answered && index == vm.chosenIndex
        val clickable = revealed && !answered && !eliminated
        val shape = RoundedCornerShape(16.dp)
        val bgBrush: Brush
        val borderColor: Color
        val contentColor: Color
        val badgeBg: Brush
        val badgeText: Color
        when {
            isCorrect -> {
                bgBrush = Brush.horizontalGradient(listOf(Brand.MintDeep, Brand.Mint))
                borderColor = Brand.MintBright
                contentColor = Color.White
                badgeBg = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.85f)),
                )
                badgeText = Brand.MintDeep
            }
            isChosen -> {
                bgBrush = Brush.horizontalGradient(
                    listOf(Brand.Danger.copy(alpha = 0.85f), Brand.Danger.copy(alpha = 0.55f)),
                )
                borderColor = Brand.Danger
                contentColor = Color.White
                badgeBg = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.18f)),
                )
                badgeText = Color.White
            }
            answered -> {
                bgBrush = Brush.horizontalGradient(listOf(Brand.Glass, Brand.Glass))
                borderColor = Brand.GlassStroke
                contentColor = Brand.WhiteDim
                badgeBg = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.06f)),
                )
                badgeText = Brand.WhiteDim
            }
            else -> {
                bgBrush = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.03f)),
                )
                borderColor = Color(0x1FFFFFFF)
                contentColor = Color.White
                badgeBg = Brush.horizontalGradient(
                    listOf(Brand.Mint.copy(alpha = 0.34f), Brand.MintDeep.copy(alpha = 0.30f)),
                )
                badgeText = Brand.MintBright
            }
        }
        val alpha = when {
            eliminated && !answered -> 0.32f
            eliminated && answered && !isCorrect && !isChosen -> 0.32f
            answered && !isCorrect && !isChosen -> 0.45f
            else -> 1f
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (rememberDeviceForm().isLandscapeTwoPane) 54.dp else 48.dp)
                .graphicsLayer { this.alpha = alpha }
                .clip(shape)
                .background(bgBrush, shape)
                .border(1.dp, borderColor, shape)
                .then(
                    if (clickable) {
                        Modifier.stageClickable(scaleTo = 0.975f) {
                            clickSfx()
                            if (index == question.correctIndex) haptics.correct() else haptics.wrong()
                            vm.chooseOption(index)
                        }
                    } else Modifier,
                )
                .padding(start = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter.getOrElse(index) { "?" },
                    color = badgeText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (revealed) {
                    Text(
                        text = text,
                        color = contentColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (eliminated && !answered) TextDecoration.LineThrough else null,
                    )
                } else {
                    MaskedBars(
                        color = Brand.MintBright,
                        modifier = Modifier.fillMaxWidth().height(20.dp),
                    )
                }
            }
            when {
                isCorrect -> Box(
                    Modifier.size(22.dp).clip(CircleShape).background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    StickerBadge(
                        res = R.drawable.k_checkmark,
                        tint = Brand.MintDeep,
                        size = 18.dp,
                    )
                }
                isChosen -> Box(
                    Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.26f)),
                    contentAlignment = Alignment.Center,
                ) {
                    StickerBadge(
                        res = R.drawable.k_cross,
                        tint = Color.White,
                        size = 18.dp,
                    )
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
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            question.options.indices.forEach { index -> renderOption(index) }
        }
    }
}

/** 未揭晓选项里的「频率跳动」占位条：三个点按相位起伏。 */
@Composable
fun MaskedBars(color: Color, modifier: Modifier = Modifier) {
    val reduce = LocalReduceMotion.current
    val phase by rememberBreath(periodMs = 1100, low = 0f)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.Start),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { i ->
            val alpha = if (reduce) 0.5f else {
                val w = kotlin.math.sin((phase * 6.2832f + i * 1.3f)).toFloat()
                (0.30f + 0.50f * (w + 1f) / 2f)
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = alpha)),
            )
        }
    }
}

/** 道具手绘图标：50:50 分叉线 / 麦克风 / 时钟，不用素材贴图。 */
@Composable
fun ItemGlyph(item: Item, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 2.2.dp.toPx()
        when (item) {
            Item.FIFTY -> {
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
                val mic = Path().apply {
                    addOval(Rect(w * 0.35f, h * 0.12f, w * 0.65f, h * 0.55f))
                }
                drawPath(mic, color, style = Stroke(stroke, cap = StrokeCap.Round))
                drawLine(color, Offset(w * 0.5f, h * 0.55f), Offset(w * 0.5f, h * 0.78f), stroke, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.34f, h * 0.78f), Offset(w * 0.66f, h * 0.78f), stroke, cap = StrokeCap.Round)
                drawArc(
                    color, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(w * 0.30f, h * 0.30f),
                    size = Size(w * 0.40f, h * 0.40f),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            Item.EXTEND -> {
                drawCircle(color, radius = w * 0.35f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(stroke))
                drawLine(color, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.25f), stroke, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.72f, h * 0.55f), stroke, cap = StrokeCap.Round)
                drawCircle(color, radius = stroke * 0.7f, center = Offset(w * 0.5f, h * 0.5f))
            }
        }
    }
}
