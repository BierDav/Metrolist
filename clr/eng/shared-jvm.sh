#!/usr/bin/env bash
# Run the tests selected by shared-tests.py against the desktop JVM build.
# Needs Metrolist's JDK 25 and kotlinc 2.5.0. Use --runner after changing the test selection, --run for a repeat.
set -euo pipefail
cd "$(dirname "$0")/.."
dest=artifacts/generated/SharedModuleTests
if [[ ${1:-} != --run ]]; then
    if [[ ${1:-} == --runner ]]; then
        shift
    else
        (cd .. && ./gradlew --no-configuration-cache -I clr/eng/shared-classpath.gradle :shared:clrDesktopClasspath)
    fi
    cp="$(cat artifacts/shared-classpath.txt)"
    kotlinc -nowarn -jvm-target 21 -classpath "$cp" -Xfriend-paths="$(cd ../shared && pwd)/build/classes/kotlin/desktop/test" \
        support/runner/{common,jvm}/*.kt tests/SharedTests/Main.kt "$dest/Runner.kt" -d "$dest/runner.jar"
else
    shift
fi
export XDG_DATA_HOME="$PWD/artifacts/shared-jvm-data"
mkdir -p "$XDG_DATA_HOME"
exec python3 eng/run-tests.py artifacts/SharedTests-jvm.jsonl --cwd ../shared "$@" -- java \
    -ea --enable-native-access=ALL-UNNAMED -Djava.awt.headless=true -Dio.ktor.development=true \
    -Djava.util.prefs.userRoot="$XDG_DATA_HOME" -cp "$PWD/$dest/runner.jar:$(cat artifacts/shared-classpath.txt)" suite.MainKt
