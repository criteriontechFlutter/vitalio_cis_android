package com.critetiontech.ctvitalio.data.remote.auth

import android.content.SharedPreferences
import androidx.core.content.edit
import com.critetiontech.ctvitalio.data.local.SecureStore
import com.critetiontech.ctvitalio.utils.MyApplication
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** Tokens from login. The server may not send a [refresh] token. */
data class Tokens(val access: String, val refresh: String? = null) {
    companion object {
        /** Reads `token` and `refreshToken` from a login or refresh answer; null if there is no token. */
        fun from(body: String?): Tokens? {
            val root = runCatching { JsonParser.parseString(body.orEmpty()).asJsonObject }.getOrNull() ?: return null
            return Tokens(access = root.text("token") ?: return null, refresh = root.text("refreshToken"))
        }

        private fun JsonObject.text(key: String): String? =
            get(key)?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }
    }
}

interface TokenStore {
    fun get(): Tokens?
    fun set(tokens: Tokens?)
}

/** The signed-in patient's tokens, encrypted on the phone. */
object SessionTokens : TokenStore {

    private const val PREFS = "session_tokens"
    private const val KEY_ACCESS = "access"
    private const val KEY_REFRESH = "refresh"

    private val prefs: SharedPreferences by lazy { SecureStore.prefs(MyApplication.appContext, PREFS) }

    override fun get(): Tokens? =
        prefs.getString(KEY_ACCESS, null)?.let { Tokens(it, prefs.getString(KEY_REFRESH, null)) }

    // commit(): refresh tokens work once, so losing a new one would sign the patient out.
    override fun set(tokens: Tokens?) = prefs.edit(commit = true) {
        clear()
        if (tokens != null) {
            putString(KEY_ACCESS, tokens.access)
            putString(KEY_REFRESH, tokens.refresh)
        }
    }
}
