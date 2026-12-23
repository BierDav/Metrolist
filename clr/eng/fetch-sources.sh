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
wait
