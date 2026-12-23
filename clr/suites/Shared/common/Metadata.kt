package com.metrolist.shared.state

import com.metrolist.shared.model.SongItem

// No stored overrides in the in-memory library.
object SongMetadataState {
    fun apply(song: SongItem): SongItem = song
}
