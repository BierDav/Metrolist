#!/usr/bin/env bash
# setup.sh: fetches and writes everything that a build of Shared and tests/SharedTests reads, except what Metrolist's Gradle build generates (README.md).
set -euo pipefail
cd "$(dirname "$0")/.."
# The suite of glyphmind itself needs its dictionaries; the app's build doesn't.
[[ -n "${WITH_GLYPHMIND_SUITE:-}" || -e external/glyphmind ]] || mkdir -p external/glyphmind/build/dict-packs
eng/fetch-feed.py artifacts/feed & feed=$!
eng/fetch-sources.sh & sources=$!
python3 eng/fetch-maven.py & maven=$!
wait $feed; wait $sources; wait $maven
eng/generate.sh
python3 eng/adapt-shared.py
python3 eng/shared-tests.py
