#!/usr/bin/env python3
"""Rewrites every `for` around the given lines to `forEach`, for DotKt 66 and 67: loops-to-foreach.py <source root> < sites
A site is a line `File.kt:123: ...` of find-loop-sites.py. Loops with break, continue or a labelled jump are only reported."""
import importlib.util, re, sys
from pathlib import Path
spec = importlib.util.spec_from_file_location("gen", Path(__file__).parent / "gen-runner.py")
source_text = (Path(__file__).parent / "gen-runner.py").read_text()
ns = {}; exec(source_text[source_text.index("def strip"):source_text.index("TOKEN =")], {"re": re}, ns); strip = ns["strip"]
sites = {}
for line in sys.stdin:
    m = re.match(r"(\w+\.kt):(\d+): (\w+)", line)
    if m: sites.setdefault(m.group(1), set()).add((int(m.group(2)), "66" if m.group(3) == "object" else "67"))
for name, lines in sites.items():
    for path in Path(sys.argv[1]).rglob(name):
        text = path.read_text(); done = {}
        code = strip(text); starts = [0] + [m.end() for m in re.finditer("\n", code)]
        for line, bug in lines:
            at = starts[line - 1]; end_of_line = starts[line] if line < len(starts) else len(code)
            for m in re.finditer(r"\bfor \(", code[:end_of_line]):
                depth, i = 0, m.end() - 1
                while True:
                    depth += {"(": 1, ")": -1}.get(code[i], 0); i += 1
                    if not depth: break
                if code[i:i + 2] != " {": continue
                depth, j = 0, i + 1
                while True:
                    depth += {"{": 1, "}": -1}.get(code[j], 0); j += 1
                    if not depth: break
                if j > at: done.setdefault((m.start(), i, j), set()).add(bug)
        for (start, i, j), bugs in sorted(done.items(), reverse=True):
            where = f"{path.name}:{code[:start].count(chr(10)) + 1}"
            if re.search(r"\b(break|continue)\b", code[i:j]): print("BY HAND", where); continue
            variable, expression = re.fullmatch(r"for \((.+?) in (.+)\)", text[start:i], re.S).groups()
            if re.search(r"\.\.| until | downTo | step ", strip(expression)): expression = f"({expression})"
            indent = re.search(r"[ \t]*$", text[:start]).group(0)
            text = text[:start] + f"// DotKt {', '.join(sorted(bugs))}: not a `for`.\n{indent}{expression}.forEach {{ {variable} ->" + text[i + 2:]
            print("changed", where)
        path.write_text(text)
