package io.github.michael3dprint.mybambuddy.data.net

import okhttp3.Interceptor
import okhttp3.Response

/** Set when a request reached the network, so a failure with no mark is known to have happened while connecting (design 64). */
class SentMarker {
    /** True once the request has a connection; a failure while this is false happened while connecting. */
    @Volatile
    var reached: Boolean = false
}

/** A network interceptor: it only runs once a connection exists, which is the moment a request counts as sent. */
class SentMarkerInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        chain.request().tag(SentMarker::class.java)?.reached = true
        return chain.proceed(chain.request())
    }
}
