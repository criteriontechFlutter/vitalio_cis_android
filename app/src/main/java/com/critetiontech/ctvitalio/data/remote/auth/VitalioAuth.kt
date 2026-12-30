package com.critetiontech.ctvitalio.data.remote.auth

import com.critetiontech.ctvitalio.config.ApiConfig
import com.critetiontech.ctvitalio.data.remote.network.ApiEndpoints
import com.google.gson.JsonObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** [TokenAuth] set up for the Vitalio servers. Every client that calls them uses it. */
object VitalioAuth {

    private val server = ApiConfig.host.toHttpUrl()

    private val _sessionExpired = MutableStateFlow(false)
    /** True once the server ended the login; MainActivity then signs out and shows the login screen. */
    val sessionExpired: StateFlow<Boolean> = _sessionExpired

    fun expiryHandled() { _sessionExpired.value = false }

    val tokenAuth = TokenAuth(
        store = SessionTokens,
        isOwnServer = { it.host == server.host && it.scheme == server.scheme },
        tokenRequired = ApiConfig.usesGateway,
        refresh = ::refresh,
        onSessionExpired = { _sessionExpired.value = true },
    )

    // On its own, so a refresh never waits for, retries or authenticates itself.
    private val client by lazy {
        OkHttpClient.Builder()
            .addInterceptor(GatewaySignIn())
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun refresh(refreshToken: String): RefreshResult = try {
        post(ApiEndpoints.REFRESH_TOKEN, refreshToken) { code, body ->
            val tokens = Tokens.from(body)
            when {
                code == 200 && tokens != null -> RefreshResult.Renewed(tokens)
                code == 401 -> RefreshResult.Refused
                else -> RefreshResult.Unavailable
            }
        }
    } catch (e: IOException) {
        RefreshResult.Unavailable
    }

    /** Ends the login on the server, so its refresh token stops working. Throws if it can't be reached. */
    fun revoke(refreshToken: String) = post(ApiEndpoints.REVOKE_TOKEN, refreshToken) { _, _ -> }

    private fun <T> post(endpoint: String, refreshToken: String, read: (Int, String) -> T): T {
        val body = JsonObject().apply { addProperty("refreshToken", refreshToken) }.toString()
        val request = Request.Builder()
            .url(ApiConfig.MODULE_4084 + endpoint)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        return client.newCall(request).execute().use { read(it.code, it.body.string()) }
    }
}
