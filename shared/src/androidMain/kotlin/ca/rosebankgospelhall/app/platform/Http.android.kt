package ca.rosebankgospelhall.app.platform

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

internal actual fun createHttpClient(): HttpClient = HttpClient(OkHttp) { appDefaults() }

internal actual val platformTag: String = "Android"
