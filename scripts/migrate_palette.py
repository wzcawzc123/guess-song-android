#!/usr/bin/env python3
"""把旧配色令牌 Stage.* 机械替换为新设计系统 Palette.*。

只做一一映射，不改结构；替换后由编译器和人工 review 兜底。
"""
import pathlib
import re

UI = pathlib.Path("/workspace/guess-song/android/app/src/main/kotlin/com/xune/guesssong/ui")

# 旧令牌 -> 新令牌
MAP = {
    "Stage.Text": "Palette.TextPrimary",
    "Stage.Text2": "Palette.TextSecondary",
    "Stage.Text3": "Palette.TextTertiary",
    "Stage.Gold": "Palette.Mint",
    "Stage.GoldHi": "Palette.MintBright",
    "Stage.GoldInk": "Palette.OnMint",
    "Stage.GoldSoft": "Palette.MintSoft",
    "Stage.GoldLine": "Palette.Mint.copy(alpha = 0.35f)",
    "Stage.Green": "Palette.Success",
    "Stage.GreenSoft": "Palette.SuccessSoft",
    "Stage.Red": "Palette.Danger",
    "Stage.RedSoft": "Palette.DangerSoft",
    "Stage.Orange": "Palette.Warning",
    "Stage.OrangeSoft": "Palette.WarningSoft",
    "Stage.Stroke": "Palette.Stroke",
    "Stage.StrokeHi": "Palette.Stroke",
    "Stage.Surface": "Palette.Surface",
    "Stage.SurfaceHigh": "Palette.SurfaceHigh",
    "Stage.Bg": "Palette.BgBottom",
    "Stage.BgCenter": "Palette.BgTop",
    "Stage.panelBrush": "Palette.surfaceBrush",
}

# 长键优先，避免 Stage.Text 吃掉 Stage.Text2
ORDERED = sorted(MAP.items(), key=lambda kv: -len(kv[0]))


def migrate(path: pathlib.Path) -> bool:
    src = path.read_text(encoding="utf-8")
    out = src
    for old, new in ORDERED:
        # 用词边界防止 Stage.Text 匹配 Stage.Text2（已靠排序处理，这里再保险）
        out = re.sub(re.escape(old) + r"(?![A-Za-z0-9])", new, out)
    if out != src:
        # 补 import
        if "import com.xune.guesssong.ui.design.Palette" not in out:
            if out.startswith("package "):
                idx = out.index("\n") + 1
                out = out[:idx] + "\nimport com.xune.guesssong.ui.design.Palette\n" + out[idx:]
        path.write_text(out, encoding="utf-8")
        return True
    return False


changed = []
for f in sorted(UI.glob("*.kt")):
    if f.name in ("Theme.kt",):
        continue
    if migrate(f):
        changed.append(f.name)

print("已迁移:", changed)
