#!/usr/bin/env python3
"""把 Common.kt 里旧的 StageHaptics 换成指向设计系统的别名。"""
import pathlib

p = pathlib.Path("/workspace/guess-song/android/app/src/main/kotlin/com/xune/guesssong/ui/Common.kt")
s = p.read_text(encoding="utf-8")

start = s.index("/** miuix / 系统触感反馈的口径封装：同一种交互在全 App 里保持同一种震感 */")
end = s.index("/** 按下轻微回弹 + miuix 水波纹的点击修饰符（替代裸 clickable） */")

replacement = '''/**
 * 触感反馈：统一指向设计系统里的实现（ui/design/StageHaptics.kt）。
 *
 * 之所以在这里留一个别名：UI 层分散着 10 多处 rememberStageHaptics() 调用，
 * 逐个改 import 没意义；让它们继续解析到同一个类型，同时获得新的语义化震动
 * （correct / wrong / timeout / combo —— 用波形而不是系统抽象类型，
 * 保证「答对」和「答错」在任何 ROM 上都能摸出区别）。
 */
typealias StageHaptics = com.xune.guesssong.ui.design.StageHaptics

@Composable
fun rememberStageHaptics(): StageHaptics = com.xune.guesssong.ui.design.rememberStageHaptics()

'''

s = s[:start] + replacement + s[end:]
p.write_text(s, encoding="utf-8")
print("ok")
