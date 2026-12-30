package com.critetiontech.ctvitalio.digidoctor.data

import com.critetiontech.ctvitalio.data.remote.network.friendly
import com.critetiontech.ctvitalio.data.remote.network.serverError
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.data.remote.network.ApiService
import com.critetiontech.ctvitalio.utils.AppGson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** POSTs [body] as JSON to the HIS, parses the reply as [type] and maps it; any failure is an Error. */
internal suspend fun <R : Any, T> hisPost(
    api: ApiService,
    type: Class<R>,
    endpoint: String,
    body: Map<String, Any>,
    map: (R) -> T,
): DomainResult<T> = withContext(Dispatchers.IO) {
    try {
        val response = api.dynamicRawPost(url = endpoint, body = body)
        val json = response.body()?.string()
        if (!response.isSuccessful || json.isNullOrBlank()) {
            DomainResult.Error(response.serverError())
        } else {
            DomainResult.Success(map(AppGson.fromJson(json, type)))
        }
    } catch (e: Exception) {
        DomainResult.Error(e.friendly())
    }
}
