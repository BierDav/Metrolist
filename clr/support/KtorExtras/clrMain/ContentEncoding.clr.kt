package io.ktor.client.plugins.compression

import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders

/** As on the JVM: decode whenever the header is there. */
internal actual fun shouldDecode(response: HttpResponse): Boolean = response.headers[HttpHeaders.ContentEncoding] != null
