package com.modoalerta.app

import com.modoalerta.app.data.OkHttpSnapshotRemote
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class OkHttpSnapshotRemoteTest {
    private lateinit var server: MockWebServer

    private fun readResource(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream(name)) { "missing $name" }
            .bufferedReader()
            .use { it.readText() }

    private fun client(readTimeoutMs: Long = 1000L): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
        .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
        .callTimeout(readTimeoutMs + 500L, TimeUnit.MILLISECONDS)
        .build()

    private fun remote(
        readTimeoutMs: Long = 1000L,
        requireHttps: Boolean = false,
    ): OkHttpSnapshotRemote {
        val url = server.url("/snapshot.json").toString()
        return OkHttpSnapshotRemote(
            baseUrl = url,
            client = client(readTimeoutMs),
            clock = { 123L },
            requireHttps = requireHttps,
        )
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `successful fetch returns body and sends cache busting headers`() = runBlocking {
        val body = readResource("snapshot_valid.json")
        server.enqueue(MockResponse.Builder().code(200).body(body).build())

        val result = remote().fetch()

        assertEquals(body, result)
        val request = server.takeRequest()
        assertEquals("123", request.url.queryParameter("v"))
        assertTrue(request.headers["Cache-Control"]?.contains("no-cache") == true)
    }

    @Test
    fun `non successful status throws IOException`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(404).body("not found").build())
        try {
            remote().fetch()
            fail("expected IOException")
        } catch (expected: IOException) {
            assertTrue(expected.message!!.contains("404"))
        }
    }

    @Test
    fun `body over two megabytes throws IOException`() = runBlocking {
        val tooBig = "x".repeat(2 * 1024 * 1024 + 1)
        server.enqueue(MockResponse.Builder().code(200).body(tooBig).build())
        try {
            remote(readTimeoutMs = 5000L).fetch()
            fail("expected IOException")
        } catch (expected: IOException) {
            assertTrue(expected.message!!.contains("2 MB"))
        }
    }

    @Test
    fun `timeout throws IOException`() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("{}")
                .headersDelay(2, TimeUnit.SECONDS)
                .build(),
        )
        try {
            remote(readTimeoutMs = 150L).fetch()
            fail("expected IOException")
        } catch (expected: IOException) {
            assertTrue(expected.message!!.isNotBlank())
        }
    }

    @Test
    fun `http base url is rejected when https is required`() {
        try {
            OkHttpSnapshotRemote(baseUrl = "http://example.com/snapshot.json")
            fail("expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("https"))
        }
    }

    @Test
    fun `https base url is accepted when https is required`() {
        OkHttpSnapshotRemote(baseUrl = "https://example.com/snapshot.json")
    }
}
