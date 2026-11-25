package org.dlang.liveimap.ui

internal fun developerSupport(): DeveloperSupport = DeveloperSupport(
    paypalUrl = null,
    zelleSentence = null,
    copyAddress = null,
    feeSentence = null,
    tipLabel = org.dlang.liveimap.i18n.literal.S("Tip with Google Play"),
    tipPending = org.dlang.liveimap.i18n.literal.S("This build cannot take a tip yet."),
)
