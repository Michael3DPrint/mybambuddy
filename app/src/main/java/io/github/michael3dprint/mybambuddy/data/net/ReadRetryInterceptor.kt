package io.github.michael3dprint.mybambuddy.data.net

import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Repeats a read (GET or HEAD) that the network drops, and nothing else (design 64). The client turns OkHttp's own retry off so a
 * control command can never be sent twice; this puts back the recovery for requests that are safe to repeat.
 *
 * - A read that failed before it was sent (the connection could not be made, including a connect timeout) is repeated up to
 *   [ReadRetryPolicy.MAX_REPEATS] times after short pauses. A read gets the shorter connect limit [ReadRetryPolicy.READ_CONNECT_MS].
 * - A read that failed after it was sent is repeated up to [ReadRetryPolicy.MAX_DROPPED_REPEATS] times at once if the connection was dropped (a keep-alive the server had closed),
 *   and never after a timeout, because the server may be slow and a repeat doubles the wait.
 *
 * It needs [SentMarkerInterceptor] on the same client as a network interceptor, and sits closest to the network among the application
 * interceptors so it only ever sees network failures.
 */
class ReadRetryInterceptor(private val pause: (Long) -> Unit = { Thread.sleep(it) }) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        if (!ReadRetryPolicy.isRead(original.method)) return chain.proceed(original)
        var repeats = 0
        var droppedRepeats = 0
        while (true) {
            val marker = SentMarker()
            val request = original.newBuilder().tag(SentMarker::class.java, marker).build()
            try {
                return chain.withConnectTimeout(ReadRetryPolicy.READ_CONNECT_MS, TimeUnit.MILLISECONDS).proceed(request)
            } catch (e: IOException) {
                if (chain.call().isCanceled()) throw e
                if (marker.reached) {
                    if (e is InterruptedIOException || droppedRepeats >= ReadRetryPolicy.MAX_DROPPED_REPEATS) throw e
                    droppedRepeats++
                } else {
                    val wait = ReadRetryPolicy.pauseBeforeRepeat(repeats) ?: throw e
                    repeats++
                    try {
                        pause(wait)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw e
                    }
                    if (chain.call().isCanceled()) throw e
                }
            }
        }
    }
}
