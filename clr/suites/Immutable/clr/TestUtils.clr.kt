package tests

import kotlin.test.assertEquals

// .NET throws two classes for a wrong index, see 74 in the bug table.
private fun type(value: Any?): Any? = if (value is System.ArgumentOutOfRangeException) System.IndexOutOfRangeException::class else if (value == null) null else value::class
actual fun assertTypeEquals(expected: Any?, actual: Any?) { assertEquals(type(expected), type(actual)) }
actual val currentPlatform: TestPlatform get() = TestPlatform.Native
actual object NForAlgorithmComplexity {
    actual val O_N: Int = 100_000
    actual val O_NlogN: Int = 20_000
    actual val O_NN: Int = 1_000
    actual val O_NNlogN: Int = 500
}
