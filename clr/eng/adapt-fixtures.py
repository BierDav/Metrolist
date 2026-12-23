#!/usr/bin/env python3
"""quackjs' own fixture loader (src/jvmTest) with .NET's file, gzip and hash functions in place of Java's: adapt-fixtures.py <quackjs root> <out.kt>"""
import re, sys
from pathlib import Path
source = (Path(sys.argv[1]) / "src/jvmTest/kotlin/meow/nyx/quackjs/verification/PlayerFixtures.kt").read_text()
def swap(old, new):
    global source
    assert source.count(old) == 1, old
    source = source.replace(old, new)
source = re.sub(r"^import java.*\n", "", source, flags=re.M)
swap('Path.of(System.getProperty("quackjs.fixtures", "fixtures"))', '(System.Environment.GetEnvironmentVariable("QUACKJS_FIXTURES") ?: "fixtures")')
swap("Files.readString(directory.resolve(name))", "readText(directory + \"/\" + name)")
swap("directory.resolve(name)", "directory + \"/\" + name")
swap("GZIPInputStream(Files.newInputStream(path)).bufferedReader(Charsets.UTF_8).use { it.readText() }", "readGzip(path)")
swap("Files.readString(path)", "readText(path)")
swap("source.toByteArray(Charsets.UTF_8)", "source.encodeToByteArray()")
start = source.index("internal fun sha256("); end = source.index("internal fun JsonObject.text")
source = source[:start] + """internal fun sha256(text: String): String = System.Convert.ToHexString(System.Security.Cryptography.SHA256.HashData(text.encodeToByteArray().asUByteArray())).lowercase()
private fun readText(path: String): String { val text: String = System.IO.File.ReadAllText(path); return text }
private fun readGzip(path: String): String {
    val reader = System.IO.StreamReader(System.IO.Compression.GZipStream(System.IO.File.OpenRead(path), System.IO.Compression.CompressionMode.Decompress))
    val text: String = reader.ReadToEnd()
    reader.Dispose()
    return text
}

""" + source[end:]
out = Path(sys.argv[2]); out.parent.mkdir(parents=True, exist_ok=True); out.write_text(source)
