package apppages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.EpisodeItem
import com.metrolist.shared.model.HistoryEntryUi
import com.metrolist.shared.model.HistorySortMode
import com.metrolist.shared.model.HomeSection
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.PodcastItem
import com.metrolist.shared.model.PodcastPage
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.SortDirection
import com.metrolist.shared.model.WordTimestamp
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.filterAndSortHistory
import com.metrolist.shared.ui.components.MiniPlayer
import com.metrolist.shared.ui.components.lyrics.LyricsView
import com.metrolist.shared.ui.equalizer.MetroEqScreen
import com.metrolist.shared.ui.listentogether.ListenTogetherScreen
import com.metrolist.shared.ui.screens.AlbumContent
import com.metrolist.shared.ui.screens.ArtistScreen
import com.metrolist.shared.ui.screens.HistoryContent
import com.metrolist.shared.ui.screens.HomeContent
import com.metrolist.shared.ui.screens.LibraryContent
import com.metrolist.shared.ui.screens.LibraryFilter
import com.metrolist.shared.ui.screens.PodcastContent
import com.metrolist.shared.ui.screens.StatisticsDetail
import com.metrolist.shared.ui.screens.StatisticsDetailScreen
import com.metrolist.shared.ui.screens.StatisticsItem
import com.metrolist.shared.ui.screens.albumContentText
import com.metrolist.shared.ui.screens.homeContentText
import com.metrolist.shared.ui.screens.libraryContentText
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.ui.settings.SettingsPlatform
import com.metrolist.shared.ui.settings.SharedSettingsHost
import com.metrolist.shared.ui.settings.SharedSettingsScreen
import com.metrolist.shared.ui.playback.LocalPlaybackController
import com.metrolist.shared.ui.playback.PlaybackController
import com.metrolist.shared.ui.playback.PlaybackUiState
import com.metrolist.shared.viewmodels.HomeViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Plays nothing, and says what it was asked to play. */
internal class SilentPlayer(private val log: (String) -> Unit) : PlaybackController {
    override val state: StateFlow<PlaybackUiState> = MutableStateFlow(PlaybackUiState())
    override fun play(song: SongItem, queue: List<SongItem>, songsOnly: Boolean) = log("play ${song.id} of ${queue.size}")
    override fun shuffleQueue(songs: List<SongItem>, queueTitle: String?, songsOnly: Boolean) = log("shuffle ${songs.size}")
    override fun togglePlayPause() = log("toggle")
    override fun seekTo(positionMs: Long) = log("seek $positionMs")
    override fun skipToNext() = log("next")
    override fun skipToPrevious() = log("previous")
    override fun setPlaybackSpeed(speed: Float) = Unit
    override fun startRadio(song: SongItem) = log("radio ${song.id}")
    override fun playNext(songs: List<SongItem>) = log("play next ${songs.size}")
    override fun addToQueue(songs: List<SongItem>) = log("add ${songs.size}")
}

internal fun album(i: Int) = AlbumItem(id = "album$i", title = "${words[(i * 3 + 1) % words.size]} album", thumbnail = null, artists = listOf(ArtistTiny(id = "artist$i", name = "Artist $i")), year = "${2001 + i}", isExplicit = i % 3 == 0, songCount = 8 + i)
internal fun artist(i: Int) = ArtistItem(id = "artist$i", title = "Artist $i", thumbnail = null, subscribers = "${i + 1}.5M subscribers", description = "An invented artist.", monthlyListeners = "${i}K monthly listeners")
internal fun list(i: Int) = PlaylistItem(id = "list$i", title = "${words[(i * 7 + 2) % words.size]} list", thumbnail = null, author = "Somebody", songCount = "${i * 11} songs")

private fun line(i: Int): LyricsEntry {
    val start = 1000L + i * 2500
    val parts = List(3 + i % 3) { words[(i * 2 + it * 3) % words.size].lowercase() }
    return LyricsEntry(time = start, text = parts.joinToString(" "), endTime = start + 2200, translatedText = if (i % 4 == 1) "translated line $i" else null,
        words = if (i % 5 == 4) null else parts.mapIndexed { n, w -> WordTimestamp(w, (start + n * 400) / 1000.0, (start + n * 400 + 380) / 1000.0) }, isBackground = i % 6 == 5)
}

