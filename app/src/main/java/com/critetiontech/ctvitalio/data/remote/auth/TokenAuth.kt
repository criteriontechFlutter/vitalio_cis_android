package com.critetiontech.ctvitalio.data.remote.auth

import okhttp3.Authenticator
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/** What asking for a new token came to. */
sealed interface RefreshResult {
    data class Renewed(val tokens: Tokens) : RefreshResult
    /** The server ended this login; only signing in again helps. */
    data object Refused : RefreshResult
    /** No network or a server fault; the login may still be good. */
    data object Unavailable : RefreshResult
}

/**
 * Adds the login token to calls to our own servers, and renews it once when the server answers 401.
 *
 * @param isOwnServer keeps the token away from other companies' servers.
 * @param tokenRequired true when the server refuses calls without a token (the API gateway). Without
 * it a 401 can mean something else, so it never signs the patient out unless a refresh is refused.
 */
class TokenAuth(
    private val store: TokenStore,
    private val isOwnServer: (HttpUrl) -> Boolean,
    private val tokenRequired: Boolean,
    private val refresh: (refreshToken: String) -> RefreshResult,
    private val onSessionExpired: () -> Unit,
) : Interceptor, Authenticator {

    fun applyTo(builder: OkHttpClient.Builder): OkHttpClient.Builder =
        builder.addInterceptor(this).authenticator(this)

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!needsToken(request) || request.header(HEADER) != null) return chain.proceed(request)
        val token = store.get()?.access ?: return chain.proceed(request)
        return chain.proceed(request.withToken(token))
    }

    /** Called by OkHttp on a 401. Returns the request to send again, or null to give up. */
    override fun authenticate(route: Route?, response: Response): Request? {
        val request = response.request
        if (!needsToken(request) || response.priorResponse != null) return null
        // One at a time: calls that fail together share one refresh, as a refresh token works once.
        synchronized(this) {
            val sent = request.header(HEADER)?.removePrefix(BEARER)
            val tokens = store.get()
            if (tokens == null) {
                // A token that was sent but is gone now means the patient signed out meanwhile.
                if (tokenRequired && sent == null) onSessionExpired()
                return null
            }
            if (tokens.access != sent) return request.withToken(tokens.access)

            val refreshToken = tokens.refresh
            if (refreshToken == null) {
                if (tokenRequired) onSessionExpired()
                return null
            }
            return when (val result = refresh(refreshToken)) {
                is RefreshResult.Renewed -> {
                    // Not if the patient signed out during the refresh.
                    if (store.get() != tokens) return null
                    store.set(result.tokens)
                    request.withToken(result.tokens.access)
                }
                RefreshResult.Refused -> { onSessionExpired(); null }
                RefreshResult.Unavailable -> null
            }
        }
    }

    private fun needsToken(request: Request): Boolean =
        isOwnServer(request.url) && !isSignIn(request.url)

    private fun Request.withToken(token: String) = newBuilder().header(HEADER, BEARER + token).build()

    companion object {
        const val HEADER = "Authorization"
        const val BEARER = "Bearer "

        /** Used while signing in, when there is no token yet. A 401 here means a wrong OTP. */
        private val SIGN_IN_PATHS = listOf(
            "/LogInForVitalioApp/SendLoginOtp", "/LogInForVitalioApp/VerifyOTP",
            "/Users/VerifyPatientOTP", "/Users/RefreshToken", "/Users/RevokeToken",
        )

        fun isSignIn(url: HttpUrl): Boolean = SIGN_IN_PATHS.any { url.encodedPath.endsWith(it, ignoreCase = true) }
    }
}
