package org.dlang.liveimap.ui

internal fun developerSupport(): DeveloperSupport = DeveloperSupport(
    paypalUrl = org.dlang.liveimap.i18n.literal.S("https://paypal.me/todlang"),
    zelleSentence = org.dlang.liveimap.i18n.literal.S("In your bank's Zelle, send to david@lang.hm."),
    copyAddress = "david@lang.hm",
    feeSentence = org.dlang.liveimap.i18n.literal.S("PayPal will take \$.51 or a \$1 top."),
    tipLabel = null,
    tipPending = null,
)
