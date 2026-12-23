package java.util.concurrent

/** Only what the tests call. */
class ConcurrentLinkedQueue<T> : AbstractMutableCollection<T>() {
    private val items = ArrayDeque<T>()

    override val size: Int get() = synchronized(items) { items.size }

    override fun add(element: T): Boolean = synchronized(items) { items.add(element) }

    override fun iterator(): MutableIterator<T> = synchronized(items) { items.toMutableList() }.iterator()

    override fun clear() = synchronized(items) { items.clear() }

    fun poll(): T? = synchronized(items) { items.removeFirstOrNull() }
}

private inline fun <R> synchronized(
    lock: Any,
    block: () -> R,
): R {
    System.Threading.Monitor.Enter(lock)
    try {
        return block()
    } finally {
        System.Threading.Monitor.Exit(lock)
    }
}
