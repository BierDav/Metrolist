#!/usr/bin/env bash
# eng/test-clr.sh <name>: builds tests/<name> for .NET, runs it and lists what differs from artifacts/<name>-jvm.jsonl.
set -uo pipefail
cd "$(dirname "$0")/.."
rm -f "artifacts/$1-clr.jsonl"   # so that a failed build does not show old results
eng/build.sh "tests/$1" || exit 1
cwd=.; [[ "$1" != QuackJsTests ]] || cwd=external/quackjs   # its recorded players are in fixtures/
if [[ "$1" == SharedTests ]]; then
    cwd=../shared
    export METROLIST_DATA="$PWD/artifacts/shared-clr-data"
fi
python3 eng/run-tests.py "artifacts/$1-clr.jsonl" --cwd "$cwd" --jobs "${JOBS:-4}" ${ONLY:+--only "$ONLY"} -- dotnet "$PWD/artifacts/out/$1/$1.dll"
python3 eng/failures.py "artifacts/$1-jvm.jsonl" "artifacts/$1-clr.jsonl" "tests/$1/known-differences.txt"
