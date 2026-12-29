package com.xune.guesssong.core

import kotlin.math.abs

/**
 * 歌名/歌手名的归一化与相似度判断，规则与 Web 版 server.js 保持一致：
 * 归一化去除空白、常见标点与分隔符；相似度用字符集合交集比。
 */
object SongText {
    private val STRIP = Regex("[\\s\\-_·・,，.。!！?？:：;；'’\"“”()（）\\[\\]]")

    fun normalize(value: String?): String = (value ?: "").lowercase().replace(STRIP, "")

    fun songKey(title: String?, artist: String?): String = normalize(title) + "|" + normalize(artist)

    fun simScore(a: String?, b: String?): Double {
        val left = normalize(a).toSet()
        val right = normalize(b).toSet()
        if (left.isEmpty() || right.isEmpty()) return 0.0
        val inter = left.count { it in right }
        return inter.toDouble() / maxOf(left.size, right.size)
    }

    /** 判定两个歌名是否「其实是同一首」：简繁差异、Live/伴奏等后缀差异 */
    fun sameSongTitle(a: String?, b: String?): Boolean {
        val x = normalize(a)
        val y = normalize(b)
        if (x.isEmpty() || y.isEmpty()) return false
        if (x == y) return true
        val lo = if (x.length <= y.length) x else y
        val hi = if (x.length <= y.length) y else x
        if (lo.length >= 3 && hi.contains(lo)) return true
        return simScore(a, b) >= 0.75 && abs(x.length - y.length) <= 2
    }

    fun hasCJK(value: String?): Boolean = (value ?: "").any { it.code in 0x3400..0x9FFF }

    private val ARTIST_SPLIT = Regex("[/&、,，]")

    /** 歌手名校验：网关对非内置歌手走关键词搜索，可能串到无关歌手，必须过滤 */
    fun artistMatches(actual: String?, wanted: String?): Boolean {
        val w = normalize(wanted)
        if (w.isEmpty()) return false
        val parts = (actual ?: "").split(ARTIST_SPLIT).map { it.trim() }.filter { it.isNotEmpty() }
        for (part in parts) {
            val a = normalize(part)
            if (a.isEmpty()) continue
            if (a == w || a.contains(w) || w.contains(a)) return true
            if (simScore(part, wanted) >= 0.6) return true
        }
        return false
    }
}
