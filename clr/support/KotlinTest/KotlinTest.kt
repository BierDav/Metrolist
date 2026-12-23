// The part of kotlin.test that the test suites here use. DotKt has no kotlin.test.
@file:Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE", "unused")
@file:OptIn(kotlin.contracts.ExperimentalContracts::class)

package kotlin.test

import kotlin.contracts.contract
import kotlin.reflect.KClass

@Target(AnnotationTarget.FUNCTION) annotation class Test
@Target(AnnotationTarget.FUNCTION) annotation class BeforeTest
@Target(AnnotationTarget.FUNCTION) annotation class AfterTest
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION) annotation class Ignore

private fun prefix(message: String?) = if (message == null) "" else "$message. "

fun fail(message: String? = null): Nothing = throw AssertionError(message ?: "")
fun fail(message: String? = null, cause: Throwable? = null): Nothing = throw AssertionError(message ?: "", cause)

fun assertTrue(actual: Boolean, message: String? = null) {
    contract { returns() implies actual }
    if (!actual) fail(message ?: "Expected value to be true.")
}
inline fun assertTrue(message: String? = null, block: () -> Boolean) = assertTrue(block(), message)
fun assertFalse(actual: Boolean, message: String? = null) {
    contract { returns() implies (!actual) }
    if (actual) fail(message ?: "Expected value to be false.")
}
inline fun assertFalse(message: String? = null, block: () -> Boolean) = assertFalse(block(), message)

fun <T> assertEquals(expected: T, actual: T, message: String? = null) {
    if (expected != actual) fail("${prefix(message)}Expected <$expected>, actual <$actual>.")
}
fun assertEquals(expected: Double, actual: Double, absoluteTolerance: Double, message: String? = null) {
    if (expected.toBits() != actual.toBits() && !(kotlin.math.abs(expected - actual) <= absoluteTolerance))
        fail("${prefix(message)}Expected <$expected> with absolute tolerance <$absoluteTolerance>, actual <$actual>.")
}
fun assertEquals(expected: Float, actual: Float, absoluteTolerance: Float, message: String? = null) {
    if (expected.toBits() != actual.toBits() && !(kotlin.math.abs(expected - actual) <= absoluteTolerance))
        fail("${prefix(message)}Expected <$expected> with absolute tolerance <$absoluteTolerance>, actual <$actual>.")
}
fun <T> assertNotEquals(illegal: T, actual: T, message: String? = null) {
    if (illegal == actual) fail("${prefix(message)}Illegal value: <$actual>.")
}
fun <T> assertSame(expected: T, actual: T, message: String? = null) {
    if (expected !== actual) fail("${prefix(message)}Expected <$expected>, actual <$actual> is not same.")
}
fun <T> assertNotSame(illegal: T, actual: T, message: String? = null) {
    if (illegal === actual) fail("${prefix(message)}Expected not same as <$actual>.")
}

fun <T : Any> assertNotNull(actual: T?, message: String? = null): T {
    contract { returns() implies (actual != null) }
    if (actual == null) fail(message ?: "Expected value to be not null.")
    return actual
}
inline fun <T : Any, R> assertNotNull(actual: T?, message: String? = null, block: (T) -> R) {
    contract { returns() implies (actual != null) }
    if (actual == null) fail(message ?: "Expected value to be not null.")
    block(actual)
}
fun assertNull(actual: Any?, message: String? = null) {
    if (actual != null) fail("${prefix(message)}Expected value to be null, but was: <$actual>.")
}

inline fun <reified T> assertIs(value: Any?, message: String? = null): T {
    contract { returns() implies (value is T) }
    if (value !is T) fail("${if (message == null) "" else "$message. "}Expected value to be of type <${T::class}>, actual <$value>.")
    return value
}
inline fun <reified T> assertIsNot(value: Any?, message: String? = null) {
    if (value is T) fail("${if (message == null) "" else "$message. "}Expected value to not be of type <${T::class}>.")
}

