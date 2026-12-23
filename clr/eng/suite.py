#!/usr/bin/env python3
"""Compiles a Kotlin library with its own tests for .NET and for the JVM, runs both and compares: suite.py <name>... [--gen | --clr | --jvm]
The libraries are in suites.json. `common` are its common sources and `tests` its tests; `clr` and `jvm` are the platform's part, `bases` classes with
tests that the tests inherit. commonTests: the tests have expects of their own. adapt: [file, regular expression, replacement], the workarounds
for DotKt's bugs, only for .NET. The projects are written to artifacts/suites/<name>. The JVM side runs once and is kept in artifacts/<name>-jvm.jsonl; --jvm runs it again."""
import json, os, re, subprocess, sys, shutil, urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
CLR = Path(__file__).resolve().parent.parent
os.chdir(CLR)
SUITES = json.loads(Path("suites.json").read_text())
VERSIONS = {"DotKtX.Coroutines": "$(DotKtXCoroutinesVersion)", "DotKtX.AtomicFU": "$(DotKtXAtomicFUVersion)",
            "DotKtX.Serialization.Core": "$(DotKtXSerializationVersion)", "DotKtX.Serialization.Json": "$(DotKtXSerializationVersion)"}
def sources(paths, excluded=()):
    out = []
    for path in paths:
        p = Path(path)
        assert p.exists(), f"{path} is missing"
        out += sorted(p.rglob("*.kt")) if p.is_dir() else [p]
    return [f for f in out if not any(e in str(f) for e in excluded)]
def adapted(name, f):
    text = old = Path(f).read_text(); done = False
    for file, pattern, new in SUITES[name].get("adapt", []):
        if not str(f).endswith(file): continue
        text, n = re.subn(pattern, new, text); done = True
        assert n, f"{f}: {pattern} is not there any more"
    if not done: return f
    target = Path("artifacts/adapted") / name / f; target.parent.mkdir(parents=True, exist_ok=True)
    if not target.exists() or target.read_text() != text: target.write_text(text)
    return target
def where(s): return ["--cwd", s["cwd"]] if "cwd" in s else []
def generate(name):
    s = SUITES[name]; folder = Path("artifacts/suites") / name; folder.mkdir(parents=True, exist_ok=True)
    if "generate" in s:
        subprocess.run([sys.executable, s["generate"]], check=True)
    tests = [str(f) for f in sources(s["tests"], s.get("exclude", []))]
    subprocess.run([sys.executable, "eng/gen-runner.py", folder / "Runner.kt", "allTests", *tests, *[str(f) for f in sources(s.get("bases", []))]], check=True)
    (folder / "Main.kt").write_text("package suite\n\nfun main(args: Array<String>) = runSuite(allTests(), args)\n")
    common = sources(s["common"], s.get("exclude", []))
    if s.get("commonTests"): common += [Path(t) for t in tests]; tests = []
    platform = [*tests, *sources(s.get("clr", []), s.get("exclude", [])), "support/runner/common/Suite.kt", "support/runner/clr/Platform.kt"]
    item = lambda kind, f: f'    <{kind} Include="$(ClrRoot){f}" />\n'
    text = f"""<Project Sdk="DotKt.Sdk.Mpp">
  <!-- Written by eng/suite.py. -->
  <PropertyGroup>
    <OutputType>Exe</OutputType>
    <AssemblyName>{name}</AssemblyName>
    <DotKtKotcOptions>-Xexpect-actual-classes {s.get("options", "")}</DotKtKotcOptions>
  </PropertyGroup>
  <ItemGroup>
{"".join(item("DotKtCommon", adapted(name, f)) for f in common)}    <KotlinCompile Include="@(DotKtCommon)" />
{"".join(item("KotlinCompile", adapted(name, f)) for f in platform)}    <ProjectReference Include="$(ClrRoot)support/KotlinTest/KotlinTest.ktproj" />
{"".join(f'    <ProjectReference Include="$(ClrRoot){p}" />{chr(10)}' for p in s.get("projects", []))}{"".join(f'    <PackageReference Include="{p}" Version="{VERSIONS.get(p, "$(PortVersion)")}" />{chr(10)}' for p in s.get("packages", []))}  </ItemGroup>
</Project>
"""
    project = folder / f"{name}.ktproj"
    if not project.exists() or project.read_text() != text: project.write_text(text)
