package com.metrolist.shared.ui.wrapped

import com.metrolist.shared.model.SongItem

/** No sound: every song fails, which the page has to handle anyway. */
internal actual fun createWrappedAudioLibrary(onInterrupted: () -> Unit): WrappedAudioLibrary =
    object : WrappedAudioLibrary {
        override suspend fun prepare(song: SongItem): String = throw UnsupportedOperationException("No audio on .NET")

        override fun close() = Unit
    }

internal actual fun createWrappedAudioPlayer(
    onEnded: () -> Unit,
    onFailure: () -> Unit,
    onInterrupted: () -> Unit,
    volume: Float,
): WrappedAudioPlayer =
    object : WrappedAudioPlayer {
        override suspend fun prepare(path: String) = onFailure()

        override fun play() = Unit

        override fun setVolume(volume: Float) = Unit

        override fun close() = Unit
    }
