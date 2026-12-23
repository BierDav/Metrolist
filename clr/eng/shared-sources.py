#!/usr/bin/env python3
"""Select the pure functions that share a file with a database or network client on both targets."""
from pathlib import Path
src = Path("../shared/src/commonMain/kotlin/com/metrolist/shared")
out = Path("artifacts/generated/Shared")
out.mkdir(parents=True, exist_ok=True)

def write(file, text):
    target = out / (file + ".kt")
    if not target.exists() or target.read_text() != text:
        target.write_text(text)

def part(text, start, end=None):
    i = text.index(start)
    return text[i:text.index(end, i) if end else None]

repository = (src / "api/YouTubeRepository.kt").read_text()
write("RepositoryFunctions", """package com.metrolist.shared.api
import com.metrolist.shared.model.*
import kotlinx.serialization.json.*
""" + part(repository, "internal val repositoryJson =", "internal var responseDecodeDispatcher") +
      part(repository, "fun Map<String, List<YTItem>>.playlistSongs()", "class YouTubeRepository(") +
      part(repository, "internal fun PlaylistItem.isUserPlaylist()", "internal fun JsonObject.isYouTubeLoggedOut()"))

manager = (src / "playlistimport/PlaylistImportManager.kt").read_text()
write("PlaylistImportManager", """package com.metrolist.shared.playlistimport
import com.metrolist.shared.model.SongItem
import kotlin.math.abs
""" + part(manager, "private fun uriScheme", "class PlaylistImportManager(") +
      "class PlaylistImportManager {\n" + part(manager, "    data class CsvTrack(", "private fun SongItem.toEntity()"))

importer = (src / "playlistimport/UnifiedPlaylistImporter.kt").read_text()
write("ImportTypes", "package com.metrolist.shared.playlistimport\n" +
      part(importer, "enum class ImportErrorKey", "object UnifiedPlaylistImporter") + part(importer, "class ImportException("))
kugou = (src / "api/lyrics/KuGouLyricsProvider.kt").read_text()
write("LrcConversion", kugou[:kugou.index("import io.ktor")] + part(kugou, "data class Keyword("))

artwork = (src / "api/artwork/AnimatedArtworkService.kt").read_text()
write("ArtworkUrls", """package com.metrolist.shared.api.artwork
import io.ktor.http.URLBuilder
import io.ktor.http.takeFrom
""" + part(artwork, "internal fun isTrustedAnimatedArtworkUrl", "data class AnimatedCoverResult"))
ai = (src / "api/YouTubeAiLabel.kt").read_text()
write("AiLabel", ai[:ai.index("import com.metrolist.shared.network")] + "import kotlinx.serialization.json.*\n" +
      part(ai, "internal fun JsonObject.aiMusicLabel"))
better = (src / "api/lyrics/BetterLyricsProvider.kt").read_text()
write("Ttml", better[:better.index("import io.ktor")] +
      part(better, "private const val TTML_PARAMETER_NS", "@Serializable\nprivate data class UnisonResponse"))
limusic = (src / "api/lyrics/LimusicLyricsProvider.kt").read_text()
write("Limusic", limusic[:limusic.index("import io.ktor")] +
      part(limusic, "import kotlinx.serialization.SerialName", "internal class LimusicLyricsProvider") +
      part(limusic, "private val videoIdPattern"))
# Same generator as GenerateOpusTestFixture in shared/build.gradle.kts.
import base64
opus = Path("../shared/src/desktopTest/resources/ffmpeg/opus-251.webm").read_bytes()
write("OpusTestFixture", """package com.metrolist.shared.playback.opus
import kotlin.io.encoding.Base64
internal fun opusWebmFixture(): ByteArray = Base64.decode("%s")
""" % base64.b64encode(opus).decode())

audio = (src / "storage/AudioStorage.kt").read_text()
write("DownloadState", """package com.metrolist.shared.storage
import kotlinx.serialization.Serializable
""" + part(audio, "internal fun recoverInterruptedAudioDownload", "internal fun isTrustedAudioDownloadUrl") +
      part(audio, "@Serializable\ninternal enum class AudioDownloadState", "internal const val MAX_AUDIO_DOWNLOAD_REDIRECTS"))

# The desktop fixtures use a JVM class loader. Read the same files on both targets.
desktop = Path("../shared/src/desktopTest/kotlin/com/metrolist/shared/api")
generated = Path("artifacts/generated/SharedTests")
generated.mkdir(parents=True, exist_ok=True)
unavailable = (desktop / "UnavailablePlaylistTest.kt").read_text()
headers = (desktop / "PlaylistHeaderTest.kt").read_text()
# Leave the repository integration test for the repository suite. Keep all pure header tests.
headers = """package com.metrolist.shared.api
import com.metrolist.innertubex.models.response.BrowseResponse
import com.metrolist.shared.model.PlaylistItem
import kotlinx.serialization.json.*
import kotlin.test.*

class RecordedHeaderTest {
    @Test
    """ + part(headers, "fun publicUserPlaylistKeepsFacepileAndAllStatistics")
for name, text, file in [("UnavailablePlaylistTest", unavailable, "$name"), ("RecordedHeaderTest", headers, "playlist-header-$name.json")]:
    read = f'checkNotNull(javaClass.getResourceAsStream("/youtube/{file}")).bufferedReader().use {{ it.readText() }}'
    assert text.count(read) == 1
    target = generated / (name + ".kt")
    text = text.replace(read, f'fixtureText("{file}")')
    if not target.exists() or target.read_text() != text:
        target.write_text(text)
