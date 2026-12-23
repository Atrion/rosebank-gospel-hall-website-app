package ca.rosebankgospelhall.app.platform

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin

internal actual fun createHttpClient(): HttpClient = HttpClient(Darwin) { appDefaults() }

internal actual val platformTag: String = "iOS"
