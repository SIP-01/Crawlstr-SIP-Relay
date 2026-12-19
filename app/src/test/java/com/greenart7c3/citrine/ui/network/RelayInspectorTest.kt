package com.greenart7c3.citrine.ui.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RelayInspectorTest {
    @Test
    fun convertsSecureWebSocketEndpointToHttps() {
        assertEquals(
            "https://relay.example/path",
            nip11HttpEndpoint("wss://relay.example/path?ignored=yes#fragment"),
        )
    }

    @Test
    fun convertsPlainWebSocketEndpointToHttp() {
        assertEquals(
            "http://localhost:4869",
            nip11HttpEndpoint("ws://localhost:4869/"),
        )
    }

    @Test
    fun preservesCustomPortAndIpv6Authority() {
        assertEquals(
            "https://[::1]:9443",
            nip11HttpEndpoint("wss://[::1]:9443"),
        )
    }

    @Test
    fun rejectsUnsupportedSchemes() {
        assertThrows(IllegalArgumentException::class.java) {
            nip11HttpEndpoint("ftp://relay.example")
        }
    }

    @Test
    fun rejectsEmbeddedCredentials() {
        assertThrows(IllegalArgumentException::class.java) {
            nip11HttpEndpoint("wss://user:password@relay.example")
        }
    }

    @Test
    fun rejectsMissingHost() {
        assertThrows(IllegalArgumentException::class.java) {
            nip11HttpEndpoint("wss:///missing-host")
        }
    }
}
