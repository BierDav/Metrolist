#!/usr/bin/env bash
# isolated-java.sh <java arguments>: runs Metrolist's JVM code with a home folder of its own, artifacts/jvm-home/<process>. Delete artifacts/jvm-home after use.
# The desktop build otherwise reads and writes the profile of an installed Metrolist: ~/.config, ~/.local, ~/.cache, the Keychain and
# Java's preferences. On macOS the sandbox refuses these too, so that a path that is missed here fails instead of changing the profile.
set -euo pipefail
clr="$(cd "$(dirname "$0")/.." && pwd)"; real="$HOME"
# Several test processes run at once, and each needs its own.
home="$clr/artifacts/jvm-home/$$"; rm -rf "$home"; mkdir -p "$home"/{config,data,state,cache,app,tmp,Library/Preferences}
touch "$home/app/portable.txt"   # Metrolist's portable mode: leaves Java's preferences alone
export HOME="$home" XDG_CONFIG_HOME="$home/config" XDG_DATA_HOME="$home/data" XDG_STATE_HOME="$home/state" XDG_CACHE_HOME="$home/cache"
java=(java "-Duser.home=$home" "-Djava.io.tmpdir=$home/tmp" "-Djava.util.prefs.userRoot=$home" "-Djpackage.app-path=$home/app/Metrolist" "$@")
[[ "$(uname)" == Darwin ]] || exec "${java[@]}"
deny=""
for path in .config/metrolist .local/share/metrolist .local/state/metrolist .cache/metrolist "Library/Application Support/Metrolist" Library/Preferences Library/Keychains; do
    deny+="(subpath \"$real/$path\")"
done
exec sandbox-exec -p "(version 1)(allow default)(deny file-write* file-read-data $deny)(deny process-exec (literal \"/usr/bin/security\"))(deny user-preference-write)" "${java[@]}"
