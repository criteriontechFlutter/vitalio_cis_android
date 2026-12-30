package com.critetiontech.ctvitalio.data.repository

import com.critetiontech.ctvitalio.utils.AppGson

import android.content.Context
import com.critetiontech.ctvitalio.data.remote.network.ApiClients
import com.critetiontech.ctvitalio.data.remote.network.ApiHelper
import com.critetiontech.ctvitalio.data.remote.network.ApiEndpoints
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.AllergyRepository
import com.critetiontech.ctvitalio.model.AllergyApiResponse
import com.critetiontech.ctvitalio.model.AllergyItem
import com.critetiontech.ctvitalio.utils.PrefsManager
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AllergyRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: PrefsManager
) : AllergyRepository {
    private val endpoints = ApiEndpoints

    override suspend fun fetchAllergies(uhid: String, clientId: Int, typeAllergy: String): DomainResult<List<AllergyItem>> {
        val key = cacheKey(typeAllergy)
        return try {
            val params = mapOf("uhid" to uhid, "clientId" to clientId.toString(), "typeAllergy" to typeAllergy)
            val response = ApiHelper().callApi(context, endpoints.fetchAllergies, showNoConnectionToast = false) { url ->
                ApiClients.module4082.dynamicGet(url = url, params = params)
            }
            val body = (if (response.isSuccessful) response.body() else response.errorBody())?.string()
            val list = parseAllergies(response.isSuccessful, body)
                ?: throw Exception("API Error: ${response.code()}")
            prefs.save(key, AppGson.toJson(AllergyApiResponse(1, "", list)))
            DomainResult.Success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The last saved list, if any. With none, the failure must show: an empty list would
            // read as "no allergies".
            cached(key)?.let { DomainResult.Success(it) } ?: DomainResult.Error(e)
        }
    }

    override suspend fun updateAllergy(item: AllergyItem): DomainResult<Unit> {
        val row = mapOf(
            "id" to item.id,
            "detailID" to item.detailID,
            "detailsDate" to item.detailsDate,
            "details" to item.details,
            "substanceName" to item.substanceName,
            "allergy" to item.allergy,
            "reaction" to item.reaction,
        )
        return change(endpoints.updateAllergies, mapOf("jsonAllergy" to AppGson.toJson(listOf(row)))) { list ->
            list.map { if (it.id == item.id) item else it }
        }
    }

    override suspend fun deleteAllergy(id: Int): DomainResult<Unit> =
        change(endpoints.deleteAllergies, mapOf("id" to id)) { list -> list.filterNot { it.id == id } }

    /** POSTs a change; once accepted, makes the same [edit] to the saved lists so they don't show the old one. */
    private suspend fun change(
        endpoint: String,
        params: Map<String, Any>,
        edit: (List<AllergyItem>) -> List<AllergyItem>,
    ): DomainResult<Unit> = try {
        val response = ApiHelper().callApi(context, endpoint, showNoConnectionToast = false) { url ->
            ApiClients.module4082.queryDynamicPost(url = url, params = params)
        }
        val status = response.body()?.string()?.let {
            runCatching { JsonParser.parseString(it).asJsonObject.get("status")?.asInt }.getOrNull()
        }
        if (response.isSuccessful && status == 1) {
            for (type in listOf("MedicineAllergy", "FoodAllergy")) {
                val key = cacheKey(type)
                cached(key)?.let { prefs.save(key, AppGson.toJson(AllergyApiResponse(1, "", edit(it)))) }
            }
            DomainResult.Success(Unit)
        } else DomainResult.Error(Exception("$endpoint failed: HTTP ${response.code()}, status $status"))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DomainResult.Error(e)
    }

    private fun cacheKey(typeAllergy: String) = "${endpoints.fetchAllergies}_$typeAllergy"

    private fun cached(key: String): List<AllergyItem>? =
        prefs.get(key, String::class.java)?.let { parseAllergies(true, it) }

    override suspend fun addAllergy(typeAllergy: String, body: Map<String, Any>): DomainResult<Unit> = try {
        val response = ApiHelper().callApi(context, endpoints.addAllergies, showNoConnectionToast = false) { url ->
            // typeAllergy must be in the query string — the server ignores it in the body and
            // falls back to FoodAllergy, which filed medicine allergies under food.
            ApiClients.module4082.dynamicRawPost(
                url = "$url?typeAllergy=${android.net.Uri.encode(typeAllergy)}",
                body = body
            )
        }
        val status = if (response.isSuccessful) {
            runCatching {
                com.google.gson.JsonParser.parseString(response.body()?.string().orEmpty())
                    .asJsonObject.get("status")?.asInt
            }.getOrNull()
        } else null
        when {
            !response.isSuccessful -> DomainResult.Error(Exception("API Error: ${response.code()}"))
            status == 0 -> DomainResult.Error(Exception("AddAllergies returned status 0"))
            else -> DomainResult.Success(Unit)
        }
    } catch (e: Exception) {
        DomainResult.Error(e)
    }
}

/**
 * The list in a FetchAllergies reply, or null if it is a failure. A patient with none gets
 * HTTP 404 "No record found", which is an empty list and not an error.
 */
internal fun parseAllergies(httpOk: Boolean, body: String?): List<AllergyItem>? {
    val json = body?.let { runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull() } ?: return null
    val value = json.get("responseValue")
    val status = json.get("status")?.takeIf { it.isJsonPrimitive }?.asString
    return when {
        httpOk && status == "1" && value?.isJsonArray == true ->
            runCatching { AppGson.fromJson(value, Array<AllergyItem>::class.java).toList() }.getOrNull()
        value?.isJsonPrimitive == true && value.asString.contains("no record", ignoreCase = true) -> emptyList()
        else -> null
    }
}
