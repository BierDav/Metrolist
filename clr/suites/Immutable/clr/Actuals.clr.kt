package kotlinx.collections.immutable.internal

internal actual inline fun assert(condition: () -> Boolean) { if (!condition()) throw AssertionError("Assertion failed") }
