package com.xune.guesssong.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import com.xune.guesssong.ui.design.SoftSeekBar
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.xune.guesssong.ui.design.Brand
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
    extraLabel: String? = null,
    onExtra: (() -> Unit)? = null,
) {
    val haptics = rememberStageHaptics()
    val ready = vm.playMode == PlayMode.CHORUS
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth().height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.width(82.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0x1A2AC6AB))
                    .stageClickable(scaleTo = 0.9f, haptic = false) { haptics.select(); vm.toggleChorus() },
                contentAlignment = Alignment.Center,
            ) {
                PlayPauseGlyph(
                    playing = playing,
                    color = com.xune.guesssong.ui.design.Brand.MintBright,
                    modifier = Modifier.size(15.dp),
                )
            }
            }
            LightSeekBar(
                progress = progress, onSeek = { vm.seekChorus(it) }, enabled = ready,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = fmtClock(pos) + " / " + fmtClock(range),
                color = Color(0x99FFFFFF),
                fontSize = 11.sp,
                maxLines = 1,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.width(82.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(36.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "快退 5s",
                    fontSize = 12.sp,
                    color = Color(0x99FFFFFF),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .stageClickable(scaleTo = 0.95f) { haptics.select(); vm.nudgeChorus(-5000L) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                if (extraLabel != null && onExtra != null) {
                    Text(
                        text = extraLabel,
                        fontSize = 12.sp,
                        color = Brand.MintBright,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .stageClickable(scaleTo = 0.95f) { haptics.select(); onExtra() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "快进 5s",
                    fontSize = 12.sp,
                    color = Color(0x99FFFFFF),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .stageClickable(scaleTo = 0.95f) { haptics.select(); vm.nudgeChorus(5000L) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        if (audioState.phase == AudioController.Phase.PREPARING && ready) {
            Text("正在缓冲…", color = Color(0x80FFFFFF), fontSize = 10.sp)
        }
    }
}

private fun fmtClock(ms: Long): String {
    val t = ms.coerceAtLeast(0) / 1000
    return "%02d:%02d".format(t / 60, t % 60)
}


/**
 * 深色极简试听进度条（错题本/收藏行内展开）：无白底外框，薄荷细进度线 + 拖动圆点 + 时间。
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
    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val shown = progress

    Row(
        modifier = modifier.fillMaxWidth().height(28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = fmtClock((shown * durationMs).toLong()),
            color = Color(0x8CFFFFFF),
            fontSize = 10.sp,
            modifier = Modifier.width(34.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .pointerInputUnitHelper({ f -> onSeek(f) }),
            contentAlignment = Alignment.CenterStart,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cy = size.height / 2f
                val sw = 2.dp.toPx()
                drawLine(Color(0x26FFFFFF), Offset(0f, cy), Offset(size.width, cy), strokeWidth = sw)
                val px = (size.width * shown).coerceIn(0f, size.width)
                drawLine(Brand.MintBright, Offset(0f, cy), Offset(px, cy), strokeWidth = sw + 0.6.dp.toPx())
                drawCircle(Brand.MintBright, radius = 4.dp.toPx(), center = Offset(px, cy))
            }
        }
        Text(
            text = fmtClock(durationMs),
            color = Color(0x66FFFFFF),
            fontSize = 10.sp,
            modifier = Modifier.width(34.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
    }
}

private fun Modifier.pointerInputUnitHelper(onSeek: (Float) -> Unit): Modifier = this
    .pointerInput(Unit) {
        detectHorizontalDragGestures(
            onDragStart = { offset ->
                val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                onSeek(f)
            },
        ) { change, _ ->
            val f = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
            onSeek(f)
        }
    }
    .pointerInput(Unit) {
        detectTapGestures { offset ->
            val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
            onSeek(f)
        }
    }

/** 加粗 45° 外链箭头（圆头粗线，比细字符 ↗ 更醒目）。 */
@Composable
fun OpenExternalGlyph(color: Color, heightDp: Float = 14f, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.17f
        drawLine(
            color = color,
            start = Offset(w * 0.24f, h * 0.76f),
            end = Offset(w * 0.76f, h * 0.24f),
            strokeWidth = sw,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.36f, h * 0.24f),
            end = Offset(w * 0.76f, h * 0.24f),
            strokeWidth = sw,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.76f, h * 0.24f),
            end = Offset(w * 0.76f, h * 0.64f),
            strokeWidth = sw,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}
