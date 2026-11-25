package org.dlang.liveimap.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import org.dlang.liveimap.i18n.S

internal data class DeveloperSupport(
    val paypalUrl: String?,
    val zelleSentence: String?,
    val copyAddress: String?,
    val feeSentence: String?,
    val tipLabel: String?,
    val tipPending: String?,
)

@Composable
internal fun DeveloperSupportBlock(support: DeveloperSupport) {
    val context = LocalContext.current
    val paypalUrl = support.paypalUrl
    if (paypalUrl != null) {
        TextButton(onClick = { openWebPage(context, paypalUrl) }) {
            Text(S(paypalUrl))
        }
    }
    val zelle = support.zelleSentence
    if (zelle != null) {
        Text(S(zelle))
    }
    val copyAddress = support.copyAddress
    if (copyAddress != null) {
        TextButton(onClick = { copySupportAddress(context, copyAddress) }) {
            Text(S("Copy"))
        }
    }
    val fee = support.feeSentence
    if (fee != null) {
        Text(S(fee))
    }
    val pending = support.tipPending
    if (pending != null) {
        Text(S(pending))
    }
    val tip = support.tipLabel
    if (tip != null) {
        TextButton(onClick = {}, enabled = false) {
            Text(S(tip))
        }
    }
}

private fun copySupportAddress(context: Context, address: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(address, address))
}
