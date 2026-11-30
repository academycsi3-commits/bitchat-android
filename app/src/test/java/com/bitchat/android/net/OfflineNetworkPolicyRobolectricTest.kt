package com.bitchat.android.net

import mockwebserver3.MockWebServer
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

// OkHttp's Android build needs Android platform classes, so this runs under Robolectric.
@RunWith(RobolectricTestRunner::class)
class OfflineNetworkPolicyRobolectricTest {

    private val server = MockWebServer()
    private var previousPolicy = false

    @Before
    fun setUp() {
        previousPolicy = NetworkPolicy.offlineOnly
        NetworkPolicy.offlineOnly = true
        OkHttpProvider.reset()
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
        NetworkPolicy.offlineOnly = previousPolicy
        OkHttpProvider.reset()
    }

    @Test
    fun `offline build blocks http requests before any connection`() {
        val request = Request.Builder().url(server.url("/relays.csv")).build()

        assertThrows(OfflineModeException::class.java) {
            OkHttpProvider.httpClient().newCall(request).execute().close()
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `offline build blocks websocket relay connections`() {
        val failure = AtomicReference<Throwable?>(null)
        val done = CountDownLatch(1)
        val request = Request.Builder().url(server.url("/").toString().replace("http", "ws")).build()

        OkHttpProvider.webSocketClient().newWebSocket(request, object : WebSocketListener() {
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                failure.set(t)
                done.countDown()
            }

            override fun onOpen(webSocket: WebSocket, response: Response) {
                done.countDown()
            }
        })

        assertTrue("websocket callback not received", done.await(5, TimeUnit.SECONDS))
        assertTrue(failure.get() is OfflineModeException)
        assertEquals(0, server.requestCount)
    }
}
