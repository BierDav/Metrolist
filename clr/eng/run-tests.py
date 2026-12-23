#!/usr/bin/env python3
"""Runs a test program (support/runner) to its end, across crashes and hangs, and writes one JSON line per test.
    run-tests.py <out.jsonl> [--jobs N] [--only REGEX] [--cwd DIR] -- <command>...
Every process runs through isolated.py. --jobs splits the list over N processes. A test that ends or blocks its process is CRASH or HANG, and the rest go on after it."""
import atexit, json, os, re, subprocess, sys, threading
sys.dont_write_bytecode = True
from isolated import Isolation
cut = sys.argv.index("--"); opts, command = sys.argv[1:cut], sys.argv[cut + 1:]
out = opts[0]
def opt(name, default): return opts[opts.index(name) + 1] if name in opts else default
cwd = opt("--cwd", None)
jobs, only, timeout = int(opt("--jobs", "1")), opt("--only", None), opt("--timeout", "60")
away = Isolation().__enter__()   # every process gets a home of its own
@atexit.register
def compare_profile():
    sys.stdout.flush()
    if away.close(): os._exit(3)
def start(arguments, run=subprocess.Popen, **options):
    argv, env = away.program([*command, *arguments])
    return run(argv, env=env, cwd=cwd, text=True, **options)
names = {}
for line in start(["--list"], subprocess.run, capture_output=True, timeout=120).stdout.splitlines():
    n, _, name = line.partition(" ")
    if n.isdigit() and (not only or re.search(only, name)): names[int(n)] = name
if not names: sys.exit("no tests: " + " ".join(command))
results, lock = {}, threading.Lock()
def lane(numbers):
    """Each process runs a run of consecutive numbers; it is stopped at the first one that is not its own."""
    numbers, position = sorted(numbers), 0
    last = numbers[-1]
    while position < len(numbers):
        process = start(["--from", str(numbers[position]), "--timeout", timeout, *(["--only", only] if only else [])],
                        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, errors="replace")
        running, noise, done = None, [], False
        for line in process.stdout:
            line = line.rstrip("\n")
            m = re.match(r"##(START|PASS|FAIL|HANG) (\d+) (.*?)(?: (-?\d+) ms)?$", line)
            if m and m.group(1) == "START":
                running, noise = int(m.group(2)), []
                if running > last: done = True; process.kill(); break
            elif m:
                n = int(m.group(2))
                with lock: results[n] = {"name": names.get(n, m.group(3)), "result": m.group(1), "ms": int(m.group(4) or 0), "text": "", "output": "\n".join(noise[-40:])}
                running = None if m.group(1) != "HANG" else -1
                last_n = n
            elif line.startswith("##| ") and results: results[last_n]["text"] += line[4:] + "\n"
            elif line == "##DONE": done = True
            else: noise.append(line)
        process.wait()
        if done: break
        if running not in (None, -1):
            with lock: results[running] = {"name": names.get(running, "?"), "result": "CRASH", "ms": 0, "text": f"exit code {process.returncode}\n" + "\n".join(noise[-60:]), "output": ""}
        finished = max((n for n in results if numbers[0] <= n <= last), default=numbers[position])
        following = [i for i, n in enumerate(numbers) if n > finished]
        if not following: break
        position = following[0] if following[0] > position else position + 1
numbers = sorted(names); size = -(-len(numbers) // jobs)
threads = [threading.Thread(target=lane, args=(numbers[i:i + size],)) for i in range(0, len(numbers), size)]
[t.start() for t in threads]; [t.join() for t in threads]
with open(out, "w") as f:
    for n in numbers: f.write(json.dumps(results.get(n, {"name": names[n], "result": "MISSING", "ms": 0, "text": "", "output": ""})) + "\n")
count = {}
for r in results.values(): count[r["result"]] = count.get(r["result"], 0) + 1
print(f"{len(numbers)} tests: " + ", ".join(f"{v} {k}" for k, v in sorted(count.items())) + (f", {len(numbers) - len(results)} MISSING" if len(results) != len(numbers) else ""))
