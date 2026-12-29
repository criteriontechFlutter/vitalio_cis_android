package com.critetiontech.ctvitalio.network

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Application-level OkHttp interceptor that retries failed requests with exponential backoff.
 *
 * Retries on:
 *  - IOException where the connection broke midway (reset, unexpected end of stream)
 *  - HTTP 500, 502, 503, 504 (transient server errors)
 *
 * Does NOT retry:
 *  - Timeouts, refused connections and unknown hosts: the network can't reach the server, and
 *    each retry only made the screen wait another connect timeout (4 tries took ~47 s before the
 *    cached data showed on a weak network).
 *  - A call the caller cancelled (the screen was left).
 *  - 4xx client errors (bad request, unauthorized, not found — retrying won't help)
 *  - 2xx/3xx (already successful)
 *  - POST/PATCH/DELETE: the server may already have acted on the first attempt (e.g. booked an
 *    appointment and then failed), so replaying it could do the action twice.
 *
 * Backoff: 1 s → 2 s
 */
class RetryInterceptor(private val maxRetries: Int = 2) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.method !in IDEMPOTENT_METHODS) return chain.proceed(request)
        var attempt = 0
        var lastException: IOException? = null
        var lastResponse: Response? = null

        while (attempt <= maxRetries) {
            if (attempt > 0) {
                lastResponse?.close()
                val delayMs = minOf(1000L shl (attempt - 1), 8_000L) // 1s, 2s, 4s, capped 8s
                Log.d("RetryInterceptor", "Retry $attempt/${maxRetries} in ${delayMs}ms — ${request.url}")
                Thread.sleep(delayMs)
            }

            try {
                val response = chain.proceed(request)

                // Success or client error — don't retry
                if (response.isSuccessful || response.code in 400..499) return response

                // Server error — will retry if attempts remain
                lastResponse = response
            } catch (e: IOException) {
                lastException = e
                if (attempt == maxRetries || !isWorthRetrying(e) || chain.call().isCanceled()) throw e
            }

            attempt++
        }

        return lastResponse
            ?: throw lastException
            ?: IOException("RetryInterceptor: max retries ($maxRetries) exhausted for ${request.url}")
    }

    private companion object {
        val IDEMPOTENT_METHODS = setOf("GET", "HEAD", "OPTIONS", "PUT")

        /** Only a connection that broke after it was made; not one that never got through. */
        fun isWorthRetrying(e: IOException): Boolean = when (e) {
            is java.net.SocketTimeoutException,
            is java.net.ConnectException,
            is java.net.UnknownHostException,
            is java.net.NoRouteToHostException,
            is javax.net.ssl.SSLException -> false
            else -> e.message?.contains("Canceled", ignoreCase = true) != true
        }
    }
}