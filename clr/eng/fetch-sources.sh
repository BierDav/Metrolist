#!/usr/bin/env bash
# Clones what this build reads from other repositories into external/, at fixed commits. Leaves links and clones that are there alone.
set -euo pipefail
cd "$(dirname "$0")/.."; mkdir -p external; cd external
fetch() { # <folder> <repository> <commit> [sparse path]...
	[[ ! -e "$1" ]] || return 0
	git init -q "$1"; git -C "$1" remote add origin "https://github.com/$2.git"
	[[ $# -lt 4 ]] || git -C "$1" sparse-checkout set "${@:4}"
	git -C "$1" fetch -q --depth 1 --filter=blob:none origin "$3" && git -C "$1" checkout -q FETCH_HEAD
}
fetch quackjs BierDav/quackjs 810732b292b9ddb6429f3797a3b611fb3f80c256 &
fetch innertubex BierDav/innertubex fe1f0ffc5670a8c2d3be0e42ec05cc7d2374779c &
fetch ktor BierDav/ktor fdbd7d1736153aec781a52770ad9653fbd411751 ktor-client &
fetch kotlinx.coroutines Kotlin/kotlinx.coroutines 8564f65764d3d05893cec026c6e94250e2b23874 kotlinx-coroutines-test &
# The libraries of suites.json, unchanged; their workarounds are in suites.json.
fetch settings russhwolf/multiplatform-settings a52f0a160f37b4cf02823968c8dccadb505349f4 &
fetch immutable Kotlin/kotlinx.collections.immutable 9f961e4dd419dff58ffea164dd41ebba68acc8d6 &
# The app itself uses 0.2.0, the suite a later commit.
fetch glyphmind-0.2.0 nyxiereal/glyphmind dd5a198a7e70db74fab50ce94318accd3f6a8605 src &
fetch datetime BierDav/kotlinx-datetime 94aeb54295266e40f0c2a1d6252377de2dafa210 &
fetch kaml charleskorn/kaml 35772b44924339721eec365b2ca579f998cf13a3 &
fetch glyphmind nyxiereal/glyphmind 63b11fe87a417983d52fd268c4b5c95acaf58dee &
wait
# glyphmind's tests read the dictionaries from build/dict-packs.
[[ -d glyphmind/build/dict-packs ]] || (cd glyphmind && python3 scripts/build_packs.py && python3 scripts/build_core_pack.py)
