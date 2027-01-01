package com.xune.guesssong.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.design.rememberBreath
import com.xune.guesssong.ui.kit.CountdownOverlay
import com.xune.guesssong.ui.kit.PauseOverlay
import com.xune.guesssong.ui.kit.QuizStage
import com.xune.guesssong.ui.kit.RevealStage
import com.xune.guesssong.ui.kit.ScoreFloat
import com.xune.guesssong.ui.kit.SummaryStage
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

/**
 * 游戏入口：答题舞台 / 揭晓 / 结算 三个场景。
 *
 * 只负责「什么时候显示哪个场景」和场景间转场；
 * 每个场景的具体视觉在 ui/kit 里（QuizStage / RevealStage / SummaryStage）。
 */

private enum class StageScene { QUIZ, REVEAL, SUMMARY }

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
        vm.answered && outcome != null -> StageScene.REVEAL
        else -> StageScene.QUIZ
    }
    val reduce = vm.reduceMotion || LocalReduceMotion.current

    AnimatedContent(
        targetState = scene,
        transitionSpec = {
            if (reduce) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                val sp: SpringSpec<Float> = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                val enter = when (targetState) {
                    StageScene.REVEAL -> fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = sp)
                    StageScene.SUMMARY -> fadeIn(tween(260)) + scaleIn(initialScale = 0.93f, animationSpec = sp)
                    StageScene.QUIZ -> fadeIn(tween(220)) + scaleIn(initialScale = 1.02f, animationSpec = sp)
                }
                enter togetherWith fadeOut(tween(150))
            }
        },
        label = "stageScene",
    ) { target ->
        when (target) {
            StageScene.QUIZ -> QuizStage(vm, run, question, audioState)
            StageScene.REVEAL -> outcome?.let { RevealStage(vm, run, it.question, it, audioState) }
            StageScene.SUMMARY -> SummaryStage(vm, run)
        }
    }

    if (vm.isPaused) PauseOverlay(onResume = { vm.resumeGame() }, onQuit = { vm.askQuit() })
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
}

/** 答对加分飘字：从画面中部往上飘并淡出。 */
@Composable
private fun ScoreFloatOverlay(vm: GameViewModel) {
    val outcome = vm.outcome ?: return
    if (vm.reduceMotion || !outcome.correct || outcome.review || outcome.scoreDelta <= 0) return
    key(outcome) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.42f),
            contentAlignment = Alignment.Center,
        ) {
            ScoreFloat(points = outcome.scoreDelta)
        }
    }
}
