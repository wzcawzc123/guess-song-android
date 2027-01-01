package com.xune.guesssong.ui.kit

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.PlayMode
import com.xune.guesssong.R
import com.xune.guesssong.audio.AudioController
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.game.AnswerOutcome
import com.xune.guesssong.game.Question
import com.xune.guesssong.game.Run
import com.xune.guesssong.game.RunSummary
import com.xune.guesssong.game.SummarySong
import com.xune.guesssong.ui.ChorusPlayerBar
import com.xune.guesssong.ui.CoverLoader
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.kit.LineActionButton
import com.xune.guesssong.ui.design.CelebrateType
import com.xune.guesssong.ui.design.CelebrationHost
import com.xune.guesssong.ui.design.Motion
import com.xune.guesssong.ui.design.RollingValue
import com.xune.guesssong.ui.design.rememberCelebrationState
import com.xune.guesssong.ui.design.rememberStageHaptics
import com.xune.guesssong.ui.stageClickable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

/**
 * 揭晓页（答对 / 答错共用一套骨架，只换主色与文案）。
 *
 * 结构：顶栏 → 判定徽标 + 封面转盘 → 歌名歌手 → 判定信息 → 三栏统计
 *      → 高潮回放 → 收藏/分享 → 下一题。
 *
 * 共用一套的原因：两个页面信息几乎一样，只是情绪不同；
 * 抽成一个骨架后主色一处可调，避免两份样式各自漂移。
 */

