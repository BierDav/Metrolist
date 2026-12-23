#!/usr/bin/env python3
"""Unpacks the published Kotlin sources of the libraries in libs/ into external/maven/<artifact>/<source set>/. Keeps what is there."""
import hashlib, io, shutil, sys, time, urllib.request, zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path, PurePosixPath
ARTIFACTS = """com.materialkolor:material-kolor-core:6.1.0 com.materialkolor:material-kolor-material3:6.1.0 com.materialkolor:material-color-utilities:6.1.0
sh.calvin.reorderable:reorderable:3.1.0 me.saket.swipe:swipe:1.3.0 com.valentinilk.shimmer:compose-shimmer:1.5.0
org.jetbrains:markdown:0.7.17 com.mikepenz:multiplatform-markdown-renderer:0.46.0 com.mikepenz:multiplatform-markdown-renderer-m3:0.46.0
com.mikepenz:multiplatform-markdown-renderer-coil3:0.46.0 com.charleskorn.kaml:kaml:0.104.0 it.krzeminski:snakeyaml-engine-kmp:4.0.1
net.thauvin.erik.urlencoder:urlencoder-lib:1.6.0 com.github.ajalt.colormath:colormath:3.6.1""".split()
root = Path(__file__).resolve().parent.parent / "external/maven"
# Maven Central refuses CI runners at times (429 Too Many Requests): then Google's mirror of it, and both again after a while.
CENTRAL, MIRROR = "https://repo1.maven.org/maven2", "https://maven-central.storage-download.googleapis.com/maven2"
def download(path):
    for wait, repository in ((0, CENTRAL), (0, MIRROR), (20, CENTRAL), (0, MIRROR), (60, CENTRAL), (0, MIRROR)):
        time.sleep(wait)
        try: return urllib.request.urlopen(f"{repository}/{path}", timeout=60).read()
        except OSError as e: failure = e; print(f"{repository}/{path}: {e}", file=sys.stderr)
    raise failure
def get(a):
    group, name, version = a.split(":"); target = root / name
    if (target / f".{version}").exists(): return f"{name} {version}: there"
    try: data = download(f"{group.replace('.', '/')}/{name}/{version}/{name}-{version}-sources.jar")
    except OSError as e: return f"{name}: FAILED {e}"
    shutil.rmtree(target, ignore_errors=True); count = 0
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        for n in z.namelist():
            p = PurePosixPath(n)
            if p.suffix != ".kt" or p.is_absolute() or ".." in p.parts: continue
            f = target.joinpath(*p.parts); f.parent.mkdir(parents=True, exist_ok=True); f.write_bytes(z.read(n)); count += 1
    (target / f".{version}").write_text(hashlib.sha256(data).hexdigest())
    return f"{name} {version}: {count} files in {sorted(d.name for d in target.iterdir() if d.is_dir())}"
with ThreadPoolExecutor(8) as pool: out = list(pool.map(get, ARTIFACTS))
print("\n".join(out)); sys.exit(any("FAILED" in o for o in out))
