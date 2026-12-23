package apppages

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import com.metrolist.shared.crash.CrashReport
import com.metrolist.shared.crash.CrashStore
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.ArtistEntity
import com.metrolist.shared.db.entities.Event
import com.metrolist.shared.db.entities.SongArtistMap
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.model.BrowsePageData
import com.metrolist.shared.model.HistoryEntryUi
import com.metrolist.shared.model.HomeSection
import com.metrolist.shared.playback.SleepTimerState
import com.metrolist.shared.playlistimport.CsvPlaylist
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.PlaylistChoice
import com.metrolist.shared.ui.components.PlaylistChooserContent
import com.metrolist.shared.ui.components.SleepTimerDialog
import com.metrolist.shared.ui.components.lyrics.LyricsEditorScreen
import com.metrolist.shared.ui.components.lyrics.LyricsShareDialog
import com.metrolist.shared.ui.crash.CrashLogsScreen
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.CsvColumnMappingDialog
import com.metrolist.shared.ui.menu.MediaMenuModel
import com.metrolist.shared.ui.menu.MediaMenuSheet
import com.metrolist.shared.ui.onboarding.OnboardingContent
import com.metrolist.shared.ui.onboarding.OnboardingPage
import com.metrolist.shared.ui.onboarding.OnboardingPageContent
import com.metrolist.shared.ui.screens.AboutScreen
import com.metrolist.shared.ui.screens.BrowseContent
import com.metrolist.shared.ui.screens.EditHistoryDialog
import com.metrolist.shared.ui.screens.StoredPlaylistContent
import com.metrolist.shared.ui.settings.BackupRestorePage
import com.metrolist.shared.ui.wrapped.WrappedScreen
import kotlinx.datetime.LocalDateTime
import org.koin.mp.KoinPlatform

/** Forty invented songs of eight artists, and 300 plays in the first months of 2026. */
suspend fun fillDatabase() {
    val dao = KoinPlatform.getKoin().get<MusicDatabase>().dao()
    val day = LocalDateTime(2026, 1, 1, 8, 0)
    dao.upsertArtistEntities(List(8) { ArtistEntity(id = "artist$it", name = "Artist $it", lastUpdateTime = day) })
    dao.upsertSongEntities(List(40) { SongEntity(id = "song$it", title = "${words[it % words.size]} $it", duration = 60 + it * 7, year = 1990 + it % 30, liked = it % 4 == 0, likedDate = if (it % 4 == 0) day else null, inLibrary = day, totalPlayTime = it * 60_000L) })
    dao.upsertSongArtists(List(40) { SongArtistMap("song$it", "artist${it % 8}", 0) })
    for (i in 0 until 300) dao.insert(Event(songId = "song${i * i % 40}", timestamp = LocalDateTime(2026, 1 + i % 6, 1 + i % 28, i % 24, i % 60), playTime = 60_000L + i * 500, utcOffsetMinutes = 0))
}

private object Crashes : CrashStore {
    override fun save(report: CrashReport) = Unit
    override fun list() = List(5) { CrashReport(1_770_000_000_000L + it * 86_400_000L, "14.2.$it", "Test", "java.lang.IllegalStateException: invented $it\n\tat a.b.c(D.kt:$it)", "crash$it") }
    override fun clear() = Unit
}

