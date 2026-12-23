package com.metrolist.shared.backup

internal actual fun extractPrismFavoritesXmlText(xml: String): String? = Metro.Host.PreferenceString(xml, "favorites")
