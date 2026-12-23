package okio

/** Compresses everything when it is closed. */
class GzipSink(
    sink: Sink,
) : Sink {
    private val target = sink.buffer()
    private val pending = Buffer()
    private var closed = false

    override fun write(
        source: Buffer,
        byteCount: Long,
    ) = pending.write(source, byteCount)

    override fun flush() = Unit

    override fun timeout(): Timeout = target.timeout()

    override fun close() {
        if (closed) return
        closed = true
        target.write(Metro.Bytes.Gzip(pending.readByteArray()))
        target.close()
    }
}

/** Reads the whole source first; no more than [MAX_SIZE] bytes come out. */
class GzipSource(
    source: Source,
) : Source {
    private val source = source.buffer()
    private val plain by lazy { Buffer().write(Metro.Bytes.Gunzip(this.source.readByteArray(), MAX_SIZE)) }

    override fun read(
        sink: Buffer,
        byteCount: Long,
    ): Long = plain.read(sink, byteCount)

    override fun timeout(): Timeout = source.timeout()

    override fun close() = source.close()

    private companion object {
        const val MAX_SIZE = 64 * 1024 * 1024
    }
}
