package com.metrolist.shared.network

import com.metrolist.shared.youtube.playback.ExtractionHttpCooldown
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.dotnet.Dotnet
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

actual val sharedHttpTransportHandlesFailures: Boolean = false

actual fun Throwable.isHttpTransportException(): Boolean = false

/** Tests and the scene runner put their own engine here before anything asks for a client; no request leaves the computer then. */
var sharedHttpEngine: HttpClientEngine? = null

actual fun createHttpClient(): HttpClient =
    HttpClient(sharedHttpEngine ?: Dotnet.create()) {
        install(HttpFailureLog)
        install(ExtractionHttpCooldown)
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    explicitNulls = false
                },
            )
        }
        install(WebSockets)
        install(ContentEncoding) {
            gzip(0.9F)
            deflate(0.8F)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 30_000
        }
        expectSuccess = false
    }