@Composable
fun RevealStage(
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
    val revealContext = androidx.compose.ui.platform.LocalContext.current
    val correct = outcome.correct
    val celebration = rememberCelebrationState()

    LaunchedEffect(outcome) {
        StageSound.play(context, if (correct) R.raw.sound_02_correct else R.raw.sound_03_wrong)
        if (correct) {
            if (run.streak >= 2) StageSound.play(context, R.raw.sound_04_streak_up)
            celebration.celebrate(
                if (run.streak >= 3) CelebrateType.Milestone else CelebrateType.Correct,
            )
        }
    }

    // 高潮片段播放数据（片段本身在判分时已自动续播）
    val chorusLen = (question.chorusSeconds * 1000).toLong().coerceAtLeast(1000L)
    val chorusPos = if (vm.playMode == PlayMode.CHORUS) {
        audioState.positionMs.coerceIn(0L, audioState.rangeLengthMs.takeIf { it > 0 } ?: chorusLen)
    } else 0L
    val chorusRange =
        if (vm.playMode == PlayMode.CHORUS && audioState.rangeLengthMs > 0) audioState.rangeLengthMs else chorusLen
    val chorusProgress =
        if (vm.playMode == PlayMode.CHORUS) (chorusPos.toFloat() / chorusRange).coerceIn(0f, 1f) else 0f
    val chorusPlaying = vm.playMode == PlayMode.CHORUS && audioState.phase == AudioController.Phase.PLAYING

    val answeredCount = (run.index + 1).coerceAtLeast(1)
    val accuracy = (run.correct * 100 / answeredCount).coerceIn(0, 100)

    val accent = if (correct) Brand.Mint else Brand.Danger
    val appear = remember { Animatable(0f) }
    LaunchedEffect(outcome) {
        appear.snapTo(0f)
        appear.animateTo(1f, androidx.compose.animation.core.tween(260, easing = Motion.EaseEnter))
    }

    Box(Modifier.fillMaxSize()) {
        SharedStageBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(46.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Brand.Glass)
                        .border(1.dp, Brand.GlassStroke, CircleShape)
                        .stageClickable(scaleTo = 0.9f) { vm.askQuit() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_left),
                        contentDescription = "退出",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            val isWideTwoPane = rememberDeviceForm().isLandscapeTwoPane

            if (isWideTwoPane) {
                // 横屏双栏：左「判定+黑胶+歌名+你的选择/正确答案」，右「三栏统计+播放器+完整三行歌词」
                Row(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth()
                        .weight(1f)
                        .align(Alignment.CenterHorizontally)
                        .verticalScroll(rememberScrollState())
                        .graphicsLayer { alpha = appear.value },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(40.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(0.95f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                // 判定徽标 + 标题
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VerdictBadge(correct = correct, size = 58.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when {
                                        outcome.timedOut -> "超时了"
                                        correct -> "答对了"
                                        else -> "答错了"
                                    },
                                    color = Color.White,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                if (correct && run.streak >= 2) {
                                    Text(
                                        text = "连对 ×${run.streak}",
                                        color = Brand.Gold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            RevealTurntable(coverUrl = song.coverUrl, size = 176.dp)
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = song.title,
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = listOfNotNull(song.artist, song.album.takeIf { it.isNotBlank() })
                                .joinToString(" · "),
                            color = Brand.WhiteDim,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (question.mode != GameMode.TITLE) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${question.mode.label}：${question.correctAnswer}",
                                color = Brand.Gold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        // 答错时交代「你选了什么」
                        if (!correct) {
                            Spacer(Modifier.height(10.dp))
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)) {
                                    AnswerRow(
                                        label = "你选择",
                                        value = when {
                                            outcome.timedOut -> "超时未作答"
                                            else -> question.options.getOrNull(vm.questionChosenIndex ?: -1) ?: "—"
                                        },
                                        color = Brand.Danger,
                                    )
                                    Spacer(Modifier.height(7.dp))
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1AFFFFFF)))
                                    Spacer(Modifier.height(7.dp))
                                    AnswerRow(label = "正确答案", value = question.correctAnswer, color = Brand.MintBright)
                            }
                        }


                    }
                    Column(
                        modifier = Modifier.weight(1.05f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                Spacer(Modifier.height(12.dp))

                        // 三栏统计
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatLine(
                                label = "本题得分",
                                value = if (outcome.review) "—" else "+${outcome.scoreDelta}",
                                valueColor = if (correct) Brand.Gold else Brand.Danger,
                                modifier = Modifier.weight(1f),
                            )
                            StatLine(
                                label = "连击",
                                value = "×${run.streak}",
                                valueColor = Brand.Gold,
                                modifier = Modifier.weight(1f),
                            )
                            StatLine(
                                label = "正确率",
                                value = "$accuracy%",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        val bd = outcome.breakdown
                        val extra = buildList {
                            if (bd.timeBonus > 0) add("速度 +${bd.timeBonus}")
                            if (bd.streakBonus > 0) add("连对 +${bd.streakBonus}")
                            if (bd.replayPenalty > 0) add("重听 -${bd.replayPenalty}")
                            if (bd.itemPenalty > 0) add("道具 -${bd.itemPenalty}")
                        }
                        if (extra.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = extra.joinToString(" · "),
                                color = Brand.WhiteDim,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        ChorusPlayerBar(
                            vm = vm,
                            audioState = audioState,
                            pos = chorusPos,
                            range = chorusRange,
                            progress = chorusProgress,
                            playing = chorusPlaying,
                            modifier = Modifier.fillMaxWidth(),
                            extraLabel = if (song.externalUrl.isNotBlank()) "完整版" else null,
                            onExtra = if (song.externalUrl.isNotBlank()) {
                                { com.xune.guesssong.ui.openFullVersion(revealContext, song.externalUrl) }
                            } else null,
                        )

                        if (question.lyrics.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            LyricLines(
                                lines = question.lyrics,
                                currentMs = (question.chorusStartSec * 1000).toLong() + chorusPos,
                                highlightAll = question.mode == GameMode.LYRIC,
                            )
                        }
                        Spacer(Modifier.height(6.dp))

                    }
                }
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .graphicsLayer { alpha = appear.value },
                    ) {
                // 判定徽标 + 标题
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VerdictBadge(correct = correct, size = 58.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when {
                                        outcome.timedOut -> "超时了"
                                        correct -> "答对了"
                                        else -> "答错了"
                                    },
                                    color = Color.White,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                if (correct && run.streak >= 2) {
                                    Text(
                                        text = "连对 ×${run.streak}",
                                        color = Brand.Gold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            RevealTurntable(coverUrl = song.coverUrl, size = 176.dp)
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = song.title,
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = listOfNotNull(song.artist, song.album.takeIf { it.isNotBlank() })
                                .joinToString(" · "),
                            color = Brand.WhiteDim,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (question.mode != GameMode.TITLE) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${question.mode.label}：${question.correctAnswer}",
                                color = Brand.Gold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        // 答错时交代「你选了什么」
                        if (!correct) {
                            Spacer(Modifier.height(10.dp))
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)) {
                                    AnswerRow(
                                        label = "你选择",
                                        value = when {
                                            outcome.timedOut -> "超时未作答"
                                            else -> question.options.getOrNull(vm.questionChosenIndex ?: -1) ?: "—"
                                        },
                                        color = Brand.Danger,
                                    )
                                    Spacer(Modifier.height(7.dp))
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1AFFFFFF)))
                                    Spacer(Modifier.height(7.dp))
                                    AnswerRow(label = "正确答案", value = question.correctAnswer, color = Brand.MintBright)
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // 三栏统计
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatLine(
                                label = "本题得分",
                                value = if (outcome.review) "—" else "+${outcome.scoreDelta}",
                                valueColor = if (correct) Brand.Gold else Brand.Danger,
                                modifier = Modifier.weight(1f),
                            )
                            StatLine(
                                label = "连击",
                                value = "×${run.streak}",
                                valueColor = Brand.Gold,
                                modifier = Modifier.weight(1f),
                            )
                            StatLine(
                                label = "正确率",
                                value = "$accuracy%",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        val bd = outcome.breakdown
                        val extra = buildList {
                            if (bd.timeBonus > 0) add("速度 +${bd.timeBonus}")
                            if (bd.streakBonus > 0) add("连对 +${bd.streakBonus}")
                            if (bd.replayPenalty > 0) add("重听 -${bd.replayPenalty}")
                            if (bd.itemPenalty > 0) add("道具 -${bd.itemPenalty}")
                        }
                        if (extra.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = extra.joinToString(" · "),
                                color = Brand.WhiteDim,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        ChorusPlayerBar(
                            vm = vm,
                            audioState = audioState,
                            pos = chorusPos,
                            range = chorusRange,
                            progress = chorusProgress,
                            playing = chorusPlaying,
                            modifier = Modifier.fillMaxWidth(),
                            extraLabel = if (song.externalUrl.isNotBlank()) "完整版" else null,
                            onExtra = if (song.externalUrl.isNotBlank()) {
                                { com.xune.guesssong.ui.openFullVersion(revealContext, song.externalUrl) }
                            } else null,
                        )

                        if (question.lyrics.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            LyricLines(
                                lines = question.lyrics,
                                currentMs = (question.chorusStartSec * 1000).toLong() + chorusPos,
                                highlightAll = question.mode == GameMode.LYRIC,
                            )
                        }
                        Spacer(Modifier.height(6.dp))

                    }
                }
            }

            // 底部操作栏：一条贯通细线 + 左收藏 / 中下一题 / 右分享（三栏对称）
            Column(Modifier.widthIn(max = if (isWideTwoPane) 1040.dp else 620.dp).fillMaxWidth().align(Alignment.CenterHorizontally)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1AFFFFFF)))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .stageClickable(scaleTo = 0.94f) {
                                haptics.select()
                                val on = vm.toggleFavorite(song)
                                if (on) StageSound.play(context, R.raw.sound_08_favorite_sparkle)
                            }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_heart),
                                contentDescription = null,
                                tint = if (favorite) Brand.Gold else Color(0x99FFFFFF),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(if (favorite) "已收藏" else "收藏", fontSize = 10.sp, color = if (favorite) Brand.Gold else Color(0x80FFFFFF))
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .stageClickable(scaleTo = 0.96f) {
                                haptics.submit()
                                vm.next()
                            }
                            .padding(horizontal = 22.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = if (run.isLast || outcome.summary != null) "查看结算" else "下一题",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White,
                            letterSpacing = 3.sp,
                        )
                        Box(Modifier.width(28.dp).height(2.dp).background(Brand.Mint))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .stageClickable(scaleTo = 0.94f) {
                                shareSong(context, "我在《弦音》${if (correct) "答对" else "遇到"}《${song.title}》—— ${song.artist}")
                            }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_share),
                                contentDescription = null,
                                tint = Color(0x99FFFFFF),
                                modifier = Modifier.size(18.dp),
                            )
                            Text("分享", fontSize = 10.sp, color = Color(0x80FFFFFF))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        CelebrationHost(celebration)
    }
}

