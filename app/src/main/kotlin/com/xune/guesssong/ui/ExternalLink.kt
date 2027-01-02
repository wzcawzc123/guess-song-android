package com.xune.guesssong.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * 打开歌曲完整版：优先直达音乐 App，避免跳浏览器网页。
 * - 网易云：orpheus://song/{id}（直达歌曲播放页）→ 失败则用 setPackage 指定网易云打开 https 链接（走 App 内 DeepLink，不经浏览器）→ 最后兜底浏览器。
 * - QQ 音乐外链同理（setPackage 指定 QQ 音乐）。
 */
fun openFullVersion(context: Context, url: String) {
    if (url.isBlank()) return

    // 1) 网易云链接（形如 https://music.163.com/#/song?id=1388999487 或 /song/123）
    val neteaseId = Regex("""[?&]id=(\d+)""").find(url)?.groupValues?.getOrNull(1)
        ?: Regex("""/song/(\d+)""").find(url)?.groupValues?.getOrNull(1)
    if (neteaseId != null) {
        val orpheus = Intent(Intent.ACTION_VIEW, Uri.parse("orpheus://song/$neteaseId"))
        try {
            context.startActivity(orpheus)
            return
        } catch (_: Exception) {
        }
        val httpsApp = Intent(Intent.ACTION_VIEW, Uri.parse("https://music.163.com/song?id=$neteaseId"))
            .setPackage("com.netease.cloudmusic")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(httpsApp)
            return
        } catch (_: Exception) {
        }
    }

    // 2) QQ 音乐链接：指定 QQ 音乐 App 处理
    if (url.contains("qq.com")) {
        val qqApp = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .setPackage("com.tencent.qqmusic")
        try {
            context.startActivity(qqApp)
            return
        } catch (_: ActivityNotFoundException) {
        } catch (_: Exception) {
        }
    }

    // 3) 兜底系统浏览器/网页
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

/** 分享一段文字（分享歌单里的单曲、战绩都用这一处，避免每页各写一遍 Intent） */
fun shareText(context: Context, text: String) {
    runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(
            Intent.createChooser(send, "分享").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** 结算页「听完整版」的跳转地址：QQ 音乐页 > 网易云网页 > 其它外链 */
fun fullVersionUrlOf(id: String, qqMusicUrl: String, externalUrl: String): String {
    if (qqMusicUrl.isNotBlank()) return qqMusicUrl
    if (id.startsWith("ne_")) return "https://music.163.com/song?id=" + id.removePrefix("ne_")
    return externalUrl
}
