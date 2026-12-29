package com.xune.guesssong.core

import com.xune.guesssong.data.Endpoints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EndpointsTest {
    @Test
    fun normalizeAddsSchemeAndTrimsTrailingSlash() {
        assertEquals("http://127.0.0.1:9101", Endpoints.normalizeBaseUrl("127.0.0.1:9101"))
        assertEquals("http://127.0.0.1:9101", Endpoints.normalizeBaseUrl(" http://127.0.0.1:9101/ "))
        assertEquals("http://192.168.1.20:9101", Endpoints.normalizeBaseUrl("192.168.1.20:9101"))
    }

    @Test
    fun normalizeDropsPathQueryAndFragment() {
        assertEquals("https://guess.example.com", Endpoints.normalizeBaseUrl("https://guess.example.com/api/v1?x=1#frag"))
    }

    @Test
    fun normalizeRejectsInvalidInput() {
        assertNull(Endpoints.normalizeBaseUrl(""))
        assertNull(Endpoints.normalizeBaseUrl("   "))
        assertNull(Endpoints.normalizeBaseUrl("ftp://example.com"))
        assertNull(Endpoints.normalizeBaseUrl("http://"))
    }

    @Test
    fun loopbackPresetUsesGatewayPort() {
        assertEquals("http://127.0.0.1:9101", Endpoints.LOOPBACK_URL)
        assertTrue(Endpoints.isLocalAddress(Endpoints.LOOPBACK_URL))
    }

    @Test
    fun isLocalAddressCoversPrivateRangesOnly() {
        assertTrue(Endpoints.isLocalAddress("http://localhost:9101"))
        assertTrue(Endpoints.isLocalAddress("http://127.0.0.1:9101"))
        assertTrue(Endpoints.isLocalAddress("http://192.168.1.20:9101"))
        assertTrue(Endpoints.isLocalAddress("http://10.0.0.8:9101"))
        assertTrue(Endpoints.isLocalAddress("http://172.20.1.1:9101"))
        assertFalse(Endpoints.isLocalAddress("http://172.32.1.1:9101"))
        assertFalse(Endpoints.isLocalAddress("https://guess.example.com"))
    }

    @Test
    fun maskKeyHidesSecrets() {
        assertEquals("未填写", Endpoints.maskKey(""))
        assertEquals("••••••", Endpoints.maskKey("abc"))
        assertEquals("1234••••90", Endpoints.maskKey("1234567890"))
    }
}
