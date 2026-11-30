package org.dlang.liveimap.settings.editors
import org.dlang.liveimap.i18n.S

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.dlang.liveimap.oauth.OauthBridge
import org.dlang.liveimap.oauth.OauthSetupHold
import org.dlang.liveimap.oauth.openOauthBrowser
import org.dlang.liveimap.settings.OauthSignInProvider
import org.dlang.liveimap.settings.googleOauthAccount
import org.dlang.liveimap.settings.microsoftOauthAccount
import org.dlang.liveimap.settings.oauthSetupGoogle
import org.dlang.liveimap.settings.oauthSetupMicrosoft
import org.dlang.liveimap.settings.runOauthProviderSetup
import org.dlang.liveimap.ui.TextButton

@Composable
fun OauthProviderSetupScreen(
    provider: OauthSignInProvider,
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
    val google = provider == OauthSignInProvider.Google
    val hold = if (google) oauthSetupGoogle else oauthSetupMicrosoft
    var email by remember { mutableStateOf("") }
    var report by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var waiting by remember { mutableStateOf(false) }
    LifecycleStartEffect(hold) {
        scope.launch {
            val result = withContext(Dispatchers.IO) { OauthSetupHold.takeResult(context, hold) } ?: return@launch
            waiting = false
            val token = result.token
            if (result.error != null || token == null) {
                busy = false
                report = result.error ?: "browser sign-in: failed"
                return@launch
            }
            busy = true
            report = ""
            val failure = withContext(Dispatchers.IO) { runOauthProviderSetup(context, result.settings, token) }
            busy = false
            if (failure == null) onDone() else report = failure
        }
        onStopOrDispose { }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(if (google) S("Sign in with Google") else S("Sign in with Microsoft"))
        Text(S("The browser asks for access. This app stores no password and no client secret."))
        Text(S("Email address"))
        OutlinedTextField(
            email,
            { email = it },
            Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        if (report.isNotEmpty()) Text(report)
        if (busy) Text(S("Testing…", name = "setup_testing"))
        if (waiting && !busy) Text(S("Waiting for the browser…"))
        val needEmail = S("Enter the email address for this account.")
        val noClient = S("Sign in is not available until a client ID is set.")
        TextButton(
            onClick = {
                if (busy) return@TextButton
                val settings = if (google) googleOauthAccount(email) else microsoftOauthAccount(email)
                if (settings.email.isEmpty()) {
                    report = needEmail
                    return@TextButton
                }
                if (settings.oauthClientId.isBlank()) {
                    report = noClient
                    return@TextButton
                }
                scope.launch {
                    busy = true
                    report = ""
                    val url = try {
                        withContext(Dispatchers.IO) { OauthBridge.beginProviderSignIn(context, hold, settings) }
                    } catch (error: Exception) {
                        busy = false
                        report = error.message ?: "browser sign-in: failed"
                        null
                    }
                    if (url != null) {
                        waiting = true
                        busy = false
                        openOauthBrowser(context, url)
                    }
                }
            },
            enabled = !busy,
        ) { Text(S("Finish")) }
    }
}
