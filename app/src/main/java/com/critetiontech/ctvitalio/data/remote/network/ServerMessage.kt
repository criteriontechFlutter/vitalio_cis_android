package com.critetiontech.ctvitalio.data.remote.network

import androidx.annotation.StringRes
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.model.ServerException
import com.critetiontech.ctvitalio.utils.MyApplication
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import okhttp3.ResponseBody
import org.json.JSONException
import retrofit2.Response
import java.io.IOException

/** Finds the text to show the patient in a failed call's answer. */
object ServerMessage {

    private val KEYS = listOf("responseValue", "message", "detail", "error", "title")

    /** Words that say it failed, but not why. */
    private val GENERIC = setOf("", "null", "failure", "failed", "error", "success")

    /** Code or database errors some services send as the message; they mean nothing to a patient. */
    private val TECHNICAL = Regex(
        "exception|object reference|string reference|\\bsql|stored procedure|\\(parameter|constraint|" +
            "invalid column|invalid object|cannot insert|converting|json value|stack ?trace|<html|https?://",
        RegexOption.IGNORE_CASE,
    )

    /** The server's reason, e.g. "Invalid Uhid Number"; null when it gave none a patient can use. */
    fun find(raw: String?): String? =
        find(runCatching { JsonParser.parseString(raw.orEmpty()).asJsonObject }.getOrNull())

    fun find(json: JsonObject?): String? {
        if (json == null) return null
        // ASP.NET validation: {"title":"One or more…","errors":{"Zip":["The Zip field is required."]}}
        val validation = json.field("errors")?.takeIf { it.isJsonObject }?.asJsonObject?.entrySet().orEmpty()
            .mapNotNull { (_, v) -> v.takeIf { it.isJsonArray }?.asJsonArray?.firstOrNull() }
        return (validation + KEYS.mapNotNull { json.field(it) })
            .mapNotNull { v -> v.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString?.trim() }
            .firstOrNull { it.lowercase() !in GENERIC && it.length <= 200 && it.toLongOrNull() == null && !TECHNICAL.containsMatchIn(it) }
    }

    private fun JsonObject.field(name: String) =
        entrySet().firstOrNull { it.key.equals(name, ignoreCase = true) }?.value

    /** What to say when the server gave no usable reason. [raw] can hold [ApiHelper]'s own notes. */
    @StringRes
    fun fallback(code: Int, raw: String?): Int = when {
        code == 504 && raw.orEmpty().startsWith("No Connection") -> R.string.error_no_internet
        raw.orEmpty().startsWith("Exception:") -> R.string.error_cannot_reach_server
        code == 401 -> R.string.error_sign_in_again
        code == 429 -> R.string.error_too_many_requests
        code >= 500 -> R.string.error_server_trouble
        else -> R.string.error_something_wrong
    }
}

private fun text(@StringRes id: Int) = MyApplication.appContext.getString(id)

/** The error for a refused call. Pass [raw] when its body was already read: a body can be read only once. */
fun Response<ResponseBody>.serverError(raw: String? = errorBody()?.string()): ServerException {
    val reason = ServerMessage.find(raw)
    return ServerException(reason ?: text(ServerMessage.fallback(code(), raw)), reason)
}

/** For calls made without [ApiHelper]: a failure to connect or to read the answer, in plain words. */
fun Exception.friendly(): Exception = when (this) {
    is IOException -> ServerException(text(R.string.error_cannot_reach_server), null)
    is JsonParseException, is JSONException -> ServerException(text(R.string.error_something_wrong), null)
    else -> this
}

/** The server's reason, or [fallback] when it gave none. */
fun DomainResult.Error.reasonOr(@StringRes fallback: Int): String =
    (exception as? ServerException)?.reason ?: text(fallback)
