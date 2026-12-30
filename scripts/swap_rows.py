#!/usr/bin/env python3
"""把玩法/难度两行的旧卡片实现换成统一的分段控件（SegmentCell）。"""
import re
import pathlib

p = pathlib.Path("/workspace/guess-song/android/app/src/main/kotlin/com/xune/guesssong/ui/HomeScreen.kt")
s = p.read_text(encoding="utf-8")

# 找到 GameModeRow 与 DifficultyRow 的完整定义（从 @Composable 开始到下一个 @Composable 之前）
start = s.index("@Composable\nprivate fun GameModeRow(vm: GameViewModel) {")
end = s.index("@OptIn(ExperimentalLayoutApi::class)\n@Composable\nprivate fun CustomSection")

new_block = '''@Composable
private fun GameModeRow(vm: GameViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm), modifier = Modifier.fillMaxWidth()) {
        GameMode.entries.forEach { m ->
            SegmentCell(
                text = m.label,
                subtitle = when (m) {
                    GameMode.TITLE -> "四个歌名"
                    GameMode.ARTIST -> "四位歌手"
                    GameMode.ERA -> "四个年代"
                },
                selected = vm.gameMode == m,
                onClick = { vm.selectGameMode(m) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DifficultyRow(vm: GameViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm), modifier = Modifier.fillMaxWidth()) {
        Difficulty.entries.forEach { d ->
            SegmentCell(
                text = d.label,
                subtitle = "听${d.clipSeconds}秒 · ${d.baseScore}分",
                selected = vm.difficulty == d,
                onClick = { vm.selectDifficulty(d) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

'''
s = s[:start] + new_block + s[end:]

# 补 import
if "import com.xune.guesssong.ui.design.SegmentCell" not in s:
    s = s.replace(
        "import com.xune.guesssong.ui.design.Palette",
        "import com.xune.guesssong.ui.design.Palette\nimport com.xune.guesssong.ui.design.SegmentCell",
    )

p.write_text(s, encoding="utf-8")
print("replaced")
