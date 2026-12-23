#!/usr/bin/env python3
"""Fill a NuGet feed directory with DotKt build 6 and every port built with it: fetch-feed.py <feed dir>.
Downloads 12 files at a time, keeps what is there, and refuses a package built with another DotKt."""
import json, re, subprocess, sys, urllib.request, zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
SDK = "0.9.42-bierdav.6"
RELEASES = {"dotkt": "ci-clr-patched-sdk", "dotktx.compose": "ci-clr-compose-ui-94", "ktor": "ci-clr-dotkt", "coil": "ci-clr-dotkt",
            "koin": "ci-clr-dotkt", "haze": "ci-clr-dotkt", "MaterialKolor": "ci-clr-dotkt"}
feed = Path(sys.argv[1]); feed.mkdir(parents=True, exist_ok=True)

def built_with(path):
    with zipfile.ZipFile(path) as z:
        spec = z.read(next(n for n in z.namelist() if n.endswith(".nuspec"))).decode()
    m = re.search(r'id="DotKt\.Stdlib" version="\[?([^"\],]+)', spec)
    return m and m.group(1)

def listing(item):
    repo, tag = item
    out = subprocess.run(["gh", "api", f"repos/BierDav/{repo}/releases/tags/{tag}"], capture_output=True, text=True, check=True).stdout
    found = [(a["name"], a["browser_download_url"], a["updated_at"]) for a in json.loads(out)["assets"] if a["name"].endswith(".nupkg")]
    if repo == "dotkt":
        return [[a] for a in found if a[0].endswith("-bierdav.6.nupkg")]
    by_id = {}
    for a in sorted(found, key=lambda a: a[2], reverse=True):
        by_id.setdefault(re.match(r"(.+?)\.\d+\.\d+\.\d+", a[0]).group(1), []).append(a)
    return list(by_id.values())

def take(candidates):
    for name, url, _ in candidates:                       # newest first
        target = feed / name
        if not target.exists():
            part = feed / (name + ".part")
            with urllib.request.urlopen(url, timeout=60) as r: part.write_bytes(r.read())
            part.replace(target)
        sdk = built_with(target)
        if sdk in (None, SDK): return name, sdk or "no Kotlin code"
        target.unlink()
    return candidates[0][0], "NONE built with " + SDK

with ThreadPoolExecutor(12) as pool:
    groups = [g for gs in pool.map(listing, RELEASES.items()) for g in gs]
    for name, state in sorted(pool.map(take, groups)):
        if state != SDK: print(f"{name}: {state}")
print(len(list(feed.glob("*.nupkg"))), "packages")
