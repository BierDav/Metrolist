package com.metrolist.innertubex.models

internal actual fun defaultYouTubeLocale(): YouTubeLocale {
    val culture = System.Globalization.CultureInfo.CurrentUICulture
    val tag: String = culture.Name
    val region = tag.substringAfterLast('-', "")
    return YouTubeLocale(gl = if (region.length == 2) region.uppercase() else "", hl = tag)
}
