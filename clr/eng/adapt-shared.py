#!/usr/bin/env python3
"""Writes changed copies of files of Metrolist's shared module to artifacts/adapted/Shared/, and Adapted.targets, which puts them in the originals'
place. Each change names its reason: a bug of DotKt (the number in tests/retest/README.md of BierDav/dotkt, branch clr/retest-0.9.41) or a
difference of .NET. It fails when the text it replaces is gone."""
import os, sys
from pathlib import Path
CLR = Path(__file__).resolve().parent.parent; os.chdir(CLR)
SRC = "../shared/src/"; COMMON = SRC + "commonMain/kotlin/com/metrolist/shared/"
CHANGES = {
    # Not a bug: String.hashCode() is another number in every .NET process, and these are stored or pick a shape. The app needs this on .NET.
    COMMON + "repository/LyricsRepository.kt": [
        ('translationLines.joinToString("\\n").hashCode()', 'translationLines.joinToString("\\n").stableHash()'),
        ("Settings.shared.lyricsAiSystemPrompt\n                .hashCode()", "Settings.shared.lyricsAiSystemPrompt\n                .stableHash()"),
        ("\nimport com.metrolist.shared.utils.", "\nimport com.metrolist.shared.utils.stableHash\nimport com.metrolist.shared.utils.", None)],
    COMMON + "ui/utils/ShapeUtils.kt": [("seed.hashCode()", "com.metrolist.shared.utils.StableHash.of(seed)")],
    # DotKt 17: a function reference converted to FlowCollector across assemblies.
    COMMON + "youtube/playback/DefaultStreamResolver.kt": [
        ("flow.collect(::invalidateNetworkScope)", "flow.collect { invalidateNetworkScope(it) }")],
    # DotKt 88: onDispose takes a crossinline callback. Keep the suspend lambda outside it.
    COMMON + "ui/components/lyrics/LyricsEditorScreen.kt": [
        ("""            scope.launch {
                autosave.flush()
                scope.cancel()
            }""", "            scope.finishAutosave(autosave)"),
        ("    fun syncInput() {", """    fun CoroutineScope.finishAutosave(pending: LyricsEditorAutosave) {
        launch {
            pending.flush()
            this@finishAutosave.cancel()
        }
    }

    fun syncInput() {""")],
    # DotKt 89: a bound function reference in the argument of the crossinline onDispose. DotKt 90: a value that the local function RenderRoute
    # captured, in the same place.
    COMMON + "ui/mobile/MobileApp.kt": [("""                            entry?.let(detailStates::attach)
                            onDispose { entry?.let(detailStates::detach) }""", """                            val states = detailStates
                            entry?.let(states::attach)
                            onDispose { entry?.let { states.detach(it) } }""")],
    # DotKt 91: rememberSerializable has overloads with a vararg, in another assembly.
    COMMON + "ui/navigation/NavigationState.kt": [
        ("import androidx.compose.runtime.saveable.rememberSerializable", "import com.metrolist.shared.utils.rememberSerializable")],
    # DotKt 91: so has produceState, for five keys and more.
    COMMON + "ui/player/PlayerProgressSlider.kt": [
        ("import androidx.compose.runtime.produceState\n", "import com.metrolist.shared.utils.produceKeyedState\n"),
        ("        produceState(\n", "        produceKeyedState(\n"), ("return@produceState", "return@produceKeyedState")],
    COMMON + "ui/player/PlayerTrackPresentation.kt": [
        ("import androidx.compose.runtime.produceState\n", "import com.metrolist.shared.utils.produceKeyedState\n"),
        ("by produceState(", "by produceKeyedState(")],
    # DotKt 55: a reference to an ordinary function as a suspend function. It throws when it is called; with an extension function it doesn't build (55c).
    COMMON + "viewmodels/HomeViewModel.kt": [
        (".map(InnerTube.SessionSnapshot::homeSessionIdentity)", ".map { it.homeSessionIdentity() }")],
    COMMON + "state/SongLikeState.kt": [
        ("SongLikeSnapshotWriter(scope, ::persistSnapshot)", "SongLikeSnapshotWriter(scope) { persistSnapshot(it) }"),
        ("combine(likedSongs, remotePreview, ::toLikedSongsDisplay)", "combine(likedSongs, remotePreview) { songs, preview -> toLikedSongsDisplay(songs, preview) }")],
    # DotKt 93: the argument of the crossinline onDispose reads a property that returns T of a generic class of another assembly.
    COMMON + "ui/screens/LibraryContent.kt": [("""        onDispose {
            val pending = pendingOrderState.value
            if (pending != savedManualOrder) saveManualOrder(pending)
        }
""", """        val saveOrder: () -> Unit = {
            val pending = pendingOrderState.value
            if (pending != savedManualOrder) saveManualOrder(pending)
        }
        onDispose { saveOrder() }
""")],
    COMMON + "remoteapi/RemoteApiHost.kt": [
        ("            if (RemoteApiStatus.state.value is RemoteApiState.Running) RemoteApiStatus.update(RemoteApiState.Stopped)\n",
         "            RemoteApiStatus.stopIfRunning()\n"),
        ("""    internal fun update(state: RemoteApiState) {
        _state.value = state
    }
""", """    internal fun update(state: RemoteApiState) {
        _state.value = state
    }

    internal fun stopIfRunning() {
        if (state.value is RemoteApiState.Running) update(RemoteApiState.Stopped)
    }
""")],
    # DotKt 94: several unused parameters of a suspend lambda, with different types.
    COMMON + "scrobble/ScrobbleManager.kt": [("{ _, _, _, _, _ -> currentAccounts()", "{ a, b, c, d, e -> currentAccounts()")],
    COMMON + "playback/YouTubePlaybackReporter.kt": [("{ _, _, _ -> Unit }.collect", "{ a, b, c -> Unit }.collect")],
    COMMON + "db/HistoryStats.kt": [("    ) { _, _, _ ->\n", "    ) { a, b, c ->\n")],
    # DotKt 95: a reference to a member of a private nested class.
    COMMON + "api/lyrics/MusicVideoLyricsRetimer.kt": [
        ("matches.filter(MatchedPair::isAnchor)", "matches.filter { it.isAnchor }"), (".groupBy(MatchedPair::audioStartMs)", ".groupBy { it.audioStartMs }")],
    # DotKt 20: a suspend lambda in the arguments of this(...) or of a superclass constructor.
    COMMON + "viewmodels/PlaylistPageLoader.kt": [
        ("""        { repository.getPlaylistPages(playlistId, applyContentFilters = false).first() },
        { repository.continuePlaylistPage(it, applyContentFilters = false) },
""", """        firstPageOf(repository, playlistId),
        nextPageOf(repository),
"""),
        ("internal class PlaylistPageLoader(", """private fun firstPageOf(repository: YouTubeRepository, playlistId: String): suspend () -> PlaylistPage =
    { repository.getPlaylistPages(playlistId, applyContentFilters = false).first() }

private fun nextPageOf(repository: YouTubeRepository): suspend (PlaylistPage) -> PlaylistPage =
    { repository.continuePlaylistPage(it, applyContentFilters = false) }

internal class PlaylistPageLoader(""")],
    COMMON + "db/DatabaseDowngradeException.kt": [
        ("IllegalStateException(runBlocking { getString(Res.string.database_downgrade) })", "IllegalStateException(downgradeText())"),
        ("class DatabaseDowngradeException(", """private fun downgradeText(): String = runBlocking { getString(Res.string.database_downgrade) }

class DatabaseDowngradeException(""")],
    # DotKt 22: the initializer of an object calls a function that reads the object itself.
    COMMON + "settings/AiSlopBlocklist.kt": [
        ("    private val channelIdPattern = Regex(\"UC[A-Za-z0-9_-]{20,24}\")\n\n", ""),
        ("object AiSlopBlocklist {", "private val channelIdPattern = Regex(\"UC[A-Za-z0-9_-]{20,24}\")\n\nobject AiSlopBlocklist {")],
    COMMON + "api/musicvideo/MusicVideoMatcher.kt": [
        ('    private val NON_WORD_PATTERN = Regex("[^\\\\p{L}\\\\p{M}\\\\p{N}]+")\n\n', ""),
        ("object MusicVideoMatcher {", 'private val NON_WORD_PATTERN = Regex("[^\\\\p{L}\\\\p{M}\\\\p{N}]+")\n\nobject MusicVideoMatcher {')],
    # DotKt 11, by design: a Boolean's text is True or False. These are stored, or compared with the text of another device.
    COMMON + "settings/Settings.kt": [
        ('{ "${it.id}:${it.visible}" }', '{ "${it.id}:${it.visible.kotlinText()}" }'),
        ("settings.getBooleanOrNull(key)?.toString()", "settings.getBooleanOrNull(key)?.kotlinText()"),
        ("legacyBoolean(value)?.toString()", "legacyBoolean(value)?.kotlinText()"),
        ("\nimport com.metrolist.shared.", "\nimport com.metrolist.shared.utils.kotlinText\nimport com.metrolist.shared.", None)],
    COMMON + "ui/settings/LyricsSettingsRegistration.kt": [
        ('"$name:$selected"', '"$name:${selected.kotlinText()}"'),
        ("\nimport com.metrolist.shared.", "\nimport com.metrolist.shared.utils.kotlinText\nimport com.metrolist.shared.", None)],
    COMMON + "deviceconnect/DeviceConnectManager.kt": [
        ('"$PROOF_IDENTITY|$fingerprint|$anonymous|$resolved|$hasPair"', '"$PROOF_IDENTITY|$fingerprint|${anonymous.kotlinText()}|${resolved.kotlinText()}|${hasPair.kotlinText()}"'),
        ("\nimport com.metrolist.shared.", "\nimport com.metrolist.shared.utils.kotlinText\nimport com.metrolist.shared.", None)],
    COMMON + "api/lyrics/MlxBuilder.kt": [('"ignore_retiming=$ignoreRetiming"', '"ignore_retiming=${if (ignoreRetiming) "true" else "false"}"')],
    # DotKt 11: and a whole number's text has no ".0".
    COMMON + "ui/equalizer/MetroEqScreen.kt": [
        ("band.gain.toString()", "band.gain.kotlinText()", 0), ("item.gain.toString()", "item.gain.kotlinText()"), ("preamp.toString()", "preamp.kotlinText()"),
        ("(round(band.q * 100) / 100).toString()", "(round(band.q * 100) / 100).kotlinText()"), ("(round(qValue * 100) / 100).toString()", "(round(qValue * 100) / 100).kotlinText()"),
        ("\nimport com.metrolist.shared.", "\nimport com.metrolist.shared.utils.kotlinText\nimport com.metrolist.shared.", None)],
    # DotKt 67: a local function in a `for` loop.
    COMMON + "equalizer/EqualizerProfiles.kt": [("        fun after(key: String) =\n            tokens", "        val after = { key: String ->\n            tokens"),
        ("?.let { tokens.getOrNull(it + 1)?.toDoubleOrNull() }\n", "?.let { tokens.getOrNull(it + 1)?.toDoubleOrNull() }\n        }\n")],
    COMMON + "ui/components/ArtworkTextureBlur.kt": [("        fun channel(index: Int): Int = if (alpha == 0) 0 else (channels[index][i] * 255f / channels[0][i]).roundToInt().coerceIn(0, 255)",
        "        val channel = { index: Int -> if (alpha == 0) 0 else (channels[index][i] * 255f / channels[0][i]).roundToInt().coerceIn(0, 255) }")],
}
# DotKt 88 also affects LaunchedEffect inside the crossinline itemContent argument.
for source in ("player/QueueScreen", "screens/StatisticsScreen", "components/lyrics/LyricsView"):
    CHANGES[COMMON + "ui/" + source + ".kt"] = [
        ("import androidx.compose.foundation.lazy.itemsIndexed", "import com.metrolist.shared.utils.itemsIndexed")]
