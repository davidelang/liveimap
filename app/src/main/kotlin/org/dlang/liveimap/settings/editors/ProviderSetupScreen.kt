package org.dlang.liveimap.settings.editors
import org.dlang.liveimap.i18n.S

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.launch
import org.dlang.liveimap.settings.MailProvider
import org.dlang.liveimap.settings.fastmailAppPasswordPage
import org.dlang.liveimap.settings.gmailAppPasswordPage
import org.dlang.liveimap.settings.runProviderSetup
import org.dlang.liveimap.ui.TextButton
import org.dlang.liveimap.ui.openWebPage

@Composable
fun ProviderSetupScreen(
    provider: MailProvider,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    var markerHeld by remember { mutableStateOf<Boolean?>(null) }
    DisposableEffect(appContext) {
        onDispose { org.dlang.liveimap.window.SettingsSession.leave(appContext) }
    }
    LaunchedEffect(appContext) {
        val ok = org.dlang.liveimap.window.SettingsSession.enter(appContext)
        markerHeld = ok
        if (!ok) org.dlang.liveimap.window.SettingsEntry.refuse()
    }
    if (markerHeld != true) return
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var report by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val gmail = provider == MailProvider.Gmail
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(if (gmail) S("Gmail") else S("Fastmail"))
        if (gmail) {
            Text(S("Google will not take the normal password."))
            Text(S("2-Step Verification is required. Work, school, and security-key-only accounts may not offer an app password."))
            TextButton(onClick = { openWebPage(context, gmailAppPasswordPage) }) {
                Text(S("Open the Google app password page"))
            }
        } else {
            Text(S("Fastmail will not take the normal password."))
            Text(S("Create an app password under Settings → Privacy & Security → app passwords for Mail."))
            Text(S("A Basic plan cannot use IMAP."))
            Text(S("An @fastmail.com address, an @fastmail.fm address, or a custom domain is accepted."))
            TextButton(onClick = { openWebPage(context, fastmailAppPasswordPage) }) {
                Text(S("Open the Fastmail app password page"))
            }
        }
        Text(S("Email address"))
        OutlinedTextField(
            email,
            { email = it },
            Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        Text(S("App password"))
        OutlinedTextField(
            password,
            { password = it },
            Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        if (report.isNotEmpty()) Text(report)
        if (busy) Text(S("Testing…", name = "setup_testing"))
        TextButton(
            onClick = {
                if (busy) return@TextButton
                scope.launch {
                    busy = true
                    report = ""
                    val failure = runProviderSetup(context, provider, email, password)
                    busy = false
                    if (failure == null) onDone() else report = failure
                }
            },
            enabled = !busy,
        ) { Text(S("Finish")) }
    }
}
