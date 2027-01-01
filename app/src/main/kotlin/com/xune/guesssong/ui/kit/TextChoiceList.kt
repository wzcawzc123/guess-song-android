package com.xune.guesssong.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.design.rememberStageHaptics
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Text

/** 与单机选玩法页 SectionLabel 完全一致的段落小标题。 */
@Composable
fun ChoiceSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = Brand.MintBright.copy(alpha = 0.85f),
        letterSpacing = 1.5.sp,
        modifier = Modifier.padding(start = 0.dp, top = 4.dp, bottom = 2.dp),
    )
}

/**
 * 单机与对战共用的「玩法」文字列表：
 * 7dp 细圆点 + 标题 + hint 副标题 + 底部极细横线（直接搬自单机选玩法页原样式，两边唯一来源）。
 */
@Composable
fun GameModeChoiceList(
    selectedMode: GameMode,
    onSelect: (GameMode) -> Unit,
) {
    val haptics = rememberStageHaptics()
    Column(Modifier.fillMaxWidth()) {
        GameMode.entries.forEachIndexed { idx, mode ->
            val sel = selectedMode == mode
            TextChoiceRow(
                label = mode.label,
                desc = mode.hint,
                selected = sel,
                onClick = {
                    haptics.select()
                    onSelect(mode)
                },
            )
        }
    }
}

/**
 * 与单机选玩法页「难度」完全一致的下划线横排选择：
 * 居中大号字 + 选中时 34dp 薄荷短横线 + 底部整行细线。
 */
@Composable
fun UnderlineChoiceRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val haptics = rememberStageHaptics()
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { idx, label ->
                val sel = idx == selectedIndex
                Column(
                    modifier = Modifier.weight(1f)
                        .stageClickable(scaleTo = 0.96f) {
                            haptics.select()
                            onSelect(idx)
                        }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = label,
                        fontSize = 18.sp,
                        fontWeight = if (sel) FontWeight.Black else FontWeight.Normal,
                        color = if (sel) Color.White else Color(0x80FFFFFF),
                    )
                    Box(
                        Modifier.width(34.dp).height(2.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) Brand.Mint else Color.Transparent),
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x14FFFFFF)))
    }
}

/** 全站统一的「文字 + 细点 + 细线」单行（与 GameModeChoiceList 像素级一致）。 */
@Composable
fun TextChoiceRow(
    label: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .stageClickable(scaleTo = 0.985f, onClick = onClick)
                .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .align(Alignment.Top)
                    .padding(top = 9.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (selected) Brand.Mint else Color(0x22FFFFFF)),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = if (selected) 20.sp else 18.sp,
                    fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                    color = if (selected) Color.White else Color(0x99FFFFFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (desc.isNotEmpty()) {
                    Text(
                        text = desc,
                        fontSize = 11.sp,
                        color = Color(0x80FFFFFF),
                        modifier = Modifier.padding(top = 2.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x14FFFFFF)))
    }
}
