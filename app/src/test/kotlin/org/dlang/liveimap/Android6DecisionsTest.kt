package org.dlang.liveimap

import org.dlang.liveimap.accounts.accountNoticeUsesChannel
import org.dlang.liveimap.ui.reader.legacyNavigationMayPrompt
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Android6DecisionsTest {
    @Test fun legacyUrlAndNoticeChannel() {
        assertFalse(legacyNavigationMayPrompt(null))
        assertFalse(legacyNavigationMayPrompt(""))
        assertTrue(legacyNavigationMayPrompt("https://example.test/a"))
        assertFalse(accountNoticeUsesChannel(23))
        assertFalse(accountNoticeUsesChannel(24))
        assertTrue(accountNoticeUsesChannel(26))
    }
}
