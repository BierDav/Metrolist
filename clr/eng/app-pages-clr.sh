#!/usr/bin/env bash
# app-pages-clr.sh <folder with AppPages.dll or a NativeAOT AppPages> <font.ttf> <path to libskiko.dylib or libskiko.so> [scene]...: draws the pages of
# tests/AppPages on .NET into artifacts/app-pages, next to the JVM's from app-pages-jvm.sh. The folder is artifacts/out/AppPages or CI's "shared-program".
set -euo pipefail
program="$(cd "$1" && pwd)"; font="$2"; skiko="$3"; shift 3
cd "$(dirname "$0")/.."
dest=artifacts/app-pages; mkdir -p "$dest"
case "$skiko" in
    *.dylib) cp -L "$skiko" "$program/libskiko.dylib" ;;
    *.so) cp -L "$skiko" "$program/libskiko.so" ;;
    *) echo "Pass the Skiko native library as the third argument." >&2; exit 1 ;;
esac
resources="$PWD/artifacts/compose-resources"; mkdir -p "$resources/composeResources"
ln -sfn "$PWD/../shared/build/generated/compose/resourceGenerator/preparedResources/commonMain/composeResources" "$resources/composeResources/com.metrolist.shared.generated.resources"
export COMPOSE_RESOURCES_DIR="$resources"
if [[ -f "$program/AppPages.dll" ]]; then run=(dotnet "$program/AppPages.dll"); else run=("$program/AppPages"); fi
names=("$@"); [[ $# -gt 0 ]] || names=(queue playlist statistics search album artist history library-grid library-list library-songs home lyrics settings settings-appearance settings-player settings-lyrics settings-romanization equalizer mini-player listen-together podcast statistics-detail wrapped lyrics-editor sleep-timer sleep-timer-on media-menu about stored-playlist browse playlist-chooser edit-history csv backup crash-logs onboarding lyrics-share)
code=0
printf '%s\n' "${names[@]}" | xargs -P 5 -I{} sh -c 'name="$1"; font="$2"; dest="$3"; shift 3; eng/isolated.py --offline -- "$@" "$font" "$dest" "$name" > "$dest/$name-clr.txt" 2>&1 || { echo "$name: exit $?"; exit 1; }' _ {} "$font" "$dest" "${run[@]}" || code=1
for name in "${names[@]}"; do cat "$dest/$name-clr.txt"; done
exit $code
