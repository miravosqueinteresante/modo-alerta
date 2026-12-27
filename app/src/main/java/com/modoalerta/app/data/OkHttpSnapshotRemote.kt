package com.modoalerta.app.data

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

class OkHttpSnapshotRemote(
    baseUrl: String,
    private val client: OkHttpClient = defaultClient(),
    private val clock: () -> Long = System::currentTimeMillis,
    private val requireHttps: Boolean = true,
) : SnapshotRemote {
    private val parsedBase = baseUrl.toHttpUrlOrNull()
        ?: throw IllegalArgumentException("URL de snapshot inválida")

    init {
        if (requireHttps && !parsedBase.isHttps) {
            throw IllegalArgumentException("SNAPSHOT_URL debe ser https")
        }
    }

    override suspend fun fetch(): String = withContext(Dispatchers.IO) {
        val requestUrl = parsedBase.newBuilder()
            .addQueryParameter("v", clock().toString())
            .build()
        val request = Request.Builder()
            .url(requestUrl)
            .header("Cache-Control", "no-cache")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            if (requireHttps && !response.request.url.isHttps) {
                throw IOException("Redirección a URL no HTTPS")
            }
            val source = response.body.source()
            source.request(MAX_SNAPSHOT_BYTES + 1L)
            val buffer = source.buffer
            if (buffer.size > MAX_SNAPSHOT_BYTES) {
                throw IOException("Snapshot supera 2 MB")
            }
            buffer.readUtf8()
        }
    }

    companion object {
        const val MAX_SNAPSHOT_BYTES: Long = 2L * 1024L * 1024L

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
