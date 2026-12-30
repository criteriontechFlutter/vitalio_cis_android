package com.critetiontech.ctvitalio.data.remote.auth

import android.util.Log
import com.critetiontech.ctvitalio.config.ApiGateway
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Lets sign-in work while the gateway still refuses it. Sign-in calls go to the gateway like the
 * rest, but there is no token yet, and until the backend lists them as open the gateway answers 401.
 * Only then is the call sent again, straight to the service. Other calls are never redirected.
 */
class GatewaySignIn(
    private val directUrl: (okhttp3.HttpUrl) -> okhttp3.HttpUrl? = ApiGateway::directUrl,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val direct = request.url.takeIf(TokenAuth::isSignIn)?.let(directUrl) ?: return chain.proceed(request)
        val response = chain.proceed(request)
        if (!response.isFromGatewayItself()) return response
        Log.d("GatewaySignIn", "Gateway answered ${response.code}, calling the service directly")
        response.close()
        return chain.proceed(request.newBuilder().url(direct).build())
    }

    /** The gateway's own errors have no body; the service's, such as a wrong OTP, have a message. */
    private fun Response.isFromGatewayItself(): Boolean =
        code in GATEWAY_ERRORS && peekBody(1).contentLength() == 0L

    private companion object {
        /** Needs a token, no route, service not reachable. In none of these did the service act. */
        val GATEWAY_ERRORS = setOf(401, 404, 502)
    }
}