fun <T> assertContains(iterable: Iterable<T>, element: T, message: String? = null) {
    if (!iterable.contains(element)) fail("${prefix(message)}Expected the collection to contain the element.\nCollection <$iterable>, element <$element>.")
}
fun <K, V> assertContains(map: Map<K, V>, key: K, message: String? = null) {
    if (!map.containsKey(key)) fail("${prefix(message)}Expected the map to contain the key.\nMap <$map>, key <$key>.")
}
fun assertContains(charSequence: CharSequence, other: CharSequence, ignoreCase: Boolean = false, message: String? = null) {
    if (!charSequence.contains(other, ignoreCase)) fail("${prefix(message)}Expected the char sequence to contain the substring.\nCharSequence <$charSequence>, substring <$other>.")
}
fun assertContains(charSequence: CharSequence, regex: Regex, message: String? = null) {
    if (!charSequence.contains(regex)) fail("${prefix(message)}Expected the char sequence to contain the regular expression.")
}

private fun compare(message: String?, expected: List<Any?>?, actual: List<Any?>?) {
    if (expected == null || actual == null) {
        if ((expected == null) != (actual == null)) fail("${prefix(message)}Expected <$expected>, actual <$actual>.")
        return
    }
    val n = minOf(expected.size, actual.size)
    var i = 0
    while (i < n) {
        if (expected[i] != actual[i]) fail("${prefix(message)}Elements differ at index $i. Expected <${expected[i]}>, actual <${actual[i]}>.")
        i++
    }
    if (expected.size != actual.size) fail("${prefix(message)}Expected size <${expected.size}>, actual size <${actual.size}>.")
}
fun <T> assertContentEquals(expected: Iterable<T>?, actual: Iterable<T>?, message: String? = null) = compare(message, expected?.toList(), actual?.toList())
fun <T> assertContentEquals(expected: Array<T>?, actual: Array<T>?, message: String? = null) = compare(message, expected?.toList(), actual?.toList())
fun assertContentEquals(expected: ByteArray?, actual: ByteArray?, message: String? = null) = compare(message, expected?.toList(), actual?.toList())
fun assertContentEquals(expected: ShortArray?, actual: ShortArray?, message: String? = null) = compare(message, expected?.toList(), actual?.toList())
fun assertContentEquals(expected: IntArray?, actual: IntArray?, message: String? = null) = compare(message, expected?.toList(), actual?.toList())
fun assertContentEquals(expected: LongArray?, actual: LongArray?, message: String? = null) = compare(message, expected?.toList(), actual?.toList())
fun assertContentEquals(expected: FloatArray?, actual: FloatArray?, message: String? = null) = compare(message, expected?.toList(), actual?.toList())
fun assertContentEquals(expected: DoubleArray?, actual: DoubleArray?, message: String? = null) = compare(message, expected?.toList(), actual?.toList())
fun assertContentEquals(expected: CharArray?, actual: CharArray?, message: String? = null) = compare(message, expected?.toList(), actual?.toList())
fun assertContentEquals(expected: BooleanArray?, actual: BooleanArray?, message: String? = null) = compare(message, expected?.toList(), actual?.toList())

inline fun assertFails(block: () -> Any?): Throwable = assertFails(null, block)
inline fun assertFails(message: String?, block: () -> Any?): Throwable {
    var caught: Throwable? = null
    // DotKt 78. Discarding an inlined conditional with a Unit call in one arm emits a stack underflow.
    try {
        @Suppress("UNUSED_VARIABLE")
        val result = block()
    } catch (e: Throwable) { caught = e }
    if (caught == null) fail("${if (message == null) "" else "$message. "}Expected an exception to be thrown, but was completed successfully.")
    return caught
}
@PublishedApi
internal fun unexpected(message: String?, type: String, caught: Throwable): Nothing =
    throw AssertionError("${if (message == null) "" else "$message. "}Expected an exception of $type to be thrown, but was $caught", caught)

inline fun <reified T : Throwable> assertFailsWith(message: String? = null, block: () -> Any?): T {
    val caught = assertFails(message, block)
    if (caught is T) return caught
    unexpected(message, T::class.toString(), caught)
}
fun <T : Throwable> assertFailsWith(exceptionClass: KClass<T>, block: () -> Any?): T = assertFailsWith(exceptionClass, null, block)
@Suppress("UNCHECKED_CAST")
fun <T : Throwable> assertFailsWith(exceptionClass: KClass<T>, message: String?, block: () -> Any?): T {
    val caught = assertFails(message, block)
    if (exceptionClass.isInstance(caught)) return caught as T
    unexpected(message, exceptionClass.toString(), caught)
}
inline fun <T> expect(expected: T, block: () -> T) = assertEquals(expected, block())
inline fun <T> expect(expected: T, message: String?, block: () -> T) = assertEquals(expected, block(), message)
