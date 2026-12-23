package ca.rosebankgospelhall.app.platform

import io.ktor.client.HttpClient

/** The HTTP client for this phone (OkHttp on Android, the system networking on iPhone). */
internal expect fun createHttpClient(): HttpClient

/** Added to the app's User-Agent, for example "Android" or "iOS". */
internal expect val platformTag: String
