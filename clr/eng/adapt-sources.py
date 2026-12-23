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
    # DotKt 14 (fixed in 0.9.42-beta1, not in build 6): a class that implements ComparableTimeMark. Nothing here uses asTimeSource().
    "external/datetime/core/common/src/Clock.kt": ("datetime/Clock.kt", [
        ("@ExperimentalTime\nprivate class InstantTimeMark", "/*\nprivate class InstantTimeMark"),
        ("            instant1 - instant2\n    }\n}\n", "            instant1 - instant2\n    }\n}\n*/\n"),
        ("InstantTimeMark(now(), this@asTimeSource)", 'TODO("DotKt 14")')]),
    # DotKt 88: a suspend lambda in a crossinline lambda, here `onDispose { scope.launch { } }`.
    "external/maven/reorderable/commonMain/sh/calvin/reorderable/draggable.kt": ("reorderable/draggable.kt", [
        ("""        onDispose {
            if (dragStarted) {
                dragInteractionStart?.also {
                    coroutineScope.launch {
                        interactionSource?.emit(DragInteraction.Cancel(it))
                    }
                }
""", """        onDispose {
            if (dragStarted) {
                dragInteractionStart?.also { coroutineScope.emitCancel(interactionSource, it) }
""")], """
private fun kotlinx.coroutines.CoroutineScope.emitCancel(source: MutableInteractionSource?, start: DragInteraction.Start) {
    launch { source?.emit(DragInteraction.Cancel(start)) }
}
"""),
    # DotKt 68: `nullableChar in 'a'..'b'` compares a boxed Char.
    "external/glyphmind-0.2.0/src/commonMain/kotlin/meow/nyx/glyphmind/HangulRomanizer.kt": ("glyphmind-0.2.0/HangulRomanizer.kt", [
        ("text.getOrNull(index) in", "(text.getOrNull(index) ?: '\\u0000') in", 2)]),
    # Not a bug: String.toLowerCase() is an error since Kotlin 2.1.
    **{f"external/maven/markdown/commonMain/org/intellij/markdown/{f}": ("markdown/" + f.rsplit("/", 1)[1], [("tagName.toLowerCase()", "tagName.lowercase()")])
       for f in ("lexer/_MarkdownLexer.kt", "flavours/space/lexer/_SFMLexer.kt", "flavours/gfm/lexer/_GFMLexer.kt")},
}
for source, (target, changes, *more) in CHANGES.items():
    text = (CLR / source).read_text()
    for old, new, *count in changes:
        assert text.count(old) == (count or [1])[0], f"{source}: {old!r} is there {text.count(old)} times"
        text = text.replace(old, new)
    text += "".join(more)
    out = CLR / "artifacts/adapted" / target
    out.parent.mkdir(parents=True, exist_ok=True)
    if not out.exists() or out.read_text() != text: out.write_text(text)