ADDED = {"LazyItems.kt": """package com.metrolist.shared.utils

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable

// DotKt 88. Use the same keys, content types and indices without inlining the composable.
internal fun <T> LazyListScope.itemsIndexed(
    items: List<T>,
    key: (Int, T) -> Any,
    contentType: (Int, T) -> Any? = { _, _ -> null },
    itemContent: @Composable LazyItemScope.(Int, T) -> Unit,
) {
    items(
        count = items.size,
        key = { index -> key(index, items[index]) },
        contentType = { index -> contentType(index, items[index]) },
    ) { index -> itemContent(index, items[index]) }
}
""", "ProduceKeyedState.kt": """package com.metrolist.shared.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProduceStateScope
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState

// DotKt 91. The producer starts again when a key changes, because two lists are equal when their elements are.
@Composable
internal fun <T> produceKeyedState(
    initialValue: T,
    vararg keys: Any?,
    producer: suspend ProduceStateScope<T>.() -> Unit,
): State<T> = produceState(initialValue, keys.toList(), producer)
""", "RememberSerializable.kt": """package com.metrolist.shared.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.savedstate.SavedState
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.KSerializer

// DotKt 91. Saves and restores the same way as Compose's function of this name.
@Composable
internal fun <T : Any> rememberSerializable(
    vararg inputs: Any?,
    serializer: KSerializer<T>,
    init: () -> T,
): T =
    rememberSaveable(
        *inputs,
        saver =
            Saver<T, SavedState>(
                save = { encodeToSavedState(serializer, it) },
                restore = { decodeFromSavedState(serializer, it) },
            ),
        init = init,
    )
""", "KotlinText.kt": '''package com.metrolist.shared.utils

internal fun Boolean.kotlinText(): String = if (this) "true" else "false"

internal fun Double.kotlinText(): String = toString().let { text -> if (text.all { it.isDigit() || it == '-' }) "$text.0" else text }

internal fun Float.kotlinText(): String = toString().let { text -> if (text.all { it.isDigit() || it == '-' }) "$text.0" else text }
''', "StableHash.kt": '''package com.metrolist.shared.utils

/** The number that String.hashCode() gives on the JVM and on iOS. */
internal fun String.stableHash(): Int = fold(0) { hash, char -> 31 * hash + char.code }

internal object StableHash {
    fun of(text: String): Int = text.stableHash()
}
'''}
def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    if not path.exists() or path.read_text() != text: path.write_text(text)
out = Path("artifacts/adapted/Shared"); items = {"DotKtCommon": [], "KotlinCompile": []}
for source, changes in CHANGES.items():
    text = Path(source).read_text()
    for old, new, *count in changes:
        n = text.count(old); wanted = (count or [1])[0]   # 0: every one, None: the first
        assert n == wanted if wanted else n, f"{source}: {old!r} is there {n} times"
        text = text.replace(old, new, 1 if wanted is None else -1)
    target = out / source.removeprefix(SRC); write(target, text)
    items["DotKtCommon" if "/commonMain/" in source else "KotlinCompile"].append((source, target))
for name, text in ADDED.items(): write(out / name, text); items["DotKtCommon"].append((None, out / name))
def group(kind):
    lines = "".join((f'    <{kind} Remove="$(ClrRoot){s}" />\n' if s else "") + f'    <{kind} Include="$(ClrRoot){t}" />\n' for s, t in items[kind])
    return f"<Project>\n  <!-- Written by eng/adapt-shared.py. -->\n  <ItemGroup>\n{lines}  </ItemGroup>\n</Project>\n"
write(out / "Common.targets", group("DotKtCommon")); write(out / "Platform.targets", group("KotlinCompile"))
print(len(CHANGES), "changed files,", len(ADDED), "added")