@Composable
private fun AnswerRow(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Brand.WhiteDim, fontSize = 11.sp, modifier = Modifier.width(60.dp))
        Text(
            text = value,
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MiniPill(text: String, iconRes: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.06f))
            .stageClickable(scaleTo = 0.94f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Brand.WhiteDim,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(text = text, color = Brand.WhiteDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

private fun shareSong(context: android.content.Context, text: String) {
    runCatching {
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, text)
        }
        context.startActivity(
            android.content.Intent.createChooser(send, "分享").addFlags(
                android.content.Intent.FLAG_ACTIVITY_NEW_TASK,
            ),
        )
    }
}

// ============================================================
// 结算
// ============================================================

@Composable
fun SummaryStage(vm: GameViewModel, run: Run) {
    val summary: RunSummary = vm.summary ?: return
    val context = LocalContext.current
    val bestStreak = remember(summary) { bestStreakOf(summary.songs) }
    val accuracy = Scoring.accuracy(summary.correct, summary.total)
    var showSongs by remember { mutableStateOf(false) }
    val celebration = rememberCelebrationState()
    val score = summary.score
    val levelName = Scoring.levelOf(score)
    val levelNum = Scoring.levelNumber(score)
    val nextAt = Scoring.nextLevelAt(score)
    val levelProgress = Scoring.levelProgress(score)

    LaunchedEffect(summary) {
        StageSound.play(context, R.raw.sound_06_settlement_fanfare)
        if (!summary.review) celebration.celebrate(CelebrateType.Victory)
    }

    Box(Modifier.fillMaxSize()) {
        SharedStageBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(46.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Brand.Glass)
                        .border(1.dp, Brand.GlassStroke, CircleShape)
                        .stageClickable(scaleTo = 0.9f) { vm.quitRun() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_left),
                        contentDescription = "返回",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = "本局结算",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(38.dp))
            }

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                // 头图：奖杯 + 光晕
                Box(Modifier.fillMaxWidth().height(112.dp), contentAlignment = Alignment.Center) {
                    HaloDisc(size = 168.dp)
                    Icon(
                        painter = painterResource(R.drawable.ic_trophy),
                        contentDescription = null,
                        tint = Brand.Gold,
                        modifier = Modifier.size(72.dp),
                    )
                }

                // 标题
                Text(
                    text = when {
                        summary.review -> "复习完成"
                        summary.isNewBest -> "新纪录"
                        else -> "挑战成功"
                    },
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (summary.isNewBest && !summary.review) {
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Brand.Gold.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_star),
                                contentDescription = null,
                                tint = Brand.Gold,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("打破个人最好成绩", color = Brand.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 总分：大字落在舞台上 + 细线统计（母版语言，无玻璃框）
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (summary.review) "答对题数" else "总分",
                        color = Brand.WhiteDim,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    if (summary.review) {
                        Text(
                            text = "${summary.correct} / ${summary.total}",
                            color = Color.White,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 2.sp,
                        )
                    } else {
                        RollingValue(value = score) { v ->
                            Text(
                                text = "$v",
                                color = Brand.GoldBright,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Light,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatLine("正确率", "$accuracy%", Color.White, Modifier.weight(1f))
                        StatLine("最高连击", "$bestStreak", Brand.Gold, Modifier.weight(1f))
                        StatLine("题数", "${summary.total}", Color.White, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (!summary.review) {
                    Spacer(Modifier.height(14.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(levelName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.width(6.dp))
                            Text("Lv.$levelNum", color = Brand.Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("$score / $nextAt", color = Brand.WhiteDim, fontSize = 10.sp)
                        }
                        StageProgress(progress = levelProgress, height = 3.dp)
                    }
                }

                if (summary.review && summary.movedOut > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "移出错题本 ${summary.movedOut} 首",
                        color = Brand.MintBright,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Row(
                        modifier = Modifier
                            .stageClickable(scaleTo = 0.95f) { showSongs = true }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_nav_cards),
                            contentDescription = null,
                            tint = Brand.WhiteDim,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "本局歌曲 ${summary.songs.size} 首 · 查看",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                LineActionButton(
                    text = "再来一局",
                    onClick = { vm.playAgain() },
                    fontSize = 21,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .stageClickable(scaleTo = 0.97f) { vm.quitRun() }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("返回大厅", color = Brand.WhiteDim, fontSize = 13.sp)
            }
            Spacer(Modifier.height(6.dp))
        }

        if (showSongs) SummarySongsDialog(summary) { showSongs = false }
        CelebrationHost(celebration)
    }
}

@Composable
private fun SummarySongsDialog(summary: RunSummary, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brand.NightMid)
                .border(1.dp, Brand.GlassStroke, RoundedCornerShape(24.dp))
                .padding(16.dp),
        ) {
            Text("本局歌曲", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(10.dp))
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
                                    .background(
                                        if (item.correct) Brand.Mint.copy(alpha = 0.18f)
                                        else Brand.Danger.copy(alpha = 0.18f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (item.correct) R.drawable.ic_tick else R.drawable.ic_cross,
                                    ),
                                    contentDescription = null,
                                    tint = if (item.correct) Brand.Mint else Brand.Danger,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.song.title,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    item.song.artist,
                                    color = Brand.WhiteDim,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            StageButton(text = "关闭", onClick = onDismiss, height = 44.dp)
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
