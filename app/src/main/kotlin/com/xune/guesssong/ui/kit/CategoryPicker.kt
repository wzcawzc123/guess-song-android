package com.xune.guesssong.ui.kit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.game.Categories
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Text

data class CategoryOption(
    val key: String,
    val label: String,
    val desc: String = "",
)

/**
 * 折叠曲库选择器（单机选玩法与双机对战共用）：
 * 「字与线」轻量折叠条：左侧薄荷细点 + 当前曲库名（副标题），右侧细线 chevron，底部一条细线。
 */
@Composable
fun CollapsibleCategoryPicker(
    options: List<CategoryOption>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    initiallyExpanded: Boolean = false,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val current = options.firstOrNull { it.key == selectedKey } ?: options.firstOrNull()

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .stageClickable(scaleTo = 0.99f) { expanded = !expanded }
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(Brand.Mint))
            Spacer(Modifier.width(10.dp))
            Text(
                current?.label ?: "选择曲库",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                current?.desc.orEmpty(),
                fontSize = 11.sp,
                color = Color(0x73FFFFFF),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (expanded) "收起" else "展开",
                fontSize = 11.sp,
                color = Brand.MintBright.copy(alpha = 0.85f),
            )
            Spacer(Modifier.width(8.dp))
            ChevronGlyph(up = expanded)
        }
        Box(Modifier.fillMaxWidth().height(0.8.dp).background(Color(0x1AFFFFFF)))

        AnimatedVisibility(visible = expanded) {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                options.forEach { opt ->
                    TextChoiceRow(
                        label = opt.label,
                        desc = opt.desc,
                        selected = opt.key == selectedKey,
                        onClick = {
                            onSelect(opt.key)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChevronGlyph(up: Boolean) {
    Canvas(Modifier.size(14.dp).rotate(if (up) 180f else 0f)) {
        val w = size.width
        val h = size.height
        drawLine(
            color = Brand.MintBright,
            start = Offset(w * 0.18f, h * 0.34f),
            end = Offset(w * 0.5f, h * 0.68f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Brand.MintBright,
            start = Offset(w * 0.82f, h * 0.34f),
            end = Offset(w * 0.5f, h * 0.68f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

fun defaultCategoryOptions(): List<CategoryOption> =
    listOf(CategoryOption(Categories.MIX, "全曲库混搭", "12 分类")) +
        Categories.FALLBACK.map { CategoryOption(it.key, it.label, Categories.descOf(it.key).take(5)) } +
        CategoryOption(Categories.CUSTOM, "自定义歌手", "指定歌手")
