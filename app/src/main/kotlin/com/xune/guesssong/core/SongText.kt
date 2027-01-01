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

    /** 版本修饰词：结尾括号组或末尾词里出现这些，视为同一首歌的变体（Live/伴奏/Remix/Demo/翻唱…） */
    private val VARIANT_WORD = Regex(
        "live|现场|演唱会|concert|伴奏|纯音乐|instrumental|remix|混音|demo|样板|翻唱|cover|钢琴|吉他|弦乐|acoustic|不插电|unplugged|karaoke|卡拉ok|铃声|片段|remaster|重制|修复|feat|tv版|ver\\.?|version|版",
        RegexOption.IGNORE_CASE,
    )

    /** 结尾的括号/方括号组，如「(Live)」「（现场版）」「[Remix]」 */
    private val PAREN_GROUP = Regex("""[（(\[【]([^()（）\[\]【】]*)[)）\]】]\s*$""")

    /** 结尾的 feat/ft 修饰：「feat. XXX」「ft.XXX」 */
    private val FEAT_TAIL = Regex("""[(（]?\s*(?:feat\s|ft\.)[^)）]*[)）]?\s*$""", RegexOption.IGNORE_CASE)

    /** 结尾「分隔符+一个词」，用于判断末尾词是否含版本修饰 */
    private val SEP_TAIL = Regex("""[\s\-–—·.．_]+([^\s\-–—·.．_]+)\s*$""")

    /** CJK 歌名后直接粘英文版本词（无分隔符），如「平凡之路live」；要求前一字符是 CJK，避免误伤 Alive/Left 等 */
    private val CJK_TAIL = Regex("""(?<=[\u3400-\u9FFF])(?:live|现场版|伴奏版|remix|remaster)$""", RegexOption.IGNORE_CASE)

    /**
     * 剥掉版本修饰得到「母歌名」：「后来 (Live)」「海阔天空-现场版」「平凡之路live」→ 原歌名；
     * 剥完为空则回退原名（防止「Alive」「Demon」这类恰好含关键词的歌名被剥空）。
     */
    fun canonicalTitle(value: String?): String {
        var t = (value ?: "").trim()
        if (t.isEmpty()) return ""
        val original = t
        while (true) {
            val m = FEAT_TAIL.find(t) ?: break
            val cut = t.substring(0, m.range.first).trim()
            if (cut.isEmpty()) break
            t = cut
        }
        while (true) {
            val m = PAREN_GROUP.find(t) ?: break
            if (!VARIANT_WORD.containsMatchIn(m.groupValues[1])) break
            val cut = t.substring(0, m.range.first).trim()
            if (cut.isEmpty()) break
            t = cut
        }
        while (true) {
            val m = SEP_TAIL.find(t) ?: break
            if (!VARIANT_WORD.containsMatchIn(m.groupValues[1])) break
            val cut = t.substring(0, m.range.first).trim()
            if (cut.isEmpty()) break
            t = cut
        }
        CJK_TAIL.find(t)?.let { m ->
            val cut = t.substring(0, m.range.first).trim()
            if (cut.isNotEmpty()) t = cut
        }
        return t.ifBlank { original }
    }

    /** 同曲键：母歌名+歌手（剥掉全部括号组与版本尾词）。曲池去重与「已猜过」用它，
     *  同一首歌的 Live/伴奏/电影署名等不同版本不再被当成新歌 */
    fun canonicalKey(title: String?, artist: String?): String {
        var t = (title ?: "").trim()
        while (true) {
            var changed = false
            PAREN_GROUP.find(t)?.let { m ->
                val cut = t.substring(0, m.range.first).trim()
                if (cut.isNotEmpty()) { t = cut; changed = true }
            }
            SEP_TAIL.find(t)?.let { m ->
                if (VARIANT_WORD.containsMatchIn(m.groupValues[1])) {
                    val cut = t.substring(0, m.range.first).trim()
                    if (cut.isNotEmpty()) { t = cut; changed = true }
                }
            }
            FEAT_TAIL.find(t)?.let { m ->
                val cut = t.substring(0, m.range.first).trim()
                if (cut.isNotEmpty()) { t = cut; changed = true }
            }
            CJK_TAIL.find(t)?.let { m ->
                val cut = t.substring(0, m.range.first).trim()
                if (cut.isNotEmpty()) { t = cut; changed = true }
            }
            if (!changed) break
        }
        // 歌手必须按「集合」处理：合作曲在不同平台/不同曲目里顺序会反过来
        // （「卢巧音 / 王力宏」vs「王力宏 / 卢巧音」），不排序会被当成两首歌 → 同局重复、跨局记忆失效
        val artistKey = (artist ?: "")
            .split('/', '&', '、', ',', '，', '·', '+', ';', '；')
            .map { normalize(it) }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
            .joinToString("/")
        return normalize(t) + "|" + artistKey
    }

    /**
     * 主歌手（多歌手合作曲取第一个）。
     * 用于一局内的歌手去重：网关返回的 artist 形如「周杰伦 / 费玉清」，
     * 只按第一人归并不会把「周杰伦 / 费玉清」和「周杰伦」判成不同歌手。
     */
    fun primaryArtist(artist: String?): String {
        val s = (artist ?: "").trim()
        if (s.isEmpty()) return ""
        val cut = s.split('/', '&', '、', ',', '，', '·')
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?: s
        return normalize(cut)
    }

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
        val ca = normalize(canonicalTitle(a))
        val cb = normalize(canonicalTitle(b))
        if (ca.isNotEmpty() && ca == cb) return true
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
