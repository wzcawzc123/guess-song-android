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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.PlayMode
import com.xune.guesssong.Screen
import com.xune.guesssong.audio.AudioController
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.game.Question
import com.xune.guesssong.game.Run
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Music1
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun GameScreen(vm: GameViewModel) {
    val run = vm.run
    if (run == null) {
        vm.navigate(Screen.Home)
        return
    }
    if (vm.showSummary) {
        SummaryContent(vm, run)
    } else {
        QuestionContent(vm, run)
    }
}

@Composable
private fun QuestionContent(vm: GameViewModel, run: Run) {
    val question = run.current
    val audioState by vm.audio.state.collectAsState()
    val scrollState = rememberScrollState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        topBar = {
            SmallTopAppBar(
                title = run.label,
                subtitle = "第 ${run.index + 1} / ${run.total} 题 · ${run.difficulty.label}",
                navigationIcon = {
                    IconButton(onClick = { vm.quitRun() }) {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Close1),
                            contentDescription = "退出本局",
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
                actions = {
                    Text(
                        text = "${run.score} 分",
                        style = MiuixTheme.textStyles.title4,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 16.dp),
                    )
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
            CountdownBar(vm)
            Spacer(Modifier.height(10.dp))
            StageCard(vm, question, audioState)
            Spacer(Modifier.height(14.dp))
            SmallTitle("选出正确的歌名", modifier = Modifier.padding(horizontal = 0.dp))
            OptionsSection(vm, question)
            if (question.answered) {
                Spacer(Modifier.height(14.dp))
                RevealSection(vm, question, run, audioState)
            }
        }
    }
}

@Composable
private fun CountdownBar(vm: GameViewModel) {
    val remaining = vm.countdownMs
    val total = Scoring.QUESTION_TIME_MS.toFloat()
    val fraction = when {
        remaining == null -> 1f
        else -> (remaining / total).coerceIn(0f, 1f)
    }
    val urgent = remaining != null && remaining <= Scoring.OPTIONS_REVEAL_MS
    val seconds = when {
        remaining == null -> "30"
        else -> ((remaining + 999) / 1000).coerceAtLeast(0).toString()
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "倒计时",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (vm.countdownStarted) "${seconds}s" else "30s",
            style = MiuixTheme.textStyles.title4,
            color = if (urgent) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary,
        )
    }
    Spacer(Modifier.height(6.dp))
    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
    if (!vm.countdownStarted) {
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (vm.currentQuestion?.answered == true) "" else "点「播放片段」后开始 30 秒倒计时，剩 8 秒自动亮出选项",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun StageCard(vm: GameViewModel, question: Question, audioState: AudioController.State) {
    val clipTotalMs = question.clipSeconds * 1000L
    val preparing = audioState.phase == AudioController.Phase.PREPARING && vm.playMode == PlayMode.CLIP
    val playing = audioState.phase == AudioController.Phase.PLAYING && vm.playMode == PlayMode.CLIP
    Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Music1),
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                    tint = MiuixTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (question.answered) "揭晓阶段" else if (playing) "正在播放片段…" else if (preparing) "正在加载片段…" else "听片段，猜歌名",
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = vm.audioNotice.ifEmpty { "点「播放片段」听一段" },
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        if (vm.countdownStarted && !question.answered) {
            Spacer(Modifier.height(10.dp))
            val clipPosition = if (vm.playMode == PlayMode.CLIP) audioState.positionMs.coerceAtMost(clipTotalMs) else 0L
            LinearProgressIndicator(
                progress = { if (clipTotalMs <= 0) 0f else (clipPosition.toFloat() / clipTotalMs).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${formatMs(clipPosition)} / ${formatMs(clipTotalMs)}",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.weight(1f),
                )
                if (vm.sourceLabel.isNotEmpty()) {
                    Text(
                        text = vm.sourceLabel,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val error = vm.playbackError
        if (error != null) {
            Text(
                text = "音源不可用：$error",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.error,
            )
            Spacer(Modifier.height(8.dp))
            TextButton(
                text = "重试播放",
                onClick = { vm.retryPlayback() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        } else if (!question.answered) {
            if (preparing) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    InfiniteProgressIndicator(modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("正在缓冲音频…", style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
            } else {
                Button(
                    onClick = { vm.playClip() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    minHeight = 48.dp,
                ) {
                    Icon(
                        painter = rememberSymbolPainter(if (playing) MiuixIcons.Symbol.Refresh else MiuixIcons.Symbol.Play),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MiuixTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            !vm.countdownStarted -> "播放片段"
                            vm.replays > 0 -> "重听片段（已重听 ${vm.replays} 次 · 每次 -${Scoring.REPLAY_PENALTY} 分）"
                            else -> "重听片段"
                        },
                        style = MiuixTheme.textStyles.button,
                        color = MiuixTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

private fun optionLetter(index: Int): String = listOf("A", "B", "C", "D", "E", "F").getOrElse(index) { "?" }

@Composable
private fun OptionsSection(vm: GameViewModel, question: Question) {
    val revealed = vm.optionsRevealed || question.answered
    val count = question.options.size
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!revealed) {
            for (i in 0 until maxOf(4, count)) {
                key("placeholder-$i") { PlaceholderOptionCard(optionLetter(i)) }
            }
        } else {
            for ((index, title) in question.options.withIndex()) {
                key("option-$index") {
                    OptionCard(index, title, question, onClick = { vm.chooseOption(index) })
                }
            }
        }
    }
}

@Composable
private fun PlaceholderOptionCard(letter: String) {
    Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OptionBadge(letter = letter, active = false)
            Spacer(Modifier.width(12.dp))
            Text(
                text = "？？？？？？",
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun OptionBadge(letter: String, active: Boolean) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter,
            style = MiuixTheme.textStyles.footnote1,
            color = if (active) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun OptionCard(index: Int, title: String, question: Question, onClick: () -> Unit) {
    val answered = question.answered
    val isCorrect = index == question.correctIndex
    val isChosen = index == question.chosenIndex
    val (container, content) = when {
        !answered -> MiuixTheme.colorScheme.surfaceContainer to MiuixTheme.colorScheme.onSurface
        isCorrect -> MiuixTheme.colorScheme.primaryContainer to MiuixTheme.colorScheme.onPrimaryContainer
        isChosen -> MiuixTheme.colorScheme.errorContainer to MiuixTheme.colorScheme.onErrorContainer
        else -> MiuixTheme.colorScheme.surfaceContainer to MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
    val marker = when {
        !answered -> ""
        isCorrect -> "✓"
        isChosen -> "✕"
        else -> ""
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = AppCardPadding,
        colors = CardDefaults.defaultColors(color = container, contentColor = content),
        onClick = if (answered) null else onClick,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OptionBadge(letter = optionLetter(index), active = answered && isCorrect)
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1,
                color = content,
                modifier = Modifier.weight(1f),
            )
            if (marker.isNotEmpty()) {
                Text(
                    text = marker,
                    style = MiuixTheme.textStyles.title4,
                    color = content,
                )
            }
        }
    }
}

@Composable
private fun RevealSection(vm: GameViewModel, question: Question, run: Run, audioState: AudioController.State) {
    val uriHandler = LocalUriHandler.current
    Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
        val headline = when {
            question.timedOut -> "⏰ 时间到"
            question.correct -> "答对了  +${question.scoreDelta} 分"
            else -> "答错了"
        }
        Text(
            text = headline,
            style = MiuixTheme.textStyles.title3,
            color = when {
                question.timedOut -> MiuixTheme.colorScheme.error
                question.correct -> MiuixTheme.colorScheme.primary
                else -> MiuixTheme.colorScheme.error
            },
        )
        if (!question.correct) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "正确答案：${question.song.title}",
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider()
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            RemoteImage(
                url = question.song.coverUrl,
                modifier = Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)),
                contentDescription = null,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = question.song.title,
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 2,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = question.song.artist + if (question.song.album.isNotBlank()) " · ${question.song.album}" else "",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                )
                Text(
                    text = if (question.fullLength) "完整曲高潮片段" else "30 秒试听片段",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
        }
        if (question.song.externalUrl.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    text = "打开原曲页面 ›",
                    onClick = {
                        runCatching { uriHandler.openUri(question.song.externalUrl) }
                    },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "高潮回放 · ${formatMs(audioState.positionMs)} / ${formatMs((question.chorusSeconds * 1000).toLong())}",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(6.dp))
        val chorusProgress = if (vm.playMode == PlayMode.CHORUS) audioState.progress else 0f
        Slider(
            value = chorusProgress,
            onValueChange = { vm.seekChorus(it) },
            modifier = Modifier.fillMaxWidth(),
            valueRange = 0f..1f,
        )
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(text = "-5s", onClick = { vm.nudgeChorus(-5) })
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { vm.toggleChorus() },
                colors = ButtonDefaults.buttonColorsPrimary(),
                minHeight = 44.dp,
            ) {
                Icon(
                    painter = rememberSymbolPainter(
                        if (audioState.phase == AudioController.Phase.PLAYING && vm.playMode == PlayMode.CHORUS) MiuixIcons.Symbol.Pause else MiuixIcons.Symbol.Play,
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MiuixTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (audioState.phase == AudioController.Phase.PLAYING && vm.playMode == PlayMode.CHORUS) "暂停高潮" else "播放高潮",
                    style = MiuixTheme.textStyles.button,
                    color = MiuixTheme.colorScheme.onPrimary,
                )
            }
            Spacer(Modifier.weight(1f))
            TextButton(text = "+5s", onClick = { vm.nudgeChorus(5) })
        }
        if (audioState.phase == AudioController.Phase.PREPARING && vm.playMode == PlayMode.CHORUS) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InfiniteProgressIndicator(modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("正在缓冲高潮片段…", style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
        }
        val error = vm.playbackError
        if (error != null) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "音源不可用：$error",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TextButton(text = "重试", onClick = { vm.retryPlayback() })
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Button(
        onClick = { vm.next() },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColorsPrimary(),
        minHeight = 52.dp,
    ) {
        Text(
            text = if (run.isLast) "查看结算" else "下一题",
            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
            textAlign = TextAlign.Center,
            style = MiuixTheme.textStyles.title4,
            color = MiuixTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun SummaryContent(vm: GameViewModel, run: Run) {
    val scrollState = rememberScrollState()
    val songList = run.questions
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        topBar = {
            SmallTopAppBar(
                title = "本局结算",
                subtitle = "${run.label} · ${run.difficulty.label}",
                navigationIcon = {
                    IconButton(onClick = { vm.quitRun() }) {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Close1),
                            contentDescription = "返回首页",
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
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("本局得分", style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        Text("${run.score}", style = MiuixTheme.textStyles.title1, color = MiuixTheme.colorScheme.primary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("答对 ${run.correct} / ${run.total}", style = MiuixTheme.textStyles.title4, color = MiuixTheme.colorScheme.onSurface)
                        Text(
                            text = "正确率 ${Scoring.accuracy(run.correct, run.total)}%",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { vm.playAgain() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    minHeight = 48.dp,
                ) {
                    Text(
                        text = "再来一局",
                        modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                        textAlign = TextAlign.Center,
                        style = MiuixTheme.textStyles.button,
                        color = MiuixTheme.colorScheme.onPrimary,
                    )
                }
                Spacer(Modifier.height(6.dp))
                TextButton(
                    text = "返回首页",
                    onClick = { vm.quitRun() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(6.dp))
            SmallTitle("本局歌曲")
            Card(insideMargin = AppCardPadding, modifier = Modifier.fillMaxWidth()) {
                for ((index, question) in songList.withIndex()) {
                    key("summary-$index") {
                    if (index > 0) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RemoteImage(
                            url = question.song.coverUrl,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${index + 1}. ${question.song.title}",
                                style = MiuixTheme.textStyles.body1,
                                color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 2,
                            )
                            Text(
                                text = question.song.artist + if (question.song.album.isNotBlank()) " · ${question.song.album}" else "",
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 2,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        val (status, color) = when {
                            question.timedOut -> "超时" to MiuixTheme.colorScheme.error
                            question.correct -> "+${question.scoreDelta}" to MiuixTheme.colorScheme.primary
                            else -> "答错" to MiuixTheme.colorScheme.error
                        }
                        Text(text = status, style = MiuixTheme.textStyles.footnote1, color = color)
                    }
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0) / 1000)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
