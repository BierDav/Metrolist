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
| `jvm` | the same tests with the same runner on the JVM, a Gradle build of its own |
| `eng` | scripts, each explained at its top |

## Running it

Needs .NET 10, Java 21, Gradle 9 and `gh`.

```
eng/fetch-feed.py artifacts/feed && eng/fetch-sources.sh && eng/generate.sh
(cd jvm && gradle :quackjs:installDist :innertubex:classpath)
python3 eng/run-tests.py artifacts/InnerTubeXTests-jvm.jsonl --jobs 4 -- eng/java.sh innertubex
eng/test-clr.sh InnerTubeXTests
```

## Results

| Suite | JVM | .NET |
|---|---|---|
| quackjs, with its recorded players | 226 pass | 226 pass |
| innertubex | 685 pass | 680 pass, 5 known differences |

## DotKt bugs met

The numbers are those of the table in `tests/retest/README.md` of BierDav/dotkt, branch `clr/retest-0.9.41`. Every change to the sources
names one, as `DotKt 70`.

| | Where | Change |
|---|---|---|
| 22b companion used in an inlined lambda of its initializer | quackjs `Runtime.kt` | `by lazy` |
| 64 lambda in a `catch` block reads the exception | innertubex `RemotePlayerConfigStore.kt`, `YouTubeCipherService.kt` | a `val` first |
| 66 object expression in a `for` | innertubex' tests, 14 places | `forEach` |
| 67 local function, or a reference to a function, in a `for` over a range or a list | tests of both, 11 places | a lambda, or `forEach` |
| 68 `x in 1..9` with a nullable `x` that is null | quackjs `StringReplace.kt` | every value listed |
| 69 narrower type for a property from an interface that a base class in another assembly implements | ktor's `MockEngine.kt` | a class in between |
| 70 `Long` for a `Long?` property of a base class in another assembly: the base class's value is read | innertubex `InnerTube.kt` | the type `Long?` |
