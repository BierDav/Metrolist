package com.metrolist.shared.utils

import System.Environment
import Metro.Host

actual fun restartApp() = Environment.Exit(0)

actual fun getUrlHost(url: String): String? = Host.UrlHost(url)

actual fun getDeviceDisplayMaxVideoHeight(): Int = 2160

actual val isPullToRefreshSupported: Boolean = false

actual val isDesktop: Boolean = true

actual val pacesLyricsFrames: Boolean = true

actual fun openUrl(url: String) {
    Host.Open(url)
}

actual fun tryOpenUrl(
    url: String,
    onResult: (Boolean) -> Unit,
) = onResult(Host.Open(url))

actual fun getSystemLanguage(): String = Host.Language

actual fun getAppArchitecture(): String = "dotnet"

actual fun md5Hex(input: String): String = Metro.Crypto.Md5Hex(input)

internal actual fun localeDecimalSeparator(): Char = Host.DecimalSeparator.first()

internal actual fun systemCountryCode(): String = Host.Country

internal actual fun decomposeCanonical(text: String): String = Metro.Normalization.Decompose(text)

internal actual fun composeCanonical(text: String): String = Metro.Normalization.Compose(text)

/** There is no web view here, so there are no cookies. */
actual suspend fun clearWebCookies() = Unit
