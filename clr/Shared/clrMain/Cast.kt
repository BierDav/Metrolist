package com.metrolist.shared.cast

/** Not in this build: it needs Cast's certificates and a receiver. */
internal actual fun authenticateCastReceiver(socket: CastSocket): CastReceiverPolicy =
    throw UnsupportedOperationException("Cast is not available on .NET")

internal actual fun openCastSocket(
    host: String,
    port: Int,
    tls: Boolean,
    connectTimeoutMs: Int,
    readTimeoutMs: Int,
): CastSocket = throw UnsupportedOperationException("Cast is not available on .NET")
