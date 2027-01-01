package com.xune.guesssong.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.data.LyricLine
import com.xune.guesssong.ui.design.Brand
import top.yukonga.miuix.kmp.basic.Text

/** 「看词猜歌」题干舞台：两侧细线 + 两行歌词，不提前亮旋律与歌手 */
@Composable
fun LyricQuizStage(lines: List<LyricLine>, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(size.coerceIn(150.dp, 280.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Box(
                Modifier.width(40.dp).height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Brand.Mint.copy(alpha = 0.7f)))),
            )
            val shown = lines.take(2)
            if (shown.isEmpty()) {
                Text("聆听歌词，选出歌名", color = Color.White, fontSize = 18.sp)
            } else {
                shown.forEach { line ->
                    Text(
                        text = "「 ${line.text.trim()} 」",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 2.sp,
                        lineHeight = 28.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                Modifier.width(40.dp).height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Brand.Mint.copy(alpha = 0.7f), Color.Transparent))),
            )
            Spacer(Modifier.height(2.dp))
            Text("歌词猜歌 · 不含歌名", color = Brand.MintBright.copy(alpha = 0.65f), fontSize = 11.sp, letterSpacing = 2.sp)
        }
    }
}
