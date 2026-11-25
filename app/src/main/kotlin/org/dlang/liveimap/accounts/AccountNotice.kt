package org.dlang.liveimap.accounts

/** Notification channels exist from API 26. Below that the account notice has no channel. */
internal fun accountNoticeUsesChannel(sdkInt: Int): Boolean = sdkInt >= 26
