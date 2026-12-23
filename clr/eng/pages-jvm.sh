#!/usr/bin/env bash
# The app's desktop classes and resources, as resolved by shared-jvm.sh.
set -euo pipefail
cd "$(dirname "$0")/.."
dest=artifacts/pages
mkdir -p "$dest"
cp="$(cat artifacts/shared-classpath.txt)"
kotlinc -nowarn -jvm-target 21 -classpath "$cp" -Xplugin="$(dirname "$(command -v kotlinc)")/../lib/compose-compiler-plugin.jar" \
    tests/Pages/{common,jvm}/*.kt -d "$dest/pages.jar"
exec eng/isolated.py --offline -- java -Djava.awt.headless=true --enable-native-access=ALL-UNNAMED -cp "$dest/pages.jar:$cp" pages.MainKt "$1" "$dest"
