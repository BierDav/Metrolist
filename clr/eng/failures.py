#!/usr/bin/env python3
"""One line per test that differs, with the message and the first frame outside the harness: failures.py <jvm.jsonl> <clr.jsonl> [known-differences.txt]
Exit 1 when a test differs that the list does not have, or when one in the list does not differ any more."""
import json, os, re, sys
jvm, clr = ({(r := json.loads(l))["name"]: r for l in open(p)} for p in sys.argv[1:3])
known = dict(l.split(": ", 1) for l in open(sys.argv[3]).read().splitlines() if ": " in l and l[0] != "#") if len(sys.argv) > 3 and os.path.exists(sys.argv[3]) else {}
found, new = set(), 0
for n, j in jvm.items():
    c = clr.get(n, {"result": "MISSING", "text": ""})
    if c["result"] == j["result"]:
        if j["result"] == "PASS" and ".ReplayTest." in n:
            def replay(row):
                return [line for line in row["output"].splitlines() if line.startswith("##REPLAY ")]
            expected, actual = replay(j), replay(c)
            if not expected or actual != expected:
                a, b = "\n".join(expected), "\n".join(actual)
                i = next((i for i, (x, y) in enumerate(zip(a, b)) if x != y), min(len(a), len(b)))
                print(f"{n}: replay differs at character {i}, JVM {len(a)}, CLR {len(b)} characters")
                found.add(n); new += 1
            else:
                print(f"{n}: {len(expected)} matching records ({sum(len(line.encode()) for line in expected)} bytes)")
        continue
    lines = c["text"].splitlines()
    causes = [i for i, l in enumerate(lines) if l.startswith("Caused by: ")]
    at = causes[-1] if causes else 0
    stack = next((i for i in range(at, len(lines)) if lines[i].strip().startswith("at ")), len(lines))
    message = " / ".join(lines[at:stack])[:300]
    frame = next((l for l in lines[stack:] if "kotlin.test" not in l and ".assertEquals[" not in l and " System." not in l and l.strip().startswith("at ")), "")
    frame = re.sub(r"\(.*?\)(?: in .*/([\w.]+:line \d+))?", lambda m: f" ({m.group(1) or ''})", frame.strip()[3:], count=1)
    line = f"{n.split('.')[-2]}.{n.split('.')[-1]}: {c['result']} {message}  @ {frame}"
    name = ".".join(n.split(".")[-2:]); found.add(name)
    if name not in known: print(line); new += 1
fixed = [n for n in known if n not in found]
for n in fixed: print(f"{n}: is the same as on the JVM now, take it off the list")
both = [n for n in jvm if jvm[n]["result"] != "PASS" and n not in {m for m in jvm if ".".join(m.split(".")[-2:]) in found}]
if both: print(f"NOT TESTED: {len(both)} fail on the JVM too, e.g. {both[0]}: {(jvm[both[0]]['text'].splitlines() or [''])[0][:200]}")
print(f"{len(jvm)} tests, {len(jvm) - len(found) - len(both)} pass on both, {len(found) - new} known differences, {new} new")
sys.exit(bool(new or fixed or len(both) > len(jvm) // 20))
