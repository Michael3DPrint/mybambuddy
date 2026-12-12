package io.github.michael3dprint.mybambuddy.data.net

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ReadRetryInterceptorTest {
    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient
    private val pauses = mutableListOf<Long>()

    @Before
    fun setUp() {
        server = MockWebServer().also { it.start() }
        client = OkHttpClient.Builder()
            .retryOnConnectionFailure(false)
            .readTimeout(500, TimeUnit.MILLISECONDS)
            .addInterceptor(ReadRetryInterceptor(pause = { pauses += it }))
            .addNetworkInterceptor(SentMarkerInterceptor())
            .build()
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `a read that is dropped by the network is repeated once and succeeds`() {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
        server.enqueue(MockResponse().setBody("ok"))
        val response = client.newCall(Request.Builder().url(server.url("/x")).build()).execute()
        assertEquals("ok", response.body.string())
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `a write that is dropped is never repeated`() {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
        server.enqueue(MockResponse().setBody("should not be reached"))
        val request = Request.Builder().url(server.url("/x")).post("{}".toRequestBody()).build()
        val failed = runCatching { client.newCall(request).execute() }
        assertTrue(failed.isFailure)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `a timeout is not retried`() {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        server.enqueue(MockResponse().setBody("late"))
        val failed = runCatching { client.newCall(Request.Builder().url(server.url("/x")).build()).execute() }
        assertTrue(failed.isFailure)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `an error status is returned as is and not retried`() {
        server.enqueue(MockResponse().setResponseCode(500))
        server.enqueue(MockResponse().setBody("ok"))
        val response = client.newCall(Request.Builder().url(server.url("/x")).build()).execute()
        assertEquals(500, response.code)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `a read that fails before it is sent is repeated twice with the pauses and then fails`() {
        val dead = MockWebServer().also { it.start() }
        val url = dead.url("/x")
        dead.shutdown()
        val failed = runCatching { client.newCall(Request.Builder().url(url).build()).execute() }
        assertTrue(failed.isFailure)
        assertEquals(listOf(1_000L, 2_000L), pauses)
    }

    @Test
    fun `a write that fails before it is sent is never repeated`() {
        val dead = MockWebServer().also { it.start() }
        val url = dead.url("/x")
        dead.shutdown()
        val request = Request.Builder().url(url).post("{}".toRequestBody()).build()
        assertTrue(runCatching { client.newCall(request).execute() }.isFailure)
        assertTrue(pauses.isEmpty())
    }

    @Test
    fun `a read that is dropped three times after it was sent fails after three tries and no pause`() {
        repeat(3) { server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST)) }
        assertTrue(runCatching { client.newCall(Request.Builder().url(server.url("/x")).build()).execute() }.isFailure)
        assertEquals(3, server.requestCount)
        assertTrue(pauses.isEmpty())
    }

    @Test
    fun `a read dropped twice after it was sent is repeated twice and then succeeds`() {
        repeat(2) { server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST)) }
        server.enqueue(MockResponse().setBody("ok"))
        val response = client.newCall(Request.Builder().url(server.url("/x")).build()).execute()
        assertEquals("ok", response.body.string())
        assertEquals(3, server.requestCount)
    }
}
