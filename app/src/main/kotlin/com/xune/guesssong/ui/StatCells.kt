package com.xune.guesssong.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.ui.design.Brand
import top.yukonga.miuix.kmp.basic.Text

/**
 * 统计小格：数值 + 标签，竖向居中。
 *
 * 全 App 的「数字 + 说明」都用这一个，保证字阶与颜色一致：
 * 数值金色（成就色）、标签半透明白。
 */
@Composable
fun LevelStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            color = Brand.Gold,
            maxLines = 1,
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = BrandWhiteDim,
            maxLines = 1,
        )
    }
}

/** 次要文字：半透明白，用于标签与说明。 */
internal val BrandWhiteDim = androidx.compose.ui.graphics.Color(0x99FFFFFF)
