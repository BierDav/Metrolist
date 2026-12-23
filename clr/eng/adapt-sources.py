#!/usr/bin/env python3
"""Writes changed copies of files from repositories that this build only reads to artifacts/adapted/. Each change names the DotKt bug (the
number in tests/retest/README.md of BierDav/dotkt, branch clr/retest-0.9.41) and fails when the text it replaces is gone."""
from pathlib import Path
CLR = Path(__file__).resolve().parent.parent
CHANGES = {
    # DotKt 69: a narrower type for a property that a base class from another assembly takes from an interface. Declaring it once more in between works.
    "external/ktor/ktor-client/ktor-client-mock/common/src/io/ktor/client/engine/mock/MockEngine.kt": ("ktor/MockEngine.kt", [
        (') : HttpClientEngineBase("ktor-mock") {', ") : MockEngineBase() {"),
        ("private val SCHEME_PATTERN", 'public abstract class MockEngineBase : HttpClientEngineBase("ktor-mock") {\n    abstract override val config: HttpClientEngineConfig\n}\n\nprivate val SCHEME_PATTERN')]),
    # Not a bug: the interface is internal to coroutines, and .NET enforces that. It only words a message.
    "external/kotlinx.coroutines/kotlinx-coroutines-test/common/src/TestDispatcher.kt": ("coroutines-test/TestDispatcher.kt", [
        ("CoroutineDispatcher(), Delay, DelayWithTimeoutDiagnostics {", "CoroutineDispatcher(), Delay {"),
        ("    public override fun timeoutMessage(", "    public fun timeoutMessage(")]),
}
for source, (target, changes) in CHANGES.items():
    text = (CLR / source).read_text()
    for old, new in changes:
        assert text.count(old) == 1, f"{source}: {old!r} is there {text.count(old)} times"
        text = text.replace(old, new)
    out = CLR / "artifacts/adapted" / target
    out.parent.mkdir(parents=True, exist_ok=True)
    if not out.exists() or out.read_text() != text: out.write_text(text)
