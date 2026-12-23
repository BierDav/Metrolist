#!/usr/bin/env python3
"""Writes a Kotlin file with a list of every @Test function: gen-runner.py <out.kt> <function name> <source dir or file>...
The same file is compiled for the JVM and for .NET, so both run the same tests in the same order."""
import re, sys
from pathlib import Path

def strip(source):
    """Comments and string contents blanked, so that braces can be counted."""
    out, i, n = [], 0, len(source)
    while i < n:
        if source.startswith("//", i):
            j = source.find("\n", i); j = n if j < 0 else j
            out.append(" " * (j - i)); i = j
        elif source.startswith("/*", i):
            depth, j = 1, i + 2
            while depth and j < n:
                if source.startswith("/*", j): depth += 1; j += 2
                elif source.startswith("*/", j): depth -= 1; j += 2
                else: j += 1
            out.append(re.sub(r"[^\n]", " ", source[i:j])); i = j
        elif source.startswith('"""', i):
            j = source.find('"""', i + 3)
            while source.startswith('"""', j + 1): j += 1
            j += 3
            out.append(re.sub(r"[^\n]", " ", source[i:j])); i = j
        elif source[i] == '"':
            j, depth = i + 1, 0
            while j < n:
                if source[j] == "\\": j += 2; continue
                if source.startswith("${", j): depth += 1; j += 2; continue
                if depth and source[j] == "}": depth -= 1; j += 1; continue
                if not depth and source[j] == '"': break
                j += 1
            out.append(" " * (j + 1 - i)); i = j + 1
        elif source[i] == "'":
            j = i + (3 if source[i + 1] != "\\" else source.index("'", i + 3) - i + 1)
            out.append(" " * (j - i)); i = j
        elif source[i] == "`":
            j = source.index("`", i + 1) + 1
            out.append(source[i:j].replace("{", "(").replace("}", ")")); i = j
        else:
            out.append(source[i]); i += 1
    return "".join(out)

TOKEN = re.compile(r"[{}]|(?<!::)\b(?:class|object|interface)\s+(\w+)|@(Test|BeforeTest|AfterTest|Ignore)\b|\b(?:suspend\s+)?fun\s+(?:<[^>]*>\s*)?(`[^`]+`|\w+)\s*\(")
out, function, cases, skipped, every = Path(sys.argv[1]), sys.argv[2], [], [], {}
files = sorted(f for a in sys.argv[3:] for f in ([Path(a)] if Path(a).is_file() else Path(a).rglob("*.kt")))
for file in files:
    source = file.read_text(); code = strip(source)
    package = re.search(r"^package\s+([\w.]+)", code, re.M); package = package.group(1) if package else ""
    depth, pending, marks, current, classes = 0, None, set(), [], {}
    ignored_class, header_end = False, 0
    for m in TOKEN.finditer(code):
        if m.start() < header_end: continue   # a default argument may have braces
        t = m.group(0)
        if t == "{":
            depth += 1
            if pending: current.append((pending, depth)); pending = None
        elif t == "}":
            if current and current[-1][1] == depth: current.pop()
            depth -= 1
        elif m.group(1):
            pending = m.group(1); ignored_class = "Ignore" in marks; marks = set()
            head = code[max(code.rfind("\n", 0, m.start()), 0):m.start()]
            i, params = m.end(), ""
            while i < len(code) and code[i] in " \t\n": i += 1
            if i < len(code) and code[i] == "<": i = code.index(">", i) + 1
            if i < len(code) and code[i] == "(":
                d, j = 0, i
                while True:
                    d += {"(": 1, ")": -1}.get(code[j], 0); j += 1
                    if not d: break
                params, i = code[i + 1:j - 1].strip(), j
            header_end = i
            supers = re.match(r"\s*:\s*([^{]*?)(?=\{|\n\s*\n|$)", code[i:], re.S)
            nested = [c for c, _ in current]
            classes.setdefault(pending, {"Test": [], "BeforeTest": [], "AfterTest": [], "ignored": ignored_class, "nested": nested,
                "abstract": "abstract" in head or "private" in head or m.group(0).split()[0] != "class" or bool(params) and not all("=" in q for q in params.split(",") if q.strip()),
                "supers": re.findall(r"\b([A-Z]\w*)\b(?=\s*(?:<[^>]*>)?\s*\()", supers.group(1)) if supers else []})
        elif m.group(2): marks.add(m.group(2))
        elif m.group(3):
            if current and depth == current[-1][1] and marks:
                info = classes[current[-1][0]]
                if "Ignore" in marks: skipped.append(f"{current[-1][0]}.{m.group(3)}")
                else:
                    for k in ("Test", "BeforeTest", "AfterTest"):
                        if k in marks: info[k].append(m.group(3))
            pending = None; marks = set()
    for name, info in classes.items(): every.setdefault(name, dict(info, package=package))
def inherited(name, kind, seen=()):
    info = every.get(name)
    if not info or name in seen: return []
    own = []
    for base in info["supers"]: own += [t for t in inherited(base, kind, (*seen, name)) if t not in own]
    return own + [t for t in info[kind] if t not in own]
for name, info in every.items():
    if info["abstract"]: continue
    q = ".".join(filter(None, [info["package"], *info["nested"], name]))
    before = "".join(f"t.{b}(); " for b in inherited(name, "BeforeTest")); after = inherited(name, "AfterTest")
    for test in inherited(name, "Test"):
        if info["ignored"]: skipped.append(f"{name}.{test}"); continue
        call = f"t.{test}()"
        if after: call = "try { " + call + " } finally { " + "; ".join(f"t.{a}()" for a in after) + " }"
        label = (q + "." + test.strip("`")).replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$")
        cases.append(f'    list.add(Case("{label}") {{ val t = {q}(); {before}{call} }})')
chunks = [cases[i:i + 200] for i in range(0, len(cases), 200)]
text = "// Generated by eng/gen-runner.py.\npackage suite\n\n"
for i, chunk in enumerate(chunks): text += f"private fun {function}{i}(list: MutableList<Case>) {{\n" + "\n".join(chunk) + "\n}\n\n"
text += f"fun {function}(): List<Case> {{\n    val list = ArrayList<Case>()\n" + "".join(f"    {function}{i}(list)\n" for i in range(len(chunks))) + "    return list\n}\n"
out.parent.mkdir(parents=True, exist_ok=True)
if not out.exists() or out.read_text() != text: out.write_text(text)
print(f"{len(cases)} tests from {len(files)} files" + (f", ignored: {', '.join(skipped)}" if skipped else ""))
