package com.xune.guesssong.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.R
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@Composable
fun SystemPage(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val shell = LocalShellPadding.current
    val listState = rememberLazyListState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellBottom = shell.calculateBottomPadding()
    val shellStart = shell.calculateStartPadding(androidx.compose.ui.platform.LocalLayoutDirection.current)
    val backdrop = rememberLayerBackdrop()

    Box(Modifier.fillMaxSize()) {
        val form = rememberDeviceForm()
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            SharedStageBackdrop()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = shellStart),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.widthIn(max = form.maxContentWidth).fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    item(key = "__top_inset") { Spacer(Modifier.height(124.dp)) }
                    content()
                    item(key = "__bottom_inset") { Spacer(Modifier.height(navBottom + shellBottom + 24.dp)) }
                }
            }
        }

        FrostedBand(
            backdrop = backdrop,
            isTop = true,
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
        ) {
            Box(Modifier.fillMaxWidth().padding(start = shellStart), contentAlignment = Alignment.Center) {
                Row(
                modifier = Modifier
                    .widthIn(max = form.maxContentWidth)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x14FFFFFF))
                            .stageClickable(scaleTo = 0.92f, onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_left),
                            contentDescription = "返回",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.size(14.dp))
                }
                Text(
                    text = title,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 2.sp,
                    color = Color.White,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                actions()
                }
            }
        }
    }
}

@Composable
fun SubSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = Brand.MintBright.copy(alpha = 0.85f),
        letterSpacing = 1.5.sp,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp),
    )
}

@Composable
fun HairlineRow(
    title: String,
    subtitle: String = "",
    modifier: Modifier = Modifier,
    value: String? = null,
    valueColor: Color = Color.White,
    onClick: (() -> Unit)? = null,
    rightContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val base = modifier.fillMaxWidth()
    val rowMod = if (onClick != null) base.stageClickableWrap(onClick) else base
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(
            modifier = rowModifierWrap(rowMod),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Normal, color = Color.White, maxLines = 1)
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, fontSize = 11.sp, color = Color(0x80FFFFFF), modifier = Modifier.padding(top = 3.dp), maxLines = 1)
                }
            }
            if (value != null) {
                Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.Light, color = valueColor)
            }
            if (rightContent != null) rightContent()
        }
        Box(Modifier.fillMaxWidth().height(0.8.dp).background(Color(0x1AFFFFFF)))
    }
}

private fun Modifier.rowInner() = this
private fun rowModifierWrap(m: Modifier) = m.fillMaxWidth().padding(vertical = 14.dp)
private fun Modifier.stageClickableWrap(onClick: () -> Unit): Modifier = this.stageClickable(onClick = onClick)
