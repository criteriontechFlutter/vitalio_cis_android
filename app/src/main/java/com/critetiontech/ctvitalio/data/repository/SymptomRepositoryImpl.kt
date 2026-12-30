package com.critetiontech.ctvitalio.data.repository

import com.critetiontech.ctvitalio.data.remote.network.friendly
import com.critetiontech.ctvitalio.data.remote.network.serverError
import com.critetiontech.ctvitalio.utils.AppGson

import com.critetiontech.ctvitalio.data.offline.OfflineOutbox
import com.critetiontech.ctvitalio.data.offline.SendResult
import android.content.Context
import android.util.Log
import com.critetiontech.ctvitalio.data.remote.network.ApiClients
import com.critetiontech.ctvitalio.data.remote.network.ApiHelper
import com.critetiontech.ctvitalio.data.remote.network.ApiEndpoints
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.SymptomRepository
import com.critetiontech.ctvitalio.model.Problem
import com.critetiontech.ctvitalio.model.ProblemResponse
import com.critetiontech.ctvitalio.model.SymptomApiResponse
import com.critetiontech.ctvitalio.model.SymptomItem
import com.critetiontech.ctvitalio.utils.PrefsManager
import com.google.gson.Gson
import org.json.JSONObject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

private val PayloadDateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

@Singleton
class SymptomRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: PrefsManager
) : SymptomRepository {
    private val endpoints = ApiEndpoints

    override suspend fun fetchSymptoms(uhid: String, clientId: String): DomainResult<List<SymptomItem>> = try {
        val params = mapOf("uhid" to uhid, "clientId" to clientId, "type" to "Symptoms")
        val json = prefs.getData(key = endpoints.GET_SYMPTOMS, shouldSave = true) {
            val response = ApiHelper().callApi(context, endpoints.GET_SYMPTOMS, showNoConnectionToast = false) { url ->
                ApiClients.module4082.dynamicGet(url = url, headers = mapOf("Cache-Control" to "no-cache"), params = params)
            }
            if (response.isSuccessful) response.body()?.string()
            else {
                // A patient with nothing recorded may get 4xx {"status":0,..."No record found"}: that's
                // an empty list, not a failure.
                val error = response.errorBody()?.string()
                if (error?.contains("no record", ignoreCase = true) == true) error
                else throw response.serverError(error)
            }
        }
        // Null here means the call failed and nothing was cached, so the caller can offer a retry.
        if (json.isNullOrEmpty()) throw Exception("Couldn't load symptoms")
        val parsed = AppGson.fromJson(json, SymptomApiResponse::class.java)
        DomainResult.Success(if (parsed.status == 1) parsed.responseValue.orEmpty() else emptyList())
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun insertSymptoms(body: Map<String, Any>): DomainResult<Unit> =
        OfflineOutbox.submit(OfflineOutbox.Kind.SYMPTOMS, body, ::sendSymptoms)

    suspend fun sendSymptoms(body: Map<String, Any>): SendResult = try {
        val response = ApiHelper().callApi(context, endpoints.INSERT_SYMTOMS, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicRawPost(url = url, body = body)
        }
        val raw = if (response.isSuccessful) null else response.errorBody()?.string()
        if (!response.isSuccessful) Log.e("SymptomRepository", "AddSymtomsOrDiagnosis ← [${response.code()}]")
        when {
            response.isSuccessful -> SendResult.Sent
            // When the last open symptom is answered "No" the update succeeds, but the backend then
            // finds no active symptoms left and answers
            // 404 {"status":1,"message":"success","responseValue":"No data Found"}.
            // "status": 1 is the backend's own success flag, so trust it over the HTTP code.
            raw != null && runCatching { JSONObject(raw).optInt("status", 0) == 1 }.getOrDefault(false) -> SendResult.Sent
            raw?.contains("no data found", ignoreCase = true) == true ||
                raw?.contains("no record", ignoreCase = true) == true -> SendResult.Sent
            SendResult.isNetworkFailure(response, raw) -> SendResult.Offline
            else -> SendResult.Rejected(response.serverError(raw).message.orEmpty())
        }
    } catch (e: Exception) { SendResult.Rejected(e.friendly().message.orEmpty()) }

    override suspend fun saveSymptoms(uhid: String, clientId: Int, symptoms: List<SymptomItem>): DomainResult<Unit> {
        val now = LocalDateTime.now().format(PayloadDateFormat)
        // The backend reads these keys in this order (same as iOS). "pdmId" carries the visit's pmId
        // for a symptom already on record, which is how the backend finds the row to update;
        // a newly picked symptom has none and sends 2.
        val rows = symptoms.map {
            linkedMapOf(
                "detailID" to it.detailId,
                "detailsDate" to payloadDate(it.detailsDate, now),
                "details" to it.details,
                "pdmId" to (it.pmId.takeIf { id -> id > 0 } ?: 2),
                "isProvisionalDiagnosis" to 0,
                "isChronic" to 0,
                "isStillFeeling" to it.isStillFeeling,
            )
        }
        val body = mapOf(
            "uhId" to uhid,
            "jsonSymtoms" to Gson().toJson(rows),
            "clientId" to clientId,
            "type" to "Symptoms",
            "isFromPatient" to true,
        )
        return insertSymptoms(body)
    }

    /** "2026-10-16T11:12:51.743" or "2026-10-16 11:12:51" → "2026-10-16T11:12:51"; anything unreadable → [now]. */
    private fun payloadDate(raw: String, now: String): String {
        val trimmed = raw.trim()
        if (trimmed.length < 10 || !trimmed.take(4).all { it.isDigit() }) return now
        return trimmed.replace(' ', 'T').substringBefore('.')
    }

    override suspend fun getProblemsWithIcon(): DomainResult<List<Problem>> = try {
        val params = mapOf("problemName" to "", "languageId" to "1")
        val json = prefs.getData(key = endpoints.GET_PROBLEMS_WITH_ICON, shouldSave = true) {
            val response = ApiHelper().callApi(context, endpoints.GET_PROBLEMS_WITH_ICON, showNoConnectionToast = false) { url ->
                ApiClients.digidoctor_BaseURL.dynamicRawPost(url = url, body = params)
            }
            if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        }
        val list = if (!json.isNullOrEmpty()) AppGson.fromJson(json, ProblemResponse::class.java).responseValue ?: emptyList() else emptyList()
        DomainResult.Success(list)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun getAllProblems(query: String): DomainResult<List<Problem>> = try {
        val params = mapOf("alphabet" to query, "language" to 1)
        val body = prefs.getData(key = "${endpoints.GET_ALL_PROBLEMS}?alphabet=${query.trim().lowercase()}", shouldSave = true) {
            val response = ApiHelper().callApi(context, endpoints.GET_ALL_PROBLEMS, showNoConnectionToast = false) { url ->
                ApiClients.digidoctor_BaseURL.dynamicRawPost(url = url, body = params)
            }
            if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        }
        if (body != null) {
            val list = if (body.isNotEmpty()) AppGson.fromJson(body, ProblemResponse::class.java).responseValue ?: emptyList() else emptyList()
            DomainResult.Success(list)
        } else {
            // Offline and never searched this term: search the common-problems list we do have.
            val common = (getProblemsWithIcon() as? DomainResult.Success)?.data.orEmpty()
            if (common.isEmpty()) DomainResult.Error(Exception("Couldn't search symptoms"))
            else DomainResult.Success(common.filter { it.problemName.orEmpty().contains(query.trim(), ignoreCase = true) })
        }
    } catch (e: Exception) { DomainResult.Error(e) }
}
