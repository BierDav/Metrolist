package com.metrolist.shared.deviceconnect

import com.metrolist.shared.network.HttpFailureLog
import io.ktor.client.HttpClient
import io.ktor.client.engine.dotnet.Dotnet
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.websocket.FrameTooBigException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import Metro.Crypto
import Metro.DeviceLink
import Metro.DeviceServer

actual object DeviceCrypto {
    actual fun generateEcKeyPair(): EcKeyPair {
        val keys = Crypto.NewKeyPair()
        return EcKeyPair(publicKeyUncompressed = keys[0], privateKeyPkcs8 = keys[1])
    }

    actual fun deriveSharedSecret(
        privateKeyPkcs8: ByteArray,
        peerPublicUncompressed: ByteArray,
    ): ByteArray = Crypto.SharedSecret(privateKeyPkcs8, peerPublicUncompressed)

    actual fun hkdfSha256(
        ikm: ByteArray,
        salt: ByteArray?,
        info: ByteArray,
    ): ByteArray = hmacSha256(hmacSha256(salt ?: ByteArray(32), ikm), info + byteArrayOf(1))

    actual fun aesGcmEncrypt(
        key: ByteArray,
        plaintext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray = Crypto.Encrypt(key, plaintext, associatedData)

    actual fun aesGcmDecrypt(
        key: ByteArray,
        data: ByteArray,
        associatedData: ByteArray,
    ): ByteArray {
        require(data.size > 12) { "ciphertext too short" }
        return Crypto.Decrypt(key, data, associatedData)
    }

    actual fun hmacSha256(
        key: ByteArray,
        data: ByteArray,
    ): ByteArray = Crypto.Hmac(key, data)

    actual fun sha256(data: ByteArray): ByteArray = Crypto.Sha256(data)

    actual fun secureRandomBytes(n: Int): ByteArray = Crypto.Random(n)
}

actual fun getDeviceModelString(): String = System.Environment.MachineName

internal actual fun getDefaultDeviceName(): String = System.Environment.MachineName

internal actual fun getLocalIpV4Addresses(): List<String> = Metro.Host.Addresses.split(' ').filter(String::isNotEmpty)

actual fun createDeviceConnectHttpClient(): HttpClient =
    HttpClient(Dotnet) {
        install(HttpFailureLog)
        install(WebSockets) { maxFrameSize = DEVICE_CONNECT_MAX_FRAME_BYTES }
        install(HttpTimeout) {
            connectTimeoutMillis = 10_000
            requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
            socketTimeoutMillis = 30_000
        }
    }

/** Finds nobody: the JVM uses JmDNS, and there is no such library for .NET in this build. */
actual class DeviceDiscoveryController actual constructor(
    context: Any,
    private val onError: (message: String, throwable: Throwable?) -> Unit,
    private val onClosed: () -> Unit,
    onFailure: () -> Unit,
) {
    actual fun registerService(
        deviceId: String,
        deviceName: String,
        port: Int,
        deviceType: DeviceConnectDeviceType,
    ) = onError("Discovery is not available on .NET", null)

    actual suspend fun unregisterService() = Unit

    actual fun startDiscovery(
        onFound: (DiscoveredDevice) -> Unit,
        onLost: (DiscoveredDevice) -> Unit,
    ) = onError("Discovery is not available on .NET", null)

    actual suspend fun stopDiscovery() = Unit

    actual suspend fun close() = onClosed()
}

/** Over Metro.DeviceServer, because ktor's server has no port to .NET. */
actual class LocalDeviceServer actual constructor() {
    private var running: Pair<DeviceServer, CoroutineScope>? = null

    actual fun start(
        port: Int,
        onFailure: (Throwable) -> Unit,
        onChannel: suspend (DeviceChannel) -> Unit,
    ): Int {
        stop()
        val server = DeviceServer(port)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        running = server to scope
        scope.launch {
            try {
                while (true) {
                    val link = server.Accept().await() ?: break
                    launch { serve(link, onChannel) }
                }
            } catch (error: Exception) {
                if (running?.first === server) onFailure(error)
            }
        }
        return server.Port
    }

    private suspend fun serve(
        link: DeviceLink,
        onChannel: suspend (DeviceChannel) -> Unit,
    ) {
        if (!link.Open().await()) return
        try {
            onChannel(ServerDeviceChannel(link))
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // As on the JVM, a failure ends this link and not the server.
        } finally {
            withContext(NonCancellable) { link.Close().await() }
        }
    }

    actual fun stop() {
        val (server, scope) = running ?: return
        running = null
        server.Dispose()
        scope.cancel()
    }

    private class ServerDeviceChannel(
        private val link: DeviceLink,
    ) : DeviceChannel {
        override val remoteHost: String? = link.RemoteHost

        override val incoming =
            flow {
                while (true) {
                    val text =
                        try {
                            link.Receive(DEVICE_CONNECT_MAX_FRAME_BYTES.toInt()).await()
                        } catch (_: System.IO.InvalidDataException) {
                            throw FrameTooBigException(DEVICE_CONNECT_MAX_FRAME_BYTES + 1)
                        }
                    emit(text ?: break)
                }
            }

        override suspend fun send(text: String) {
            link.Send(text).await()
        }

        override suspend fun close() {
            link.Close().await()
        }
    }
}
