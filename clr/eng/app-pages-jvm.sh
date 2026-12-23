#!/usr/bin/env bash
# app-pages-jvm.sh <font.ttf> [scene]...: draws the pages of tests/AppPages with the app's desktop classes into artifacts/app-pages, and what they report into <scene>-jvm.txt.
set -euo pipefail
cd "$(dirname "$0")/.."
dest=artifacts/app-pages; mkdir -p "$dest"
# The coroutines test library puts a stand-in where Dispatchers.Main is; the app has Swing's.
swing="$(find ~/.gradle/caches/modules-2 -name 'kotlinx-coroutines-swing-1.11.0.jar' | head -1)"
cp="$swing:$(tr ':' '\n' < artifacts/shared-classpath.txt | grep -v kotlinx-coroutines-test | paste -sd: -)"; font="$1"; shift
kotlinc -nowarn -jvm-target 21 -classpath "$cp" -Xplugin="$(dirname "$(command -v kotlinc)")/../lib/compose-compiler-plugin.jar" \
    tests/AppPages/{common,jvm}/*.kt -d "$dest/pages.jar"
names=("$@"); [[ $# -gt 0 ]] || names=(queue playlist statistics search)
printf '%s\n' "${names[@]}" | xargs -P 2 -I{} sh -c 'eng/isolated.py -- java -Djava.awt.headless=true -Duser.language=en -Duser.country=US --enable-native-access=ALL-UNNAMED -cp "$1" apppages.MainKt "$2" "$3" {} > "$3/{}-jvm.txt" 2>&1 || echo "{}: exit $?"' _ "$dest/pages.jar:$cp" "$font" "$dest"
for name in "${names[@]}"; do cat "$dest/$name-jvm.txt"; done