// The defaults lyricsPreview and pageContent are composable lambdas of the other assembly: DotKt 96.
private fun settings(page: SettingsPageId?, name: String, frames: List<Int>, input: Gestures.() -> Unit) = Scene(name, frames, gestures(input)) { font, log ->
    Page(font) {
        SharedSettingsScreen(SharedSettingsHost(SettingsPlatform.DESKTOP, onClose = { log("close") }, availablePages = SettingsPageId.entries.toSet(), initialPage = page, singlePane = true, lyricsPreview = {}, pageContent = { _, _, _ -> },
            onPageChanged = { log("page $it") }, onSettingChanged = { effect, on -> log("changed $effect $on") }, onFloatSettingChanged = { effect, value -> log("changed $effect $value") }))
    }
}

val moreScenes = listOf(
    Scene("album", listOf(30, 70, 110, 150), gestures {
        drag(40, 200f, 650f, 200f, 350f)
        tap(120, 200f, 450f)
    }) { font, log ->
        val songs = List(18, ::song)
        Page(font) { CompositionLocalProvider(LocalPlaybackController provides remember { SilentPlayer(log) }) {
            AlbumContent(album = album(3), songs = songs, text = albumContentText(), onPlayAll = { log("all ${it.size}") }, onShuffle = { log("shuffle ${it.size}") }, onArtistClick = { log("artist $it") },
                onTrackClick = { song, all, i -> log("track ${song.id} ${all.size} $i") }, onTrackMenuClick = { log("menu ${it.id}") }, currentSongId = "song4", isPlaying = false,
                downloadedSongIds = setOf("song2", "song5"), description = "Eighteen invented songs. ".repeat(12), otherVersions = List(4, ::album))
        } }
    },
    Scene("artist", listOf(30, 70, 110, 170), gestures {
        drag(40, 200f, 650f, 200f, 250f)
        drag(80, 350f, 500f, 80f, 500f)
        drag(120, 200f, 650f, 200f, 250f)
    }) { font, log ->
        Page(font, dark = true) {
            ArtistScreen(artist = artist(4), artistId = "artist4", sections = linkedMapOf("Songs" to List(7, ::song), "Albums" to List(6, ::album), "Playlists" to List(5, ::list), "Fans might also like" to List(6, ::artist)),
                isLoading = false, errorMessage = null, onRefresh = {}, onItemClick = { section, item -> log("$section ${item.id}") }, onItemLongClick = {}, onBackClick = { log("back") },
                onPlayAllClick = { log("play") }, onShuffleClick = {}, onMixClick = {}, showSubscribe = true, onSubscribeClick = { log("subscribe") }, currentSongId = "song2")
        }
    },
    Scene("history", listOf(30, 70, 110, 150), gestures {
        drag(40, 200f, 650f, 200f, 350f)
        tap(120, 200f, 420f)
    }) { font, log ->
        val entries = List(40) { i ->
            HistoryEntryUi(id = "h$i", songId = "song$i", title = "${words[(i * 5) % words.size]} $i", artists = "Artist ${i % 4}, Artist ${i % 3 + 4}", album = if (i % 2 == 0) "Album $i" else null, thumbnailUrl = null,
                playedAt = 1_750_000_000_000L - i * 9_999_999L, remoteFeedbackToken = if (i % 5 == 0) "token" else null, playTimeMs = 30_000L + i * 7_000)
        }
        Page(font) {
            HistoryContent(entries = entries, displayedEntries = entries.filterAndSortHistory("", HistorySortMode.DATE_LISTENED, { it.title }, { it.artists }, { it.album }, { it.playedAt }, { it.playTimeMs }),
                query = "", sortMode = HistorySortMode.DATE_LISTENED, sortDirection = SortDirection.DESCENDING, onSortDirectionChange = { log("direction $it") }, selectedIds = setOf("h2"), isLoading = false, isDeleting = false, error = null,
                canDeleteRemote = true, onQueryChange = {}, onSortChange = { log("sort $it") }, onRefresh = {}, onPlay = { entry, all -> log("play ${entry.id} ${all.size}") }, onToggleSelection = { log("select $it") }, onSelectAll = {},
                onUpdate = { _, _, _, _ -> }, onDelete = { _, _ -> }, onDeleteSelected = { _, _ -> }, formatMonth = { "month ${it / 2_629_800_000L}" })
        }
    },
    *listOf(true, false).map { grid -> Scene(if (grid) "library-grid" else "library-list", listOf(30, 70, 110, 150), gestures {
        drag(40, 200f, 650f, 200f, 350f)
        tap(120, 120f, 450f)
    }) { font, log ->
        val items: List<YTItem> = List(6, ::list) + List(5, ::album) + List(4, ::artist)
        Page(font) {
            LibraryContent(text = libraryContentText(), items = items, autoPlaylists = emptyList(), hiddenItemKeys = emptySet(), isLoading = false, isGridView = grid, selectedFilter = null, manualOrder = "", topPadding = 0.dp,
                onFilterChange = { log("filter $it") }, onGridViewChange = { log("grid $it") }, onManualOrderChange = { log("order $it") }, onItemClick = { log("item ${it.id}") }, onPlaySongs = { songs, i -> log("songs ${songs.size} $i") },
                currentSongId = null, isPlaying = false, onAutoPlaylistClick = { log("auto $it") }, itemContainer = { _, _, _, _, content -> content() }, scrollState = rememberLazyGridState())
        }
    } }.toTypedArray(),
    Scene("library-songs", listOf(30, 70, 110, 150), gestures {
        drag(40, 200f, 650f, 200f, 350f)
        tap(120, 120f, 450f)
    }) { font, log ->
        Page(font) {
            LibraryContent(text = libraryContentText(), items = List(25, ::song), autoPlaylists = emptyList(), hiddenItemKeys = emptySet(), isLoading = false, isGridView = false, selectedFilter = LibraryFilter.TRACKS, manualOrder = "", topPadding = 0.dp,
                onFilterChange = { log("filter $it") }, onGridViewChange = { log("grid $it") }, onManualOrderChange = { log("order $it") }, onItemClick = { log("item ${it.id}") }, onPlaySongs = { songs, i -> log("songs ${songs.joinToString { it.id }} $i") },
                currentSongId = "song3", isPlaying = false, onAutoPlaylistClick = {}, itemContainer = { _, _, _, _, content -> content() }, scrollState = rememberLazyGridState())
        }
    },
    Scene("home", listOf(30, 70, 110, 160, 200), gestures {
        drag(40, 200f, 650f, 200f, 300f)
        drag(80, 350f, 400f, 80f, 400f)
        drag(120, 200f, 650f, 200f, 200f)
        tap(180, 100f, 450f)
    }) { font, log ->
        val state = HomeViewModel.HomeUiState(quickPicks = List(12, ::song), keepListening = List(6) { song(it + 20) }, forgottenFavorites = List(8) { song(it + 40) }, newReleases = List(6, ::album), communityPlaylist = List(5, ::list),
            speedDialItems = List(5) { song(it + 60) } + List(4, ::artist), data = listOf(HomeSection("Mixed for you", List(6, ::list), subtitle = "Invented"), HomeSection("Charts", List(9) { song(it + 80) }, isListStyle = true, isMultiRow = true, numItemsPerColumn = 4)))
        val current = remember { mutableStateOf<String?>("song21") }
        val playing = remember { mutableStateOf(false) }
        Page(font) { CompositionLocalProvider(LocalPlaybackController provides remember { SilentPlayer(log) }) { HomeContent(uiState = state, text = homeContentText(), onItemClick = { log("item ${it.id}") }, onItemLongClick = { log("long ${it.id}") }, currentSongId = current, isPlaying = playing) } }
    },
    Scene("lyrics", listOf(150, 210, 260), gestures {
        tap(100, 200f, 420f)
        drag(160, 200f, 600f, 200f, 300f)
        tap(230, 200f, 300f)
    }) { font, log ->
        var position by remember { mutableStateOf(6200L) }
        Page(font, dark = true) {
            LyricsView(noLyricsText = "None", autoScrollText = "Follow", lyricsProvidedBy = { "From $it" }, lyrics = List(24, ::line), songwriters = listOf("Somebody"), lyricsWrittenBy = { "By ${it.joinToString()}" }, provider = "Test",
                currentPosition = position, onSeek = { to, source -> log("seek $to $source"); position = to }, modifier = Modifier.fillMaxSize(), textColor = Color.White)
        }
    },
    settings(null, "settings", listOf(30, 70, 110)) { drag(40, 200f, 650f, 200f, 300f); tap(80, 200f, 300f) },
    settings(SettingsPageId.APPEARANCE, "settings-appearance", listOf(30, 60, 100, 140)) { tap(40, 370f, 300f); drag(70, 200f, 650f, 200f, 250f); tap(110, 370f, 400f) },
    settings(SettingsPageId.PLAYER, "settings-player", listOf(30, 60, 100, 140)) { tap(40, 370f, 300f); drag(70, 200f, 650f, 200f, 250f); tap(110, 370f, 400f) },
    settings(SettingsPageId.LYRICS, "settings-lyrics", listOf(30, 60, 100, 140)) { tap(40, 370f, 500f); drag(70, 200f, 650f, 200f, 250f); tap(110, 370f, 400f) },
    settings(SettingsPageId.LYRICS_ROMANIZATION, "settings-romanization", listOf(30, 60, 100, 140)) { tap(40, 370f, 300f); drag(70, 200f, 650f, 200f, 250f); tap(110, 370f, 400f) },
    Scene("equalizer", listOf(30, 60, 100, 150), gestures {
        tap(40, 370f, 120f)
        drag(70, 200f, 300f, 200f, 230f)
        drag(110, 200f, 650f, 200f, 300f)
    }) { font, _ -> Page(font) { MetroEqScreen() } },
    Scene("mini-player", listOf(20, 60, 110), gestures {
        tap(30, 330f, 40f)
        drag(70, 300f, 40f, 60f, 40f)
    }) { font, log ->
        var on by remember { mutableStateOf(false) }
        Page(font) {
            Column(Modifier.fillMaxSize()) {
                MiniPlayer(song(5), on, false, { 61_000L }, 246_000L, { log("toggle"); on = !on }, { log("next") }, { log("previous") }, { log("expand") }, modifier = Modifier.fillMaxWidth().height(80.dp), isLiked = true, onLike = { log("like") })
                MiniPlayer(song(6), true, true, { 1_000L }, 283_000L, { log("toggle") }, { log("next") }, { log("previous") }, { log("expand") }, modifier = Modifier.fillMaxWidth().height(80.dp), error = "No network")
            }
        }
    },
    Scene("listen-together", listOf(30, 70, 110), gestures {
        drag(40, 200f, 650f, 200f, 350f)
        tap(80, 200f, 300f)
    }) { font, log -> Page(font) { ListenTogetherScreen(null, { log("back") }, { log("settings") }, { label, text -> log("$label $text") }) } },
    Scene("podcast", listOf(30, 70, 120), gestures {
        drag(40, 200f, 650f, 200f, 350f)
        tap(90, 200f, 420f)
    }) { font, log ->
        val page = PodcastPage(PodcastItem("pod", "Invented podcast", null, author = "Somebody", episodeCount = "12 episodes"),
            List(12) { EpisodeItem("e$it", "Episode $it", null, author = ArtistTiny("artist1", "Somebody"), publishDateText = "$it days ago", duration = 1200L + it * 311, description = "About ${words[it]}. ".repeat(6), saved = it % 3 == 0, playbackProgressPercent = it * 9, markedPlayed = it == 4) },
            description = "Twelve invented episodes. ".repeat(8))
        Page(font) {
            PodcastContent(page, false, false, null, { log("back") }, {}, { log("play") }, { log("save") }, { log("menu") }, { log("episode ${it.id}") }, {}, { e, on -> log("played ${e.id} $on") }, {}, {}, null, {}, currentEpisodeId = "e2")
        }
    },
    Scene("statistics-detail", listOf(30, 70, 110), gestures {
        drag(40, 200f, 650f, 200f, 350f)
        tap(90, 200f, 420f)
    }) { font, log ->
        Page(font) {
            StatisticsDetailScreen(StatisticsDetail.TRACKS, List(30) { StatisticsItem("s$it", "${words[it % words.size]} $it", "${(30 - it) * 3} plays", null) }, { log("back") }, { log("play $it") }, onItemClick = { log("item ${it.id}") })
        }
    },
)
