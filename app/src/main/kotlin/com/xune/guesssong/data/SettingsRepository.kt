package com.xune.guesssong.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.Inet4Address
import java.net.NetworkInterface

/** 服务器地址与 API Key 的本地存储（SharedPreferences） */
class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _endpoint = MutableStateFlow(
        Endpoint(
            baseUrl = prefs.getString(KEY_BASE_URL, Endpoints.LOOPBACK_URL)?.takeIf { it.isNotBlank() } ?: Endpoints.LOOPBACK_URL,
            apiKey = prefs.getString(KEY_API_KEY, "").orEmpty(),
        ),
    )
    val endpoint: StateFlow<Endpoint> = _endpoint

    fun endpointValue(): Endpoint = _endpoint.value

    /** 保存设置；地址不合法返回 false 且不修改 */
    fun save(baseUrl: String, apiKey: String): Boolean {
        val normalized = Endpoints.normalizeBaseUrl(baseUrl) ?: return false
        prefs.edit()
            .putString(KEY_BASE_URL, normalized)
            .putString(KEY_API_KEY, apiKey.trim())
            .apply()
        _endpoint.value = Endpoint(normalized, apiKey.trim())
        return true
    }

    private companion object {
        const val KEY_BASE_URL = "base_url"
        const val KEY_API_KEY = "api_key"
    }
}

object Endpoints {
    const val DEFAULT_PORT = 9101
    const val LOOPBACK_URL = "http://127.0.0.1:$DEFAULT_PORT"

    /** 输入规范化：补全协议、去尾部斜杠、丢弃路径/查询/片段；非法返回 null */
    fun normalizeBaseUrl(raw: String): String? {
        var text = raw.trim()
        if (text.isEmpty()) return null
        if (!text.contains("://")) text = "http://$text"
        val scheme = text.substringBefore("://", "").lowercase()
        if (scheme != "http" && scheme != "https") return null
        val url = text.toHttpUrlOrNull() ?: return null
        if (url.host.isBlank()) return null
        val cleaned = url.newBuilder().encodedPath("/").query(null).fragment(null).build().toString().trimEnd('/')
        return cleaned.ifEmpty { null }
    }

    /** 本机所有局域网 IPv4 对应的网关地址（默认端口 9101） */
    fun lanUrls(): List<String> {
        val out = LinkedHashSet<String>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                for (address in iface.inetAddresses) {
                    if (address is Inet4Address && !address.isLoopbackAddress && address.isSiteLocalAddress) {
                        out += "http://${address.hostAddress}:$DEFAULT_PORT"
                    }
                }
            }
        } catch (_: Exception) {
            // 枚举网卡失败时只提供本机回环预设
        }
        return out.toList()
    }

    /** 是否是本机/局域网地址（Android 17 起访问这些地址需要本地网络权限） */
    fun isLocalAddress(url: String): Boolean {
        val host = url.toHttpUrlOrNull()?.host?.lowercase() ?: return false
        if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host.endsWith(".local")) return true
        val parts = host.split('.').mapNotNull { it.toIntOrNull() }
        if (parts.size != 4) return false
        return parts[0] == 127 ||
            parts[0] == 10 ||
            (parts[0] == 192 && parts[1] == 168) ||
            (parts[0] == 172 && parts[1] in 16..31) ||
            (parts[0] == 169 && parts[1] == 254)
    }

    fun maskKey(key: String): String {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return "未填写"
        if (trimmed.length <= 8) return "••••••"
        return trimmed.take(4) + "••••" + trimmed.takeLast(2)
    }
}
