package com.xune.guesssong.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import com.xune.guesssong.ui.design.SoftSeekBar
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.PlayMode
import com.xune.guesssong.audio.AudioController
import com.xune.guesssong.ui.design.ChevronGlyph
import com.xune.guesssong.ui.design.Gloss
import com.xune.guesssong.ui.design.LightSeekBar
import com.xune.guesssong.ui.design.rememberStageHaptics
import com.xune.guesssong.ui.stageClickable

/** 播放/暂停小图标（自绘，任何尺寸都清晰） */
@Composable
fun PlayPauseGlyph(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (playing) {
            val bw = size.width * 0.22f
            val gap = size.width * 0.16f
            val h = size.height * 0.66f
            val y0 = (size.height - h) / 2f
            drawRoundRect(color, Offset(size.width / 2f - gap / 2f - bw, y0), Size(bw, h), CornerRadius(bw / 2f))
            drawRoundRect(color, Offset(size.width / 2f + gap / 2f, y0), Size(bw, h), CornerRadius(bw / 2f))
        } else {
            val path = Path().apply {
                moveTo(size.width * 0.32f, size.height * 0.2f)
                lineTo(size.width * 0.82f, size.height * 0.5f)
                lineTo(size.width * 0.32f, size.height * 0.8f)
                close()
            }
            drawPath(path, color)
        }
    }
}

@Composable
fun GlassPillControl(
    text: String,
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(Color(0x2EFFFFFF))
            .border(1.dp, Color(0x59FFFFFF), shape)
            .stageClickable(scaleTo = 0.94f) { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(4.dp)) }
        Text(text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (trailing != null) { Spacer(Modifier.width(4.dp)); trailing() }
    }
}

@Composable
fun ChorusPlayerBar(
    vm: GameViewModel,
    audioState: AudioController.State,
    pos: Long,
    range: Long,
    progress: Float,
    playing: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberStageHaptics()
    val shape = RoundedCornerShape(50)
    val ready = vm.playMode == PlayMode.CHORUS
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth().height(54.dp).clip(shape)
                .background(Color(0x2EFFFFFF)).border(1.dp, Color(0x59FFFFFF), shape)
                .padding(start = 5.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape)
                    .background(Gloss.mintButtonBrush)
                    .stageClickable(scaleTo = 0.9f) { haptics.select(); vm.toggleChorus() },
                contentAlignment = Alignment.Center,
            ) {
                PlayPauseGlyph(playing = playing, color = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            LightSeekBar(
                progress = progress, onSeek = { vm.seekChorus(it) }, enabled = ready,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            Text(fmtClock(pos) + " / " + fmtClock(range), color = Color.White.copy(alpha = 0.92f),
                fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassPillControl(
                text = "后退 5 秒",
                leading = { ChevronGlyph(color = Color.White, modifier = Modifier.size(14.dp), pointLeft = true) },
                onClick = { haptics.select(); vm.nudgeChorus(-5000L) },
            )
            Spacer(Modifier.width(10.dp))
            GlassPillControl(
                text = "前进 5 秒",
                trailing = { ChevronGlyph(color = Color.White, modifier = Modifier.size(14.dp), pointLeft = false) },
                onClick = { haptics.select(); vm.nudgeChorus(5000L) },
            )
        }
        if (audioState.phase == AudioController.Phase.PREPARING && ready) {
            Spacer(Modifier.height(6.dp))
            Text("正在缓冲高潮片段…", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
        }
    }
}

private fun fmtClock(ms: Long): String {
    val t = ms.coerceAtLeast(0) / 1000
    return "%02d:%02d".format(t / 60, t % 60)
}


/**
 * 浅色播放器条（错题本/收藏页试听用）。
 * 与 [ChorusPlayerBar] 共用同一套零件：PlayPauseGlyph 播放键、SoftSeekBar 进度、ChevronGlyph 快进快退，
 * 只是配色反相（浅底深字），避免两处各画各的。
 */
@Composable
fun SoftPlayerBar(
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePause: () -> Unit,
    onSeek: (Float) -> Unit,
    onNudge: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFF1FAF7))
            .border(1.dp, Color(0xFFD8EFE8), RoundedCornerShape(50))
            .padding(start = 5.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF6FE0CB), Color(0xFF1FBBA2))))
                .stageClickable(scaleTo = 0.95f) { onTogglePause() },
            contentAlignment = Alignment.Center,
        ) {
            PlayPauseGlyph(playing = playing, color = Color.White, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(8.dp))
        SoftSeekBar(
            progress = if (durationMs > 0) positionMs.toFloat() / durationMs else 0f,
            onSeek = onSeek,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        ChevronGlyph(color = Color(0xFF5D8983), modifier = Modifier.size(15.dp), pointLeft = true, strokeWidth = 2.4.dp)
        Spacer(Modifier.width(2.dp))
        ChevronGlyph(color = Color(0xFF5D8983), modifier = Modifier.size(15.dp), pointLeft = false, strokeWidth = 2.4.dp)
    }
}
