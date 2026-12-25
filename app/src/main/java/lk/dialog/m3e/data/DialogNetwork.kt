package lk.dialog.m3e.data

import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

/**
 * Process-wide shared networking and serialization singletons so the UI, Coil image loader,
 * widgets, and Quick Settings tile share a single OkHttp Dispatcher & ConnectionPool with a
 * tight idle eviction window instead of spawning duplicate thread pools.
 */
object DialogNetwork {
    private val connectionPool = ConnectionPool(
        maxIdleConnections = 4,
        keepAliveDuration = 2,
        timeUnit = TimeUnit.MINUTES
    )

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(connectionPool)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    val paymentHttpClient: OkHttpClient = httpClient.newBuilder()
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    val imageHttpClient: OkHttpClient = httpClient.newBuilder()
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    val cacheJson: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
    }

    val secureRandom: SecureRandom = SecureRandom()

    fun evictIdleConnections() {
        runCatching { connectionPool.evictAll() }
    }
}
