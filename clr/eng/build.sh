#!/usr/bin/env bash
# eng/build.sh <project dir> [msbuild arguments]: builds into artifacts/out/<name> (OUT: another name; ONLY=1: not what it refers to), prints only errors; full log in artifacts/logs.
set -uo pipefail
cd "$(dirname "$0")/.."; name="$(basename "$1")"; project="$1"; shift; mkdir -p artifacts/logs
start=$SECONDS
dotnet build "$project" -c Release -v m -o "artifacts/out/${OUT:-$name}" ${ONLY:+-p:BuildProjectReferences=false} "$@" > "artifacts/logs/$name.log" 2>&1; code=$?
grep -E 'error|bir2cir:|ilemit:|Unhandled|Exception' "artifacts/logs/$name.log" | grep -vE ' warning |^ *[0-9]+ Error|ref-reader collapse|bir2cir: lowered|MSB3073' | sed -E 's/ \[[^]]*ktproj\]$//; s#/[^ ]*/(external/)?([^/ ]+/)*([A-Za-z0-9_.]+\.kt)#\3#' | sort -u | cut -c1-420 | head -"${LINES_MAX:-15}"
echo "$name: exit $code, $((SECONDS - start)) s"; exit $code
