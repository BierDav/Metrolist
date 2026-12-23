package java.util.concurrent.atomic

import kotlinx.atomicfu.atomic

class AtomicInteger(
    initial: Int = 0,
) {
    private val value = atomic(initial)

    fun get(): Int = value.value

    fun set(new: Int) {
        value.value = new
    }

    fun incrementAndGet(): Int = value.incrementAndGet()

    fun getAndIncrement(): Int = value.getAndIncrement()

    fun decrementAndGet(): Int = value.decrementAndGet()

    fun addAndGet(delta: Int): Int = value.addAndGet(delta)
}

class AtomicLong(
    initial: Long = 0,
) {
    private val value = atomic(initial)

    fun get(): Long = value.value

    fun set(new: Long) {
        value.value = new
    }

    fun incrementAndGet(): Long = value.incrementAndGet()

    fun getAndIncrement(): Long = value.getAndIncrement()

    fun addAndGet(delta: Long): Long = value.addAndGet(delta)
}

class AtomicBoolean(
    initial: Boolean = false,
) {
    private val value = atomic(initial)

    fun get(): Boolean = value.value

    fun set(new: Boolean) {
        value.value = new
    }

    fun compareAndSet(
        expected: Boolean,
        new: Boolean,
    ): Boolean = value.compareAndSet(expected, new)

    fun getAndSet(new: Boolean): Boolean = value.getAndSet(new)
}
