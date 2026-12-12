package io.github.michael3dprint.mybambuddy.data.net

import io.github.michael3dprint.mybambuddy.data.api.ApiClient
import io.github.michael3dprint.mybambuddy.data.api.CameraApi
import io.github.michael3dprint.mybambuddy.util.CoilImageLoaderFactory
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The real client wiring of design 64: the sent marker is installed, writes keep their 10 s connect limit and the camera client does not retry. */
class ClientWiringTest {
    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient

    @Before
    fun setUp() {
        server = MockWebServer().also { it.start() }
        val url = server.url("/").toString().trimEnd('/')
        client = ApiClient.createOkHttpClient(serverUrlProvider = { url }, apiKeyProvider = { "k" })
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `the shared client has the sent marker and the retry`() {
        assertTrue(client.networkInterceptors.any { it is SentMarkerInterceptor })
        assertTrue(client.interceptors.any { it is ReadRetryInterceptor })
    }

    @Test
    fun `the shared client closes an idle connection before the server's five seconds`() {
        server.enqueue(MockResponse().setBody("ok"))
        client.newCall(Request.Builder().url(server.url("/api/v1/x")).build()).execute().use { it.body.string() }
        assertEquals(1, client.connectionPool.connectionCount())
        Thread.sleep(3_600)
        assertEquals(0, client.connectionPool.connectionCount())
    }

    @Test
    fun `the client's own connect limit stays 10 seconds so a write keeps it`() {
        assertEquals(10_000, client.connectTimeoutMillis)
    }

    @Test
    fun `a read timeout after sending is not repeated on the shared client`() {
        val short = client.newBuilder().readTimeout(300, TimeUnit.MILLISECONDS).build()
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        server.enqueue(MockResponse().setBody("late"))
        assertTrue(runCatching { short.newCall(Request.Builder().url(server.url("/api/v1/x")).build()).execute() }.isFailure)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `a write dropped after sending is not repeated on the shared client`() {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
        server.enqueue(MockResponse().setBody("no"))
        val post = Request.Builder().url(server.url("/api/v1/x")).post("{}".toRequestBody()).build()
        assertTrue(runCatching { client.newCall(post).execute() }.isFailure)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `the camera client holds no read retry and keeps the sent marker`() {
        val camera = CoilImageLoaderFactory.createCameraClient(
            client,
            object : CameraApi {
                override suspend fun getCameraStreamToken() = error("not used")
            },
        )
        assertFalse(camera.interceptors.any { it is ReadRetryInterceptor })
        assertTrue(camera.networkInterceptors.any { it is SentMarkerInterceptor })
    }
}
