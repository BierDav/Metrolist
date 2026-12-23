#!/usr/bin/env bash
# app-pages-jvm.sh <font.ttf> [scene]...: draws the pages of tests/AppPages with the app's desktop classes into artifacts/app-pages, and writes what they report to jvm.txt.
set -euo pipefail
cd "$(dirname "$0")/.."
dest=artifacts/app-pages; mkdir -p "$dest"
# The coroutines test library puts a stand-in where Dispatchers.Main is; the app has Swing's.
swing="$(find ~/.gradle/caches/modules-2 -name 'kotlinx-coroutines-swing-1.11.0.jar' | head -1)"
cp="$swing:$(tr ':' '\n' < artifacts/shared-classpath.txt | grep -v kotlinx-coroutines-test | paste -sd: -)"; font="$1"; shift
kotlinc -nowarn -jvm-target 21 -classpath "$cp" -Xplugin="$(dirname "$(command -v kotlinc)")/../lib/compose-compiler-plugin.jar" \
    tests/AppPages/{common,jvm}/*.kt -d "$dest/pages.jar"
eng/isolated-java.sh -Djava.awt.headless=true --enable-native-access=ALL-UNNAMED -cp "$dest/pages.jar:$cp" apppages.MainKt "$font" "$dest" "$@" | tee "$dest/jvm.txt"