val dataScenes = listOf(
    Scene("wrapped", listOf(60, 130, 200, 270, 340), gestures {
        drag(80, 200f, 600f, 200f, 100f)
        drag(150, 200f, 600f, 200f, 100f)
        drag(220, 200f, 600f, 200f, 100f)
        drag(290, 200f, 600f, 200f, 100f)
    }) { font, log ->
        Page(font) { WrappedScreen(remember { KoinPlatform.getKoin().get<MusicDatabase>() }, remember { SilentPlayer(log) }, { log("back") }, { true }, "Export") }
    },
    Scene("lyrics-editor", listOf(40, 70, 110, 150), gestures {
        tap(50, 200f, 300f)
        drag(80, 200f, 600f, 200f, 350f)
        tap(120, 200f, 200f)
    }) { font, log ->
        Page(font) { LyricsEditorScreen("song1", "Birch 1", "[00:01.00]first line\n[00:03.50]second line\n[00:06.25]third line\n\nplain line\n[01:02.03]last line", { log("changed") }, { log("dismiss") }) }
    },
    Scene("sleep-timer", listOf(40, 80, 120), gestures {
        tap(50, 200f, 330f)
        drag(90, 120f, 380f, 300f, 380f)
    }) { font, log ->
        Page(font) {
            SleepTimerDialog(SleepTimerState(), { log("dismiss") }, { ms, fade, finish -> log("start $ms $fade $finish") }, { log("after song $it") }, { log("after list $it") }, { log("cancel") })
        }
    },
    Scene("sleep-timer-on", listOf(40), gestures {}) { font, log ->
        Page(font) { SleepTimerDialog(SleepTimerState(isActive = true, remainingMs = 754_000, totalDurationMs = 1_800_000, fadeOut = true), {}, { _, _, _ -> }, {}, {}, { log("cancel") }) }
    },
    Scene("media-menu", listOf(60, 110), gestures { tap(70, 200f, 600f) }) { font, log ->
        fun action(name: String, on: Boolean = true) = PlayerMenuAction(MetrolistIcons.Rounded.PlayArrow, name, enabled = on) { log(name) }
        Page(font) {
            MediaMenuSheet(MediaMenuModel("Birch 1", "Artist 1 • 2026", null, isExplicit = true, primaryActions = listOf(action("Play"), action("Next"), action("Share")),
                actionGroups = listOf(listOf(action("One"), action("Two", false)), listOf(action("Three"), action("Four"), action("Five")))), { log("dismiss") })
        }
    },
    Scene("about", listOf(30, 80, 130), gestures { drag(40, 200f, 650f, 200f, 250f); drag(90, 200f, 650f, 200f, 250f) }) { font, _ ->
        Page(font) { AboutScreen(ColorPainter(Color.Red), appName = "Test", version = "1.2.3", architecture = "TEST", isDebug = false) }
    },
    Scene("stored-playlist", listOf(30, 80, 120), gestures { drag(40, 200f, 650f, 200f, 300f); tap(90, 200f, 450f) }) { font, log ->
        Page(font) {
            StoredPlaylistContent("liked", "Liked", "25 songs", MetrolistIcons.Rounded.PlayArrow, List(25, ::song), { Text("Empty") }, rememberLazyListState(), onCollectionMenu = { log("menu ${it.size}") }, onTrackMenu = { log("track ${it.id}") }, onDownload = { log("download ${it.size}") }, onAddToPlaylist = { log("add ${it.size}") })
        }
    },
    Scene("browse", listOf(30, 80, 120), gestures { drag(40, 200f, 650f, 200f, 300f); tap(90, 200f, 450f) }) { font, log ->
        val page = BrowsePageData("Invented", listOf(HomeSection("Songs", List(8, ::song), isListStyle = true), HomeSection("Lists", List(6, ::list)), HomeSection("Albums", List(5, ::album))))
        Page(font) { BrowseContent(page, false, false, { log("back") }, { item, songs -> log("item ${item.id} ${songs.size}") }, null, { log("more") }) }
    },
    Scene("playlist-chooser", listOf(30, 60), gestures { tap(40, 200f, 300f) }) { font, log ->
        Page(font) { PlaylistChooserContent(List(12) { PlaylistChoice("p$it", "${words[it]} list", null, it * 3, "Somebody") }, setOf("p2"), { log("dismiss") }, { log("choose $it") }, setOf("p1", "p4"), emptySet(), { log("add") }, Modifier.fillMaxSize()) }
    },
    Scene("edit-history", listOf(40), gestures {}) { font, log ->
        Page(font) { EditHistoryDialog(HistoryEntryUi("h", "song1", "Birch 1", "Artist 1", "Album", null, 1_750_000_000_000L, null), { log("dismiss") }, { a, b, c -> log("save $a $b $c") }) }
    },
    Scene("csv", listOf(40, 80), gestures { tap(50, 200f, 330f) }) { font, log ->
        Page(font) { CsvColumnMappingDialog(CsvPlaylist(listOf(listOf("Track", "Artist", "Album", "URL")) + List(6) { listOf("Title $it", "Artist $it", "Album $it", "https://example.org/$it") }), { log("dismiss") }, { log("$it") }) }
    },
    Scene("backup", listOf(30, 60), gestures { tap(40, 200f, 300f) }) { font, log -> Page(font) { BackupRestorePage({ log("export") }, { log("import") }) } },
    Scene("crash-logs", listOf(30, 60), gestures { tap(40, 200f, 200f) }) { font, log -> Page(font) { CrashLogsScreen(Crashes, { log("close") }, { log("share ${it.length}") }) } },
    Scene("onboarding", listOf(30, 70), gestures { tap(40, 210f, 700f) }) { font, log ->
        Page(font) {
            OnboardingContent(OnboardingPageContent(OnboardingPage.PLAYBACK, "Playback", "An invented description that is long enough for two lines of text.", MetrolistIcons.Rounded.PlayArrow, 3, 7, "Next", "Skip", false, null, "Back", { log("next") }, { log("skip") }, { log("back") }),
                welcomeContent = { Text("Welcome", it) }, featureContent = { Text("Feature $it") })
        }
    },
    Scene("lyrics-share", listOf(60, 100), gestures { tap(70, 200f, 600f) }) { font, log ->
        Page(font) { LyricsShareDialog("first line\nsecond line\nthird line", "song1", "Birch 1", "Artist 1", null, "Export", onExport = { log("export ${it.width}x${it.height}"); true }, onShareText = { log("share $it") }, onDismiss = { log("dismiss") }) }
    },
)
