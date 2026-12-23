# Metrolist on .NET, to find DotKt's bugs

Compiles Metrolist 14.2.0's shared Kotlin code to .NET with [DotKt](https://github.com/tmyt/dotkt), runs it and compares it with
Kotlin/JVM. The aim is DotKt's bugs, not an app. The Gradle build doesn't know about this folder. GPL-3.0, like the rest.

DotKt is the patched build 0.9.42-bierdav.6 from BierDav/dotkt, with the ports of coroutines, ktor, Compose and others that were built with
it. DotKt has no stable binary interface, so nothing built with another version may be mixed in; `eng/fetch-feed.py` refuses it.

| Folder | What |
|---|---|
| `QuackJs`, `InnerTubeX` | the two libraries of YouTube's API, from BierDav/quackjs and BierDav/innertubex, branch `clr/dotkt` |
| `support` | what has no .NET port: the used part of `kotlin.test`, coroutines-test, ktor's mock engine and encoding plugin; and the test runner |
| `tests` | the projects' own tests; `known-differences.txt` lists what differs from the JVM and why |
| `suites.json`, `suites` | libraries that Metrolist uses, with their own tests: sources, workarounds, platform parts and the known differences |
| `jvm` | the same tests with the same runner on the JVM, a Gradle build of its own |
| `eng` | scripts, each explained at its top |

## Running it

Needs .NET 10, Java 21, Gradle 9 and `gh`.

```
eng/setup.sh    # WITH_GLYPHMIND_SUITE=1 for the dictionaries of glyphmind's own suite
(cd jvm && gradle :quackjs:installDist :innertubex:classpath)
python3 eng/run-tests.py artifacts/InnerTubeXTests-jvm.jsonl --jobs 4 -- eng/java.sh innertubex
eng/test-clr.sh InnerTubeXTests
eng/suite.py Settings Immutable Glyphmind Shared     # both sides; needs kotlinc 2.5.0 in the PATH
```

`Shared` also reads what Metrolist's own build generates. CI takes it from the release `ci-clr-generated`; to make it, on a Mac with JDK 25.0.5.1 or newer:

```
git submodule update --init metroproto
./gradlew :shared:generateBuildConfig :shared:generateResourceAccessorsForCommonMain :shared:generateActualResourceCollectorsForDesktopMain \
    :shared:generateRoomMigrationTestSchemas :shared:generateOpusTestFixture :shared:kspKotlinIosSimulatorArm64
```

Start Metrolist's code only through `eng/isolated.py`, as every script here does; `eng/run-tests.py` does it by itself. The desktop classes otherwise read
and write the profile of a Metrolist that is installed on the same computer, and its sign-in data. Never run Gradle's own test tasks on such a computer.

## Results

| Suite | JVM | .NET |
|---|---|---|
| quackjs, with its recorded players | 226 pass | 226 pass |
| innertubex | 685 pass | 680 pass, 5 known differences |
| glyphmind 63b11fe, the romanizer of the lyrics | 100 pass | 100 pass |
| multiplatform-settings 1.3.0 | 76 pass | 71 pass, 5 fail because of 71 |
| kotlinx.collections.immutable 0.5.2 | 208 pass | 201 pass, 7 fail because of 76 and 77 |
| `Shared`: the app's parsers, models, queue, lyrics, playlist import, audio signature | 122/122 | 121/122, 1 by design: `String.hashCode()` |

## DotKt bugs met

The numbers are those of the table in `tests/retest/README.md` of BierDav/dotkt, branch `clr/retest-0.9.41`. Every change to the sources
names one, as `DotKt 70`.

| | Where | Change |
|---|---|---|
| 22b companion used in an inlined lambda of its initializer | quackjs `Runtime.kt` | `by lazy` |
| 64 lambda in a `catch` block reads the exception | innertubex `RemotePlayerConfigStore.kt`, `YouTubeCipherService.kt` | a `val` first |
| 66 object expression in a `for` | innertubex' tests, 14 places | `forEach` |
| 67 local function, or a reference to a function, in a `for` over a range or a list | tests of both, 11 places | a lambda, or `forEach` |
| 68 `x in 1..9` with a nullable `x` that is null | quackjs `StringReplace.kt`; glyphmind `HangulRomanizer.kt` | every value listed; a character in place of null |
| 69 narrower type for a property from an interface that a base class in another assembly implements | ktor's `MockEngine.kt` | a class in between |
| 70 `Long` for a `Long?` property of a base class in another assembly: the base class's value is read | innertubex `InnerTube.kt` | the type `Long?` |
| 71 a reified function hands `Int?` on as a type argument | the settings' listener tests | none |
| 72 strings are sorted by the culture | glyphmind's dictionary search: 4 tests, without any exception | `InvariantGlobalization` in `Directory.Build.props` |
| 73 `remove` on an own collection interface with a generic element | the tests of the immutable collections | an element class without type parameter |
| 74 `is IndexOutOfBoundsException` | the same tests | any exception accepted |
| 76 `remove` of an entry of another class or of null | the same tests, 6 of them | none |
| 77 a `var` in a local function | the same tests, 1 of them | none |
| 78 discarded inline lambda ending in an `if` with a Unit call | QuackJs allocation test via `assertFailsWith` in the test support | store the lambda result |

By design, but the app relies on the opposite: `String.hashCode()` differs in every process (tmyt/dotkt#167). `LyricsRepository.kt` stores such a hash as the key
of a translation, so on .NET a stored translation is not found after a restart.

`ReplayTest` prints whole parsed pages, queues and signatures; `eng/failures.py` compares that output byte by byte.
