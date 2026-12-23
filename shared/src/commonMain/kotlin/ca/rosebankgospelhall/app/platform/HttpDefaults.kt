package ca.rosebankgospelhall.app.platform

import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout

/** Same time limits as earlier versions: 15 seconds to connect, 25 seconds to read. */
internal fun HttpClientConfig<*>.appDefaults() {
    expectSuccess = false
    followRedirects = true
    install(HttpTimeout) {
        connectTimeoutMillis = 15_000
        socketTimeoutMillis = 25_000
        requestTimeoutMillis = 60_000
    }
}
