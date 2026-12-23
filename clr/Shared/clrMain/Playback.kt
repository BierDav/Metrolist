package com.metrolist.shared.youtube.playback

import com.metrolist.innertubex.extraction.PoTokenResult
import com.metrolist.innertubex.extraction.TokenProvider

/** The other platforms make these tokens in a web view. */
@Suppress("FunctionName")
actual fun PlatformTokenProvider(): TokenProvider =
    object : TokenProvider {
        override suspend fun getPoToken(
            videoId: String,
            visitorData: String,
            cookie: String?,
        ): PoTokenResult? = null
    }

internal actual fun playbackLogPlatformDetails(): Map<String, String> =
    mapOf("platform" to "dotnet", "version" to System.Environment.Version.ToString())
