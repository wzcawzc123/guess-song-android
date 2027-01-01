package com.xune.guesssong.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.R
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

private val MistBg = Color(0x0FFFFFFF)
private val MistLine = Color(0x0DFFFFFF)

/**
 * 薄雾分组块：极浅的无框圆角容器，用柔和底色聚合同类信息（学成就页的成组感），
 * 组与组之间靠留白分隔，不再满屏横贯分割线。
 */
@Composable
fun MistGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 7.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MistBg),
        content = content,
    )
}

/**
 * 分组行：左侧小图标（可选）+ 标题/副标题 + 右侧内容。
 * 分隔线只对齐文字左缘（缩进短线），最后一行不画线。
 */
@Composable
fun MistRow(
    title: String,
    subtitle: String = "",
    iconRes: Int? = null,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val rowModifier = if (onClick != null) Modifier.stageClickable(onClick = onClick) else Modifier
    Column(modifier = Modifier.fillMaxWidth().then(rowModifier).padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(12.dp))
            } else if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = Brand.MintBright.copy(alpha = 0.78f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = Color(0x80FFFFFF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            trailing()
        }
        if (showDivider) {
            val extraStart = if (iconRes != null || leading != null) 32.dp else 0.dp
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = extraStart)
                    .height(0.5.dp)
                    .background(MistLine),
            )
        }
    }
}

/** 紧凑统计：数字 + 细线 + 标签（比 StatLine 略收敛，适合放在分组块内）。 */
@Composable
fun MistStat(
    label: String,
    value: String,
    valueColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp),
    ) {
        Text(value, color = valueColor, fontSize = 22.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.width(22.dp).height(1.dp).background(Color(0x26FFFFFF)))
        Text(label, color = Color(0x80FFFFFF), fontSize = 10.sp, maxLines = 1)
    }
}

/** 与底部导航栏同源的薄底分段胶囊切换器。 */
@Composable
fun MistSegmented(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0x0AFFFFFF))
            .padding(4.dp),
    ) {
        items.forEachIndexed { idx, label ->
            val sel = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (sel) Brand.Mint.copy(alpha = 0.28f) else Color.Transparent)
                    .stageClickable(scaleTo = 0.97f) { onSelect(idx) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (sel) FontWeight.Medium else FontWeight.Normal,
                    color = if (sel) Color.White else Color(0x99FFFFFF),
                    maxLines = 1,
                )
            }
        }
    }
}

/** 薄荷小圆图标按钮（用于行内主操作，如试听播放）。 */
@Composable
fun MintCircleButton(
    iconRes: Int,
    desc: String,
    onClick: () -> Unit,
    active: Boolean = true,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (active) Brand.Mint.copy(alpha = 0.18f) else Color(0x0DFFFFFF))
            .stageClickable(scaleTo = 0.9f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = desc,
            tint = if (active) Brand.MintBright else Color(0x80FFFFFF),
            modifier = Modifier.size(16.dp),
        )
    }
}

/** 页面底部居中的版本/说明小灰字，不占用独立分组块。 */
@Composable
fun FooterNote(text: String) {
    Box(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 11.sp, color = Color(0x59FFFFFF))
    }
}
