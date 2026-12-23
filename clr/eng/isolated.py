#!/usr/bin/env python3
"""Runs Metrolist's code, on the JVM or on .NET, away from the profile of a Metrolist that is installed on this computer.
    isolated.py [--home DIR] [--offline] -- <command>...
Every program gets a new, empty home outside the real one: HOME, user.home, all XDG folders, the temporary folder and METROLIST_DATA. It does
not start when one of them is inside the real home. On macOS the sandbox also refuses the program every write to the real home except
clr/artifacts, reading the profile, Java's preferences, and the Keychain. Names, sizes and times of the real profile are compared before and after.
With --offline the program reaches nothing but this computer (on Linux only where the system allows it a network of its own).
Exit 3: the profile changed meanwhile. An installed Metrolist that is running writes there too, so look before you blame the program. Exit 4: refused to start.
run-tests.py uses this for every test process."""
import json, os, pwd, shutil, subprocess, sys, tempfile
from pathlib import Path

CLR = Path(__file__).resolve().parent.parent
REAL = Path(os.path.realpath(pwd.getpwuid(os.getuid()).pw_dir))   # not $HOME: a caller may have changed that
PROFILE = [".config/metrolist", ".local/share/metrolist", ".local/state/metrolist", "Library/Application Support/Metrolist"]
PRIVATE = [*PROFILE, ".cache/metrolist", "Library/Preferences", "Library/Keychains"]
FOLDERS = {"HOME": "", "XDG_CONFIG_HOME": "config", "XDG_DATA_HOME": "data", "XDG_STATE_HOME": "state", "XDG_CACHE_HOME": "cache", "XDG_RUNTIME_DIR": "run",
           "TMPDIR": "tmp", "METROLIST_DATA": "clr-data"}


def refuse(why):
    print(f"isolated.py: refused to start: {why}", file=sys.stderr, flush=True)
    sys.exit(4)


def inside_real_home(path):
    path = Path(os.path.realpath(path))
    return path == REAL or REAL in path.parents


def profile():
    """Name, size and time of everything in the real profile. Reads no contents."""
    found = {}
    for part in PROFILE:
        for folder, _, names in os.walk(REAL / part):
            for path in [Path(folder), *(Path(folder) / n for n in names)]:
                try: s = path.lstat()
                except FileNotFoundError: continue
                found[str(path.relative_to(REAL))] = (s.st_size, s.st_mtime_ns)
    return found


def sandbox(offline=False):
    if sys.platform != "darwin":
        own = ["unshare", "--map-current-user", "--net"]
        if offline and shutil.which("unshare") and subprocess.run([*own, "true"], capture_output=True).returncode == 0: return own
        if offline: print("isolated.py: this system gives the program no network of its own, so it is not offline", file=sys.stderr, flush=True)
        return []
    q = lambda path: f'(subpath {json.dumps(str(path))})'
    rules = ["(version 1)", "(allow default)",
             f"(deny file-write* {q(REAL)})", f"(allow file-write* {q(CLR / 'artifacts')})",
             f"(deny file-read-data file-write* {' '.join(q(REAL / p) for p in PRIVATE)})",
             '(deny process-exec (literal "/usr/bin/security"))',
             '(deny mach-lookup (global-name "com.apple.SecurityServer") (global-name "com.apple.securityd.xpc") (global-name "com.apple.secd"))',
             "(deny user-preference-write)"]
    if offline: rules += ['(deny network-outbound)', '(allow network-outbound (remote ip "localhost:*"))']
    return ["/usr/bin/sandbox-exec", "-p", "".join(rules)]


class Isolation:
    """with Isolation() as i: subprocess.run(*i.program(command))"""
    def __init__(self, home=None, offline=False):
        self.offline = offline
        self.base = Path(home) if home else Path(tempfile.mkdtemp(prefix="metrolist-test-", dir=os.path.realpath("/tmp")))
        self.own = home is None
        if inside_real_home(self.base): refuse(f"the test home {self.base} is inside the real home")
        if self.base.exists() and any(self.base.iterdir()): refuse(f"the test home {self.base} is not empty")

    def __enter__(self):
        self.before = profile()
        return self

    def program(self, command):
        """The command and its environment, with an empty home of its own."""
        self.base.mkdir(parents=True, exist_ok=True)
        home = Path(tempfile.mkdtemp(prefix="p", dir=self.base)); app = home / "app"
        env = dict(os.environ)
        for name, folder in FOLDERS.items():
            env[name] = str(home / folder)
            if inside_real_home(env[name]): refuse(f"{name} is inside the real home")
            Path(env[name]).mkdir(parents=True, exist_ok=True)
        app.mkdir(); (app / "portable.txt").touch()   # portable mode: no Java preferences, no old Keychain entries
        env["DOTNET_CLI_HOME"] = str(home)
        for name in ("DBUS_SESSION_BUS_ADDRESS", "APPIMAGE"): env.pop(name, None)   # Linux's secret service; another way to be portable
        options = {"user.home": home, "java.io.tmpdir": home / "tmp", "java.util.prefs.userRoot": home, "java.util.prefs.systemRoot": home,
                   "jpackage.app-path": app / "Metrolist"}
        given = " ".join([*map(str, command), env.get("JAVA_TOOL_OPTIONS", ""), env.get("_JAVA_OPTIONS", ""), env.get("JDK_JAVA_OPTIONS", "")])
        for name in options:
            if f"-D{name}=" in given: refuse(f"the command sets {name} itself")
        env["JDK_JAVA_OPTIONS"] = " ".join(f"-D{k}={v}" for k, v in options.items())   # read by every `java` that the command starts
        return [*sandbox(self.offline), *map(str, command)], env

    def written(self):
        """What the programs left in their homes, without the homes' own folders."""
        return sorted(str(p.relative_to(self.base)) for p in self.base.rglob("*") if p.is_file() and p.name != "portable.txt" and ".skiko" not in p.parts)

    def close(self):
        """Removes the test homes. True when the real profile changed."""
        after = profile()
        changed = sorted(k for k in self.before.keys() | after.keys() if self.before.get(k) != after.get(k))
        if self.own: shutil.rmtree(self.base, ignore_errors=True)
        if changed:
            print("isolated.py: STOP: the real profile changed during this run. The installed app may have done it:", *changed, sep="\n  ", file=sys.stderr, flush=True)
        return bool(changed)

    def __exit__(self, *error):
        if self.close(): sys.exit(3)


def main():
    args = sys.argv[1:]
    if "--" not in args: sys.exit(__doc__)
    cut = args.index("--"); own, command = args[:cut], args[cut + 1:]
    with Isolation(own[own.index("--home") + 1] if "--home" in own else None, "--offline" in own) as i:
        argv, env = i.program(command)
        code = subprocess.run(argv, env=env).returncode
        if "--list" in own: print("written to the test home:", *(i.written() or ["nothing"]), sep="\n  ", file=sys.stderr)
    sys.exit(code if code >= 0 else 128 - code)


if __name__ == "__main__": main()
