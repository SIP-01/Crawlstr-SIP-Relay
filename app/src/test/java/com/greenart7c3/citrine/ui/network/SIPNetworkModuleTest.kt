package com.greenart7c3.citrine.ui.network

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SIPNetworkModuleTest {
    @Test
    fun acceptsOnlyTheConfiguredModuleHost() {
        assertTrue(isTrustedSIPNetworkHost(SIPNetworkModule.CRAWLSTR, "crawlstr.shakespeare.wtf"))
        assertTrue(isTrustedSIPNetworkHost(SIPNetworkModule.INDEXSTR, "indexstr-v3.vercel.app"))
        assertTrue(isTrustedSIPNetworkHost(SIPNetworkModule.SEARCH, "0xsearchstr.shakespeare.wtf"))
        assertFalse(isTrustedSIPNetworkHost(SIPNetworkModule.CRAWLSTR, "crawlstr.shakespeare.wtf.attacker.invalid"))
        assertFalse(isTrustedSIPNetworkHost(SIPNetworkModule.INDEXSTR, "attacker.invalid"))
    }

    @Test
    fun hostComparisonIsCaseInsensitive() {
        assertTrue(isTrustedSIPNetworkHost(SIPNetworkModule.CRAWLSTR, "CRAWLSTR.Shakespeare.wtf"))
    }

    @Test
    fun rejectsMissingHost() {
        assertFalse(isTrustedSIPNetworkHost(SIPNetworkModule.INDEXSTR, null))
    }
}
