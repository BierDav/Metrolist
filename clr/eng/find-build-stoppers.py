#!/usr/bin/env python3
"""Lists what DotKt cannot build in a `for` over a range or a list, from the compiler's input (BIR) of the last build:
    find-build-stoppers.py <find-dotkt-bugs.py> <obj directory> [--all]
object (DotKt 66): an object expression; function (DotKt 67): a local function. The loop's body is in the BIR twice, with one identity.
catch (DotKt 64): a lambda in a `catch` block reads the exception; stops the build in a suspend function when the block makes a suspend call."""
import importlib.util, pathlib, sys
sys.setrecursionlimit(100000)
tool, root = sys.argv[1:3]; sys.argv = sys.argv[:1] + sys.argv[3:]
s = importlib.util.spec_from_file_location("f", tool); f = importlib.util.module_from_spec(s); s.loader.exec_module(f)
def span(o, cur):
    v = o.get("span") or o.get("pos")
    return (v["f"], v["l"]) if isinstance(v, dict) and "l" in v and "f" in v else cur
sites = set()
def captures(o, name):
    """A lambda in o that takes the local [name]."""
    if isinstance(o, list): return any(captures(v, name) for v in o)
    if not isinstance(o, dict): return False
    if any(isinstance(c, dict) and c.get("name") == name for key in ("capValues", "captures", "captureValues") for c in (o.get(key) or []) if isinstance(o.get(key), list)): return o.get("k") != "inlineLambda" or captures(o.get("body"), name)
    return any(captures(v, name) for v in o.values())
def suspends(o):
    if isinstance(o, list): return any(suspends(v) for v in o)
    if not isinstance(o, dict): return False
    return bool(o.get("suspendCall") or o.get("suspend") is True) or any(suspends(v) for k, v in o.items())
def walk(o, cur, loop):
    if isinstance(o, list):
        for v in o:
            if isinstance(v, dict): cur = span(v, cur)
            walk(v, cur, loop)
    elif isinstance(o, dict):
        cur = span(o, cur); kind = str(o.get("k"))
        if kind == "try":
            for c in o.get("catches") or []:
                if captures(c.get("body"), c.get("var")): sites.add(("catch", c.get("var"), span(c, cur)))
        if loop:
            if kind == "localFun": sites.add(("function", o["decl"].get("sourceName"), cur))
            t = o.get("type") if kind == "new" else None
            if isinstance(t, dict) and "dotkt$obj" in str(t.get("name")) and t["name"] in twice: sites.add(("object", t["name"], cur))
        for k, v in o.items(): walk(v, cur, loop or kind == "forIn")
for p in sorted(pathlib.Path(root).rglob("*.bir.msgpack")):
    d = f.load(p); twice = {}
    # Only objects whose two copies differ, that is with a label in a method, stop the build; `--all` lists the others too.
    for t in d.get("types") or []: twice.setdefault(t.get("name"), []).append(t)
    twice = {n for n, ts in twice.items() if len(ts) > 1 and ("--all" in sys.argv or any("label" in str(m) for t in ts for m in t.get("methods") or []))}
    walk(d, (p.name, 0), False)
    
for what, name, (file, line) in sorted(sites, key=lambda x: (x[2], x[0])): print(f"{pathlib.Path(file).name}:{line}: {what} {name}")
print(len(sites), "sites")
