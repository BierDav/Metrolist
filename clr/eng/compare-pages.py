#!/usr/bin/env python3
"""Compares the pages of tests/AppPages: compare-pages.py [folder], default artifacts/app-pages. Needs pillow.
Pictures <scene>-<frame>-jvm.png and -clr.png: the same, or how many pixels differ, by how much and where; <scene>-<frame>-diff.png shows them in red.
What each page reported, <scene>-jvm.txt and -clr.txt: the same lines in the same order. Exit 1 when anything differs or is missing."""
import re, sys
from pathlib import Path
from PIL import Image, ImageChops
folder = Path(sys.argv[1] if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent / "artifacts/app-pages")
bad = same = 0
names = sorted({re.sub(r"-(jvm|clr)$", "", p.stem) for p in folder.glob("*-*-*.png") if not p.stem.endswith("-diff")}, key=lambda n: (n.rsplit("-", 1)[0], int(n.rsplit("-", 1)[1])))
for n in names:
    a, b = (folder / f"{n}-{side}.png" for side in ("jvm", "clr"))
    if not (a.exists() and b.exists()): print(f"{n}: only on the {'JVM' if a.exists() else 'CLR'}"); bad += 1; continue
    if a.read_bytes() == b.read_bytes(): same += 1; continue
    x, y = (Image.open(p).convert("RGBA") for p in (a, b))
    if x.size != y.size: print(f"{n}: {x.size} and {y.size}"); bad += 1; continue
    bands = ImageChops.difference(x, y).split(); most = bands[0]
    for band in bands[1:]: most = ImageChops.lighter(most, band)
    count = x.size[0] * x.size[1] - most.histogram()[0]
    if not count: same += 1; print(f"{n}: the same pixels, another file"); continue
    print(f"{n}: {count} pixels differ, by up to {most.getextrema()[1]}, within {most.getbbox()}"); bad += 1
    red = Image.new("RGBA", x.size, "red"); Image.composite(red, Image.blend(x, Image.new("RGBA", x.size, "white"), 0.6), most.point(lambda v: 255 if v else 0)).save(folder / f"{n}-diff.png")
def lines(p): return [l for l in p.read_text().splitlines() if re.match(r"\w+ (event:|frame \d+:)|texts: ", l)]
for s in sorted({n.rsplit("-", 1)[0] for n in names}):
    a, b = (folder / f"{s}-{side}.txt" for side in ("jvm", "clr"))
    if not (a.exists() and b.exists()): print(f"{s}: no report from the {'CLR' if a.exists() else 'JVM'}"); bad += 1; continue
    i, j = lines(a), lines(b)
    if i == j: print(f"{s}: {len(i)} reported lines are the same"); continue
    bad += 1; at = next((k for k, (u, v) in enumerate(zip(i, j)) if u != v), min(len(i), len(j)))
    print(f"{s}: reports differ at line {at + 1}: JVM {i[at] if at < len(i) else 'ended'!r}, CLR {j[at] if at < len(j) else 'ended'!r}")
print(f"{same} of {len(names)} pictures are the same, {bad} differences"); sys.exit(bool(bad))
