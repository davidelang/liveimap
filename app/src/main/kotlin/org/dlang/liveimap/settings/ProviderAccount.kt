package org.dlang.liveimap.settings

import android.content.Context
import kotlinx.coroutines.CancellationException
import org.dlang.liveimap.accounts.AccountStore
import org.dlang.liveimap.session.FolderEntry
import org.dlang.liveimap.session.MailSession
import org.dlang.liveimap.session.mailboxMarkedTrash
import org.dlang.liveimap.ui.folder.markedMailbox

enum class MailProvider {
    Gmail,
    Fastmail,
}

internal const val gmailSetupRoute = "settings/provider/gmail"
internal const val fastmailSetupRoute = "settings/provider/fastmail"

const val gmailAppPasswordPage = "https://myaccount.google.com/apppasswords"
const val fastmailAppPasswordPage = "https://www.fastmail.help/hc/en-us/articles/360058752854-App-passwords"

data class ProviderSpecialFolders(
    val sentMailbox: String = "",
    val postponedMailbox: String = "",
    val spamMailbox: String = "",
    val trashMailbox: String = "",
)

/** Gmail or Fastmail servers. The username is the full address. JMAP stays off. */
fun providerAccount(provider: MailProvider, address: String): Settings {
    val email = address.trim()
    val gmail = provider == MailProvider.Gmail
    return newAccountSettings().copy(
        email = email,
        username = email,
        imapHost = if (gmail) "imap.gmail.com" else "imap.fastmail.com",
        imapPort = 993,
        tlsMode = TlsMode.Implicit,
        smtpHost = if (gmail) "smtp.gmail.com" else "smtp.fastmail.com",
        smtpPort = 465,
        smtpTlsMode = TlsMode.Implicit,
        smtpSameAsImap = true,
        smtpNoAuth = SmtpNoAuth.Off,
        smtpUsername = "",
        jmapFolders = false,
        emailSubmission = false,
        accountAuth = "password",
    )
}

/** Google shows an app password in groups of four. The spaces are not part of it. */
fun providerAppPassword(raw: String): String = buildString(raw.length) {
    for (ch in raw) {
        if (!ch.isWhitespace()) append(ch)
    }
}

/** `\Sent`, `\Drafts`, `\Junk`, and `\Trash` from a folder list that already includes children. */
fun providerSpecialFolders(entries: List<FolderEntry>): ProviderSpecialFolders {
    fun mark(flag: String): String =
        markedMailbox(entries, flag, { it.mailbox }, { it.specialUse }).orEmpty()
    return ProviderSpecialFolders(
        sentMailbox = mark("\\Sent"),
        postponedMailbox = mark("\\Drafts"),
        spamMailbox = mark("\\Junk"),
        trashMailbox = mailboxMarkedTrash(entries),
    )
}

fun Settings.withProviderSpecialFolders(folders: ProviderSpecialFolders): Settings = copy(
    sentMailbox = folders.sentMailbox,
    postponedMailbox = folders.postponedMailbox,
    spamMailbox = folders.spamMailbox,
    trashMailbox = folders.trashMailbox,
)

/** Every listed folder, including children. `listLevel` is one level. */
internal suspend fun foldersOnSession(session: MailSession): List<FolderEntry> {
    val prefixes = try {
        session.namespaces().map { it.prefix }.distinct()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        emptyList()
    }
    val roots = if (prefixes.isEmpty()) listOf("") else prefixes
    val into = ArrayList<FolderEntry>()
    val seen = HashSet<String>()
    val pending = mutableListOf<Pair<String, String?>>()
    var index = 0
    for (prefix in roots) pending += prefix to null
    while (index < pending.size) {
        val (prefix, parent) = pending[index]
        index += 1
        val level = try {
            session.listLevel(prefix, parent, false)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            continue
        }
        for (entry in level) {
            if (!seen.add(entry.mailbox)) continue
            into += entry
            if (entry.hasChildren) pending += prefix to entry.mailbox
        }
    }
    return into
}

/**
 * Both logins must succeed. A failure returns the probe text and creates nothing.
 * A list failure leaves the four mailboxes blank; the logins still decide.
 * Null means the account was created.
 */
internal suspend fun runProviderSetup(
    context: Context,
    provider: MailProvider,
    address: String,
    rawPassword: String,
): String? {
    val password = providerAppPassword(rawPassword)
    val settings = providerAccount(provider, address)
    val found = ArrayList<FolderEntry>()
    val lines = testAccountLogins(
        settings,
        testAccountProbes(
            "setup",
            settings,
            password,
            password,
            onImap = { session ->
                try {
                    found += foldersOnSession(session)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    found.clear()
                }
            },
        ),
    )
    if (lines.any { it.startsWith("FAIL") }) return lines.joinToString("\n")
    return try {
        val stored = settings.withProviderSpecialFolders(providerSpecialFolders(found))
        val id = AccountStore.shared(context).createAccount(stored, password, password)
        if (id.isEmpty()) org.dlang.liveimap.i18n.S(context, "Setup could not be saved") else null
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        org.dlang.liveimap.i18n.S(context, "Setup could not be saved")
    }
}
