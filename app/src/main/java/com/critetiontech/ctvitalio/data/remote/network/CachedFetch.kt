package com.critetiontech.ctvitalio.data.remote.network

import com.critetiontech.ctvitalio.config.ApiConfig
import com.critetiontech.ctvitalio.utils.PrefsManager
import com.google.gson.JsonParser

/** The backend answers "No record found" with status 0 (often HTTP 400) when a list is just empty. */
private fun isNoRecord(text: String?): Boolean = runCatching {
    val v = JsonParser.parseString(text.orEmpty()).asJsonObject.get("responseValue")
    v != null && v.isJsonPrimitive && v.asString.contains("no record", ignoreCase = true)
}.getOrDefault(false)

private class ServerError(val code: Int) : Exception("HTTP $code")

/**
 * GET [path] on the 4082 backend and return the body, served from the saved copy when the network
 * or server fails, so a patient can still read their prescriptions offline. Empty lists are cached
 * as such (an empty answer replaces an older non-empty copy).
 */
internal suspend fun fetchCached(prefs: PrefsManager, cacheKey: String, path: String, params: Map<String, Any>, emptyBody: String): String? =
    prefs.getData(key = cacheKey) {
        try {
            val api = RetrofitInstance.createApiService(ApiConfig.MODULE_4082)
            val response = api.dynamicGet(url = "${ApiConfig.MODULE_4082}$path", params = params)
            val text = (if (response.isSuccessful) response.body() else response.errorBody())?.string()
            when {
                isNoRecord(text) -> emptyBody
                response.isSuccessful && !text.isNullOrBlank() -> text
                else -> {
                    ApiErrorReporter.httpError(path, response.code())
                    throw ServerError(response.code())
                }
            }
        } catch (e: Exception) {
            if (e !is ServerError) ApiErrorReporter.exception(path, e)
            throw e
        }
    }
