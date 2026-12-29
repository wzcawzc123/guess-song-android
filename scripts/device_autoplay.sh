#!/system/bin/sh
# 设备端自动化验证脚本（开发自测用）：在 1440x3216 屏幕上依次播放片段、等待选项亮出、
# 选 A、滚动到底部点「下一题/查看结算」，并校验题号。仅用于本机回归，不是 App 的一部分。
UI=/data/local/tmp/ui.xml
cur() { uiautomator dump "$UI" >/dev/null 2>&1; grep -o '第 [0-9]* / 10 题' "$UI" | head -1; }
tap() { input tap "$1" "$2"; }
for i in 2 3 4 5 6 7 8 9 10; do
  c=$(cur)
  echo "before q$i: [$c]"
  case "$c" in *"第 $i / 10 题"*) ;; *) echo "MISMATCH expect q$i got [$c]"; break;; esac
  tap 720 989
  sleep 24
  tap 720 1507
  sleep 2
  input swipe 720 2600 720 1500 250; sleep 1
  input swipe 720 2600 720 1500 250; sleep 1
  tap 720 2984
  sleep 3
done
echo "after loop: [$(cur)]"
