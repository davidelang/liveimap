package org.dlang.liveimap.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DeveloperSupportTest {
    @Test
    fun sideloadSupportHasPaypalAndZelleNotGoogle() {
        val support = developerSupport()
        assertEquals("https://paypal.me/todlang", support.paypalUrl)
        assertEquals("In your bank's Zelle, send to david@lang.hm.", support.zelleSentence)
        assertEquals("david@lang.hm", support.copyAddress)
        assertEquals("PayPal will take $.51 or a $1 top.", support.feeSentence)
        assertEquals(null, support.tipLabel)
        assertEquals(null, support.tipPending)
        val joined = listOfNotNull(
            support.paypalUrl,
            support.zelleSentence,
            support.copyAddress,
            support.feeSentence,
            support.tipLabel,
            support.tipPending,
        ).joinToString("\n")
        assertFalse(joined.contains("Tip with Google Play"))
        assertFalse(joined.contains("This build cannot take a tip yet."))
    }
}
