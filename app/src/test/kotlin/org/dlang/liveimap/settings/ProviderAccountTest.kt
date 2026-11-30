package org.dlang.liveimap.settings

import java.net.URLEncoder
import org.dlang.liveimap.oauth.OAUTH_REDIRECT_URI
import org.dlang.liveimap.oauth.authorizationCodeBody
import org.dlang.liveimap.oauth.oauthBrowserQueryExtras
import org.dlang.liveimap.oauth.oauthRedirectAccepted
import org.dlang.liveimap.oauth.prepareBrowserSignIn
import org.dlang.liveimap.session.FolderEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun googleAndMicrosoftOauthPresets() {
        assertFalse(oauthSignInButtonShown(GOOGLE_OAUTH_CLIENT_ID))
        assertFalse(oauthSignInButtonShown(MICROSOFT_OAUTH_CLIENT_ID))
        assertTrue(oauthSignInButtonShown("client"))
        val google = googleOauthAccount("  Ada@gmail.com ")
        assertEquals("Ada@gmail.com", google.email)
        assertEquals("Ada@gmail.com", google.username)
        assertEquals("imap.gmail.com", google.imapHost)
        assertEquals(993, google.imapPort)
        assertEquals(TlsMode.Implicit, google.tlsMode)
        assertEquals("smtp.gmail.com", google.smtpHost)
        assertEquals(465, google.smtpPort)
        assertEquals(TlsMode.Implicit, google.smtpTlsMode)
        assertTrue(google.smtpSameAsImap)
        assertEquals(false, google.jmapFolders)
        assertEquals(false, google.emailSubmission)
        assertEquals("oauth2", google.accountAuth)
        assertEquals("https://accounts.google.com/o/oauth2/v2/auth", google.oauthAuthorizationEndpoint)
        assertEquals("https://oauth2.googleapis.com/token", google.oauthTokenEndpoint)
        assertEquals("https://mail.google.com/", google.oauthScopes)
        assertEquals(GOOGLE_OAUTH_REDIRECT_URI, google.oauthRedirectUri)
        assertEquals("XOAUTH2", google.oauthMechanism)
        assertEquals(GOOGLE_OAUTH_CLIENT_ID, google.oauthClientId)
        assertFalse(google.encode().contains("oauthClientSecret"))
        assertFalse(google.encode().contains("client_secret"))

        val microsoft = microsoftOauthAccount("me@example.com")
        assertEquals("me@example.com", microsoft.username)
        assertEquals("outlook.office365.com", microsoft.imapHost)
        assertEquals(993, microsoft.imapPort)
        assertEquals(TlsMode.Implicit, microsoft.tlsMode)
        assertEquals("smtp.office365.com", microsoft.smtpHost)
        assertEquals(587, microsoft.smtpPort)
        assertEquals(TlsMode.StartTls, microsoft.smtpTlsMode)
        assertTrue(microsoft.smtpSameAsImap)
        assertEquals(false, microsoft.jmapFolders)
        assertEquals("oauth2", microsoft.accountAuth)
        assertEquals("https://login.microsoftonline.com/common/oauth2/v2.0/authorize", microsoft.oauthAuthorizationEndpoint)
        assertEquals("https://login.microsoftonline.com/common/oauth2/v2.0/token", microsoft.oauthTokenEndpoint)
        assertEquals(
            "https://outlook.office.com/IMAP.AccessAsUser.All https://outlook.office.com/SMTP.Send offline_access",
            microsoft.oauthScopes,
        )
        assertEquals(OAUTH_REDIRECT_URI, microsoft.oauthRedirectUri)
        assertEquals("XOAUTH2", microsoft.oauthMechanism)
        assertEquals(MICROSOFT_OAUTH_CLIENT_ID, microsoft.oauthClientId)
        assertFalse(authorizationCodeBody(microsoft, "c", "v", null).contains("client_secret"))
        assertFalse(authorizationCodeBody(microsoft, "c", "v", "").contains("client_secret"))

        val googleUrl = prepareBrowserSignIn(google.copy(oauthClientId = "client"), { _ -> }, { null })
        assertTrue(googleUrl.contains("redirect_uri=" + URLEncoder.encode(GOOGLE_OAUTH_REDIRECT_URI, "UTF-8")))
        assertTrue(authorizationCodeBody(google, "c", "v", null).contains("redirect_uri=" + URLEncoder.encode(GOOGLE_OAUTH_REDIRECT_URI, "UTF-8")))
        val microsoftUrl = prepareBrowserSignIn(microsoft.copy(oauthClientId = "client"), { _ -> }, { null })
        assertTrue(microsoftUrl.contains("redirect_uri=" + URLEncoder.encode(OAUTH_REDIRECT_URI, "UTF-8")))
        val googleExtra = oauthBrowserQueryExtras(google)
        assertTrue(googleExtra.contains("login_hint" to "Ada@gmail.com"))
        assertTrue(googleExtra.contains("access_type" to "offline"))
        assertFalse(oauthBrowserQueryExtras(microsoft).any { it.first == "access_type" })

        assertTrue(oauthRedirectAccepted("com.davidlang.liveimap", null, "/oauth2redirect"))
        assertTrue(oauthRedirectAccepted("https", "liveimap.lang.hm", "/oauth2redirect"))
        assertTrue(oauthRedirectAccepted("https", "LiveIMAP.lang.hm", "/oauth2redirect"))
        assertFalse(oauthRedirectAccepted("http", "liveimap.lang.hm", "/oauth2redirect"))
        assertFalse(oauthRedirectAccepted("https", "evil.example", "/oauth2redirect"))
        assertFalse(oauthRedirectAccepted("https", "liveimap.lang.hm", "/other"))
        assertFalse(oauthRedirectAccepted("com.davidlang.liveimap", null, "/other"))
    }
}
