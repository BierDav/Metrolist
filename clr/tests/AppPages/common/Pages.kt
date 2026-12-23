package apppages

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SearchSummary
import com.metrolist.shared.model.SearchSummaryPage
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.playback.LocalPlaybackController
import com.metrolist.shared.ui.player.QueueEvent
import com.metrolist.shared.ui.player.QueueScreen
import com.metrolist.shared.ui.player.QueueScreenState
import com.metrolist.shared.ui.player.QueueTrack
import com.metrolist.shared.ui.screens.PlaylistContent
import com.metrolist.shared.ui.screens.SearchContent
import com.metrolist.shared.ui.screens.StatisticsItem
import com.metrolist.shared.ui.screens.StatisticsScreen
import com.metrolist.shared.ui.screens.StatisticsUiState
import com.metrolist.shared.ui.screens.playlistContentText
import com.metrolist.shared.ui.screens.searchContentText
import com.metrolist.shared.ui.theme.MetrolistTheme
import com.metrolist.shared.viewmodels.SearchViewModel

/** The app's theme, with the font of the test in place of the system's. */
@Composable
internal fun Page(font: FontFamily, dark: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides rememberNavigationEventDispatcherOwner(parent = null)) {
        MetrolistTheme(darkTheme = dark) {
            MaterialTheme(MaterialTheme.colorScheme, MaterialTheme.motionScheme, MaterialTheme.shapes, Typography(fontFamily = font)) { CompositionLocalProvider(LocalPlaybackController provides remember { SilentPlayer {} }) { Surface { content() } } }
        }
    }
}

internal val words = listOf("Amber", "Birch", "Cobalt", "Dune", "Ember", "Fjord", "Gravel", "Harbour", "Iris", "Juniper", "Kestrel", "Lantern")

internal fun song(i: Int) = SongItem(
    id = "song$i", title = "${words[i % words.size]} ${words[(i * 5 + 3) % words.size]} $i", thumbnail = null,
    artists = listOf(ArtistTiny(name = "Artist ${i % 7}", id = "artist${i % 7}")), album = null, duration = 61L + i * 37, isExplicit = i % 4 == 1,
)

val scenes = listOf(
    Scene("queue", listOf(30, 50, 84, 130, 170, 200, 262, 300, 350), gestures {
        drag(40, 200f, 600f, 200f, 300f)                      // scroll, with a fling
        tap(100, 200f, 400f)                                  // play a track
        tap(140, 376f, 36f)                                   // unlock the queue
        drag(180, 30f, 300f, 30f, 440f, hold = 45, steps = 30, rest = 15) // reorder by the handle that came in
        drag(310, 330f, 560f, 60f, 560f)                      // swipe a track away
    }) { font, log ->
        var state by remember {
            mutableStateOf(QueueScreenState(tracks = List(30) { i ->
                QueueTrack(id = "t$i", title = "${words[i % words.size]} $i", artist = "Artist ${i % 5}", thumbnailUrl = null, duration = 95_000L + i * 4_321,
                    isExplicit = i % 3 == 0, isLiked = i % 4 == 0, isSaved = i % 5 == 0, isDownloaded = i % 6 == 0, queueIndex = i, entryKey = 100L + i, uniqueKey = "u$i")
            }, currentEntryKey = 102L, currentDuration = 103_642L))
        }
        Page(font) {
            QueueScreen(state, onEvent = { event ->
                log(event.toString())
                val tracks = state.tracks
                when (event) {
                    is QueueEvent.PlayTrack -> state = state.copy(currentEntryKey = event.entryKey)
                    is QueueEvent.RemoveTrack -> state = state.copy(tracks = tracks.filterNot { it.entryKey == event.entryKey })
                    is QueueEvent.ReorderTrack -> {
                        val moved = tracks.first { it.entryKey == event.fromEntryKey }
                        val to = tracks.indexOfFirst { it.entryKey == event.toEntryKey }
                        state = state.copy(tracks = tracks.filterNot { it === moved }.toMutableList().apply { add(to, moved) })
                    }
                    else -> {}
                }
            }, onDismiss = { log("dismiss") })
        }
    },
    Scene("playlist", listOf(30, 60, 90, 150, 180), gestures {
        drag(40, 200f, 650f, 200f, 250f)
        tap(150, 200f, 500f)
    }) { font, log ->
        val songs = remember { List(40, ::song) }
        var current by remember { mutableStateOf<String?>("song3") }
        Page(font, dark = true) {
            PlaylistContent(
                playlist = PlaylistItem(id = "list", title = "Evening walk", thumbnail = null, author = "Somebody", songCount = "40 songs", description = "Forty invented songs."),
                songs = songs, text = playlistContentText(), currentSongId = current, isPlaying = false,
                onPlayAll = { log("play all") }, onShuffle = { log("shuffle") },
                onTrackClick = { song, i -> log("track ${song.id} $i"); current = song.id }, onTrackMenuClick = { song, i -> log("menu ${song.id} $i") },
            )
        }
    },
    Scene("statistics", listOf(30, 60, 90, 130), gestures {
        drag(40, 200f, 650f, 200f, 200f)
        drag(95, 200f, 650f, 200f, 100f)
    }) { font, log ->
        fun items(kind: String, n: Int) = List(n) { StatisticsItem(id = "$kind$it", title = "${words[(it * 7) % words.size]} $kind", subtitle = "${(n - it) * 3} plays", thumbnailUrl = null, circularArtwork = kind == "artist") }
        Page(font) {
            StatisticsScreen(
                state = StatisticsUiState(totalPlays = 1234, totalTimeMs = 98_765_432, artistCount = 87, albumCount = 45,
                    dailyStats = (1..7).associate { "2026-01-0$it" to it * it % 11 }, hourlyStats = (0..23).associateWith { it * 5 % 13 },
                    tracks = items("track", 8), albums = items("album", 6), artists = items("artist", 7)),
                onPeriodSelected = { log("period $it") }, onModeSelected = { log("mode $it") }, onDateRangeSelected = { log("range $it") },
                onPlayTracks = { log("play $it") }, onRefresh = null, exportLabel = "Export", onExport = { true }, onItemClick = { log("item ${it.id}") },
            )
        }
    },
    Scene("search", listOf(30, 60, 90, 150, 180), gestures {
        drag(40, 200f, 650f, 200f, 550f)
        tap(150, 200f, 330f)                                  // open the third track
    }) { font, log ->
        val found = remember {
            SearchSummaryPage(listOf(
                SearchSummary("Top result", listOf(ArtistItem(id = "artist1", title = "Artist 1", thumbnail = null, subscribers = "12K")), isTopResult = true),
                SearchSummary("Songs", List(6, ::song)),
                SearchSummary("Albums", List(4) { AlbumItem(id = "album$it", title = "${words[it + 4]} album", thumbnail = null, artists = listOf(ArtistTiny(name = "Artist $it", id = null)), year = "${2001 + it}") }),
            ))
        }
        Page(font) {
            SearchContent(
                uiState = SearchViewModel.SearchUiState(query = "amber", isQuerySubmitted = true, hasSearched = true, unfilteredSearchSummary = found, searchSummary = found),
                text = searchContentText(), onItemClick = { log("item ${it.id}") }, onItemLongClick = { log("long ${it.id}") }, onPlaylistPlay = {}, onSongSave = {},
                onHistoryItemClick = {}, onHistoryItemInsert = {}, onClearHistory = {}, onFilterSelected = { log("filter $it") }, onLoadMore = { log("more") }, onRetryLoadMore = {},
            )
        }
    },
)
