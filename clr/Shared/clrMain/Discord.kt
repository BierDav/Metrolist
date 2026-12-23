package com.metrolist.shared.discord

import com.metrolist.shared.utils.openUrl

actual fun getSystemLocale(): String = Metro.Host.LanguageTag.replace('-', '_')

actual val platformOs: String =
    when {
        System.OperatingSystem.IsWindows() -> "Windows"
        System.OperatingSystem.IsMacOS() -> "Mac OS X"
        else -> "Linux"
    }
actual val platformBrowser: String = "Discord " + if (platformOs == "Mac OS X") "Mac" else platformOs
actual val platformDevice: String = "Metrolist Desktop"
actual val platformOsVersion: String = System.Environment.OSVersion.Version.ToString()
actual val platformOsSdkVersion: String = platformOsVersion
actual val platformUserAgent: String = platformBrowser.replace(' ', '-') + "/314013;RNA"

actual fun openDiscordUrl(
    url: String,
    context: Any?,
) = openUrl(url)
