#!/usr/bin/env bash
# pages-clr.sh <font.ttf> <path to libskiko.dylib or libskiko.so>
set -euo pipefail
cd "$(dirname "$0")/.."
dest=artifacts/out/Pages
mkdir -p artifacts/pages "$dest"
python3 eng/page-sources.py
eng/build.sh tests/Pages
case "$2" in
    *.dylib) cp -L "$2" "$dest/libskiko.dylib" ;;
    *.so) cp -L "$2" "$dest/libskiko.so" ;;
    *) echo "Pass the Skiko native library as the second argument." >&2; exit 1 ;;
esac
export COMPOSE_RESOURCES_DIR="$PWD/../shared/build/processedResources/desktop/main"
exec eng/isolated.py --offline -- dotnet "$dest/Pages.dll" "$1" artifacts/pages
