package com.xune.guesssong.ui.themekit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.ui.kit.GroupCard
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 外观设置面板 · 对齐 Eta 的 AppearanceSettingsScreen 结构：
 * 主题体系 → 深浅 / 莫奈 / 调色板 / 强调色 / 纯黑 → 界面(模糊)。
 */
@Composable
fun ThemeAppearancePanel(
    state: AppThemeState,
    onStyle: (ThemeStyle) -> Unit,
    onThemeMode: (AppearanceThemeMode) -> Unit,
    onMonet: (Boolean) -> Unit,
    onPalette: (AppearancePaletteStyle) -> Unit,
    onAccent: (AppearanceAccentColor) -> Unit,
    onPureBlack: (Boolean) -> Unit,
    onBlur: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val a = state.appearance
    Column(modifier.fillMaxWidth()) {
        SmallTitle("外观")

        GroupCard {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                SectionLabel("主题体系")
                FlexibleSegmented(
                    options = ThemeStyle.entries.map { it.shortLabel },
                    selectedIndex = ThemeStyle.entries.indexOf(state.style).coerceAtLeast(0),
                    onSelect = { onStyle(ThemeStyle.entries[it]) },
                )
                Spacer(Modifier.height(14.dp))
                SectionLabel("深浅模式")
                FlexibleSegmented(
                    options = listOf("跟随系统", "浅色", "深色"),
                    selectedIndex = AppearanceThemeMode.entries.indexOf(a.themeMode).coerceAtLeast(0),
                    onSelect = { onThemeMode(AppearanceThemeMode.entries[it]) },
                )
            }
        }

        GroupCard(modifier = Modifier.padding(top = 12.dp)) {
            Column {
                LiquidSwitchRow(
                    title = "莫奈取色",
                    summary = "从壁纸解析 Material You 配色",
                    checked = a.monetEnabled,
                    onCheckedChange = onMonet,
                )
                AnimatedVisibility(
                    visible = a.monetEnabled,
                    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
                ) {
                    Column {
                        PickerRow(
                            title = "调色板风格",
                            value = a.paletteStyle.label,
                            options = AppearancePaletteStyle.entries.map { it.label },
                            selectedIndex = a.paletteStyle.ordinal,
                            onSelect = { onPalette(AppearancePaletteStyle.entries[it]) },
                        )
                        PickerRow(
                            title = "强调色",
                            value = a.accentColor.label,
                            options = AppearanceAccentColor.entries.map { it.label },
                            selectedIndex = a.accentColor.ordinal,
                            onSelect = { onAccent(AppearanceAccentColor.entries[it]) },
                        )
                        LiquidSwitchRow(
                            title = "纯黑模式",
                            summary = "深色 + 莫奈时把背景压成纯黑",
                            checked = a.pureBlackEnabled,
                            onCheckedChange = onPureBlack,
                        )
                    }
                }
            }
        }

        GroupCard(modifier = Modifier.padding(top = 12.dp)) {
            LiquidSwitchRow(
                title = "顶栏渐进模糊",
                summary = "滚动时内容从顶栏下透出磨砂质感",
                checked = a.progressiveBlurEnabled,
                onCheckedChange = onBlur,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 16.sp,
        color = MiuixTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** 下拉式单选：点击展开选项行，再点收起。 */
@Composable
private fun PickerRow(
    title: String,
    value: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        ArrowPreference(
            title = title,
            endActions = {
                Text(
                    text = value,
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                )
            },
            onClick = { expanded = !expanded },
            holdDownState = expanded,
        )
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEachIndexed { index, label ->
                    ChoiceChip(
                        label = label,
                        selected = index == selectedIndex,
                        onClick = {
                            onSelect(index)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.CircleShape,
        color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.secondaryContainer,
        contentColor = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}
