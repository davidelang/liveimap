package org.dlang.liveimap.settings

import org.dlang.liveimap.session.FolderEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderAccountTest {
    @Test
    fun presetAndSpecialFolders() {
        val gmail = providerAccount(MailProvider.Gmail, "  Ada@gmail.com ")
        assertEquals("Ada@gmail.com", gmail.email)
        assertEquals("Ada@gmail.com", gmail.username)
        assertEquals("imap.gmail.com", gmail.imapHost)
        assertEquals(993, gmail.imapPort)
        assertEquals(TlsMode.Implicit, gmail.tlsMode)
        assertEquals("smtp.gmail.com", gmail.smtpHost)
        assertEquals(465, gmail.smtpPort)
        assertEquals(TlsMode.Implicit, gmail.smtpTlsMode)
        assertTrue(gmail.smtpSameAsImap)
        assertEquals(SmtpNoAuth.Off, gmail.smtpNoAuth)
        assertEquals("", gmail.smtpUsername)
        assertEquals(false, gmail.jmapFolders)
        assertEquals(false, gmail.emailSubmission)
        assertEquals("password", gmail.accountAuth)
        assertTrue(gmail.sieveSameAsInbound)

        val fastmail = providerAccount(MailProvider.Fastmail, "me@example.com")
        assertEquals("me@example.com", fastmail.username)
        assertEquals("imap.fastmail.com", fastmail.imapHost)
        assertEquals(993, fastmail.imapPort)
        assertEquals("smtp.fastmail.com", fastmail.smtpHost)
        assertEquals(465, fastmail.smtpPort)
        assertEquals(TlsMode.Implicit, fastmail.tlsMode)
        assertEquals(TlsMode.Implicit, fastmail.smtpTlsMode)
        assertTrue(fastmail.smtpSameAsImap)
        assertEquals("", fastmail.smtpUsername)
        assertEquals(false, fastmail.jmapFolders)
        assertEquals("abcdefghijklmnop", providerAppPassword("abcd efgh ijkl mnop"))
        assertEquals("abcdefgh", providerAppPassword(" ab cd\tef gh "))

        val nested = providerSpecialFolders(
            listOf(
                FolderEntry("INBOX", "INBOX", false, '/', specialUse = "\\Trash"),
                FolderEntry("[Gmail]", "[Gmail]", true, '/'),
                FolderEntry("[Gmail]/Sent", "Sent", false, '/', specialUse = "\\HasNoChildren \\Sent"),
                FolderEntry("[Gmail]/Drafts", "Drafts", false, '/', specialUse = "\\Drafts"),
                FolderEntry("[Gmail]/Spam", "Spam", false, '/', specialUse = "\\Junk"),
            ),
        )
        assertEquals("[Gmail]/Sent", nested.sentMailbox)
        assertEquals("[Gmail]/Drafts", nested.postponedMailbox)
        assertEquals("[Gmail]/Spam", nested.spamMailbox)
        assertEquals("", nested.trashMailbox)
        val stored = fastmail.withProviderSpecialFolders(nested)
        assertEquals("[Gmail]/Sent", stored.sentMailbox)
        assertEquals("", stored.trashMailbox)
    }
}