def jar(coordinates):
    group, artifact, version = coordinates.split(":"); target = Path("artifacts/jars") / f"{artifact}-{version}.jar"
    if not target.exists():
        target.parent.mkdir(parents=True, exist_ok=True); part = target.with_suffix(f".{os.getpid()}.part")
        with urllib.request.urlopen(f"https://repo1.maven.org/maven2/{group.replace('.', '/')}/{artifact}/{version}/{artifact}-{version}.jar", timeout=60) as r: part.write_bytes(r.read())
        part.replace(target)
    return str(target)
def jvm(name):
    s = SUITES[name]; folder = Path("artifacts/suites") / name; lib = Path(shutil.which("kotlinc")).resolve().parent.parent / "lib"
    jars = [str(lib / j) for j in ("kotlin-test.jar", "kotlin-test-junit.jar")] + [jar(c) for c in ["junit:junit:4.13.2", "org.hamcrest:hamcrest-core:1.3", *s.get("jars", [])]]
    if "classpath" in s:
        jars += Path(s["classpath"]).read_text().strip().split(os.pathsep)
    common = [str(f) for f in sources(s["common"], s.get("exclude", []))]
    tests = [str(f) for f in sources(s["tests"], s.get("exclude", []))]
    if s.get("commonTests"): common += tests; tests = []
    other = [str(f) for f in [*tests, *sources(s.get("jvm", []), s.get("exclude", []))]] + ["support/runner/common/Suite.kt", "support/runner/jvm/Platform.kt", str(folder / "Runner.kt"), str(folder / "Main.kt")]
    plugin = [f"-Xplugin={lib / 'kotlinx-serialization-compiler-plugin.jar'}"] if s.get("serialization") else []
    out = folder / "jvm"; shutil.rmtree(out, ignore_errors=True)
    argfile = folder / "jvm.args"
    argfile.write_text("\n".join(["-nowarn", "-jvm-target", "21", "-d", str(out), "-cp", ":".join(jars), "-Xmulti-platform", "-Xexpect-actual-classes", "-Xcommon-sources=" + ",".join(common), *plugin, *s.get("options", "").split(), *common, *other]))
    r = subprocess.run(["kotlinc", f"@{argfile}"], capture_output=True, text=True, env={**os.environ, "JAVA_OPTS": "-Xmx3g"})
    (folder / "jvm.log").write_text(r.stdout + r.stderr)
    if r.returncode: print(f"{name}: kotlinc failed\n" + "\n".join(l for l in (r.stdout + r.stderr).splitlines() if "error:" in l)[:3000]); return False
    print(f"{name} JVM: ", end="", flush=True)
    kotlin = [str(lib / "kotlin-stdlib.jar"), str(lib / "kotlin-reflect.jar")]
    return subprocess.run([sys.executable, "eng/run-tests.py", f"artifacts/{name}-jvm.jsonl", "--jobs", str(s.get("jobs", 3)), *where(s), "--", str(CLR / "eng/isolated-java.sh"), "-cp", ":".join(str(Path(j).absolute()) for j in [out, *jars, *kotlin]), "suite.MainKt"]).returncode == 0
def clr(name):
    Path(f"artifacts/{name}-clr.jsonl").unlink(missing_ok=True)
    if subprocess.run(["eng/build.sh", f"artifacts/suites/{name}"]).returncode: return False
    print(f"{name} .NET: ", end="", flush=True)
    return subprocess.run([sys.executable, "eng/run-tests.py", f"artifacts/{name}-clr.jsonl", "--jobs", str(SUITES[name].get("jobs", 3)), *where(SUITES[name]), "--", "dotnet", str(Path(f"artifacts/out/{name}/{name}.dll").absolute())]).returncode == 0
names = [a for a in sys.argv[1:] if not a.startswith("--")] or list(SUITES); flags = {a for a in sys.argv[1:] if a.startswith("--")}
bad = 0
for name in names:
    generate(name)
    if "--gen" in flags: continue
    with ThreadPoolExecutor(2) as pool:
        work = []
        if "--clr" not in flags and ("--jvm" in flags or not Path(f"artifacts/{name}-jvm.jsonl").exists()): work.append(pool.submit(jvm, name))
        if "--jvm" not in flags: work.append(pool.submit(clr, name))
        ok = all([w.result() for w in work])
    if ok and "--jvm" not in flags and Path(f"artifacts/{name}-jvm.jsonl").exists():
        known = Path("suites") / f"{name}.known.txt"
        bad |= subprocess.run([sys.executable, "eng/failures.py", f"artifacts/{name}-jvm.jsonl", f"artifacts/{name}-clr.jsonl", str(known)]).returncode
    else: bad |= not ok
sys.exit(bad)
