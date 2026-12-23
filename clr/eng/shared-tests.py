#!/usr/bin/env python3
"""Lists the tests of Metrolist's shared module that run on .NET and writes their runner: artifacts/generated/SharedModuleTests/Runner.kt and
Tests.targets. tests/SharedTests/java/ has the few classes that desktopTest takes from Java. A test file gets a copy when it needs a change."""
import os, re, subprocess, sys
from pathlib import Path
CLR = Path(__file__).resolve().parent.parent; os.chdir(CLR)
SRC = Path("../shared/src"); PKG = "kotlin/com/metrolist/shared/"
# From desktopTest: what needs no more of Java than that. Left out: cast, JmDNS, FFmpeg, key stores, Linux's secret service, the JVM Spotify client,
# and tests of jvmSharedMain (reading a backup or a playlist from an InputStream).
DESKTOP = """api/GreyedAlbumTest api/PlaylistHeaderTest api/UnavailablePlaylistTest api/PlaylistCopyImportTest api/lyrics/MlxLyricsTest
backup/BackupDatabaseValidationTest backup/LegacyBackupConversionTest backup/LegacyBackupDataMigrationTest
db/DatabaseTransactionTest db/DesktopDatabaseMigrationTest db/ExplicitnessMigrationTest db/HistoryIndexMigrationTest db/HistorySchemaMigrationTest
db/ImportTrackMatchMigrationTest db/LegacyLyricsProtectionTest db/LegacyUserLyricsRecoveryTest db/PlaylistLibraryIndexMigrationTest
db/PlaylistMembershipRepairTest db/PlaylistMigrationTest db/SongMetadataMigrationTest db/SpeedDialVideoTypeMigrationTest
deviceconnect/DeviceConnectManagerIntegrationTest deviceconnect/LocalDeviceServerTest
playlistimport/SpotifyUrlPlaylistImporterTest playlistimport/TidalCollectionImporterTest playlistimport/TidalTrackImporterTest
youtube/innertube/LoginTokenParsingRegressionTest""".split()
# [regular expression, replacement]: .NET has no class loader, and here is no JUnit.
CHANGES = [(r'@Volatile\b', '@kotlin.concurrent.Volatile'),
           (r'\bassert\(page\.songs', 'assertTrue(page.songs'),
           (r'assertFalse\(\s*("[^"]+"),\s*(\w+|result\.exceptionOrNull\(\) is IllegalArgumentException),?\s*\)', r'assertFalse(\2, \1)'),
           (r'import org\.junit\.After\b', 'import kotlin.test.AfterTest'), (r'@After\b', '@AfterTest'),
           (r'Room\.databaseBuilder<MusicDatabase>\(name = path\)', 'Room.databaseBuilder<MusicDatabase>(name = path, factory = com.metrolist.shared.db.MusicDatabaseConstructor::initialize)'),
           (r'\bgetDatabaseBuilder\((\w+(?:\.toFile\(\))?)\)\.build\(\)', r'getDatabaseBuilder(\1.absolutePath).build()'),
           (r'checkNotNull\(javaClass\.getResourceAsStream\((".*?")\)\)\.bufferedReader\(\)\.use \{ it\.readText\(\) \}', r'com.metrolist.shared.resourceText(\1)'),
           (r'checkNotNull\(javaClass\.getResource\((".*?")\)\)\.readText\(\)', r'com.metrolist.shared.resourceText(\1)'),
           (r'import org\.junit\.Assert\.', 'import kotlin.test.'), (r'import org\.junit\.Test\b', 'import kotlin.test.Test'),
           (r'\bSystem\.currentTimeMillis\(\)', 'kotlin.time.Clock.System.now().toEpochMilliseconds()'),
           # String.hashCode() is another number in every .NET process.
           (r'signature\.hashCode\(\)', 'signature.fold(0) { hash, char -> 31 * hash + char.code }'),
           # Only Metrolist's release tests set that property.
           (r'(?s)    @BeforeTest\n    fun verifyReflectionFreeRuntime\(\) \{.*?\n    \}\n', ''),
           # Our port of ktor's client doesn't put the brackets around an IPv6 address.
           (r'"::1"', '"[::1]"'),
           # DotKt 62: combine over a list of flows of a value type.
           (r'combine\(links\.map \{ it\.closedState \}\) \{ closed -> closed\.count \{ !it \} \}',
            'combine(links.map { link -> flow { link.closedState.collect { emit(if (it) "closed" else "open") } } }) { states -> states.count { it == "open" } }'),
           (r'(?s)\w+::class\.java\s*\.getDeclaredField\(("\w+")\)\s*\.apply \{ isAccessible = true \}\s*\.get\((\w+)\)', r'com.metrolist.shared.field(\2, \1)')]
def adapted(f):
    text = old = f.read_text()
    # DotKt 67: each surrounding for loop duplicates the identity of the local function.
    loops = {
        "HomePageParsingTest": [("browseId", 'listOf("FEmusic_library_non_music_audio_list", "FEmusic_library_podcasts")'),
                                ("podcastsFirst", "listOf(false, true)")],
        "YouTubeAccountParserTest": [("recordHistory", "listOf(false, true)"), ("switchAccount", "listOf(false, true)"),
                                     ("operation", "0..2")],
    }
    for name, expr in loops.get(f.stem, []):
        loop = f"for ({name} in {expr}) {{"
        assert text.count(loop) == 1, (f, loop)
        text = text.replace(loop, f"({expr}).forEach {{ {name} ->")
    for pattern, new in CHANGES: text = re.sub(pattern, new, text)
    if text == old: return f
    target = Path("artifacts/adapted/SharedModuleTests") / f.name; target.parent.mkdir(parents=True, exist_ok=True)
    if not target.exists() or target.read_text() != text: target.write_text(text)
    return target
def main():
    out = Path("artifacts/generated/SharedModuleTests"); out.mkdir(parents=True, exist_ok=True)
    skipped = set(sys.argv[1:])
    files = [f for f in sorted((SRC / "commonTest").rglob("*.kt"))] + [SRC / "desktopTest" / PKG / f"{n}.kt" for n in DESKTOP]
    files = [adapted(f) for f in files if f.stem not in skipped]
    own = sorted(Path("tests/SharedTests").glob("*Test.kt"))
    subprocess.run([sys.executable, "eng/gen-runner.py", out / "Runner.kt", "allTests", *map(str, files), *map(str, own)], check=True)
    item = "".join(f'    <{"DotKtCommon" if f.stem == "DeviceCryptoTestPlatform" else "KotlinCompile"} Include="$(ClrRoot){f}" />\n' for f in files)
    text = f"<Project>\n  <!-- Written by eng/shared-tests.py. -->\n  <ItemGroup>\n{item}  </ItemGroup>\n</Project>\n"
    target = out / "Tests.targets"
    if not target.exists() or target.read_text() != text: target.write_text(text)
    print(len(files) + len(own), "files,", (out / "Runner.kt").read_text().count("Case("), "tests")
main()
