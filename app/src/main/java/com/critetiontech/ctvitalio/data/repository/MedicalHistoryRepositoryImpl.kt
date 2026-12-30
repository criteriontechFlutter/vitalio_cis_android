package com.critetiontech.ctvitalio.data.repository

import com.critetiontech.ctvitalio.data.remote.network.ApiEndpoints
import com.critetiontech.ctvitalio.data.remote.network.fetchCached
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.MedicalHistoryRepository
import com.critetiontech.ctvitalio.model.MedicalDetailsResponse
import com.critetiontech.ctvitalio.model.MedicalDetailsValue
import com.critetiontech.ctvitalio.model.MedicalSummaryItem
import com.critetiontech.ctvitalio.model.MedicalSummaryResponse
import com.critetiontech.ctvitalio.utils.AppGson
import com.critetiontech.ctvitalio.utils.PrefsManager
import kotlinx.coroutines.CancellationException

class MedicalHistoryRepositoryImpl(private val prefs: PrefsManager) : MedicalHistoryRepository {

    override suspend fun fetchSummaries(uhid: String, clientId: String, userId: String): DomainResult<List<MedicalSummaryItem>> = try {
        val body = fetchCached(
            prefs = prefs,
            cacheKey = "rx_summary_$userId",
            path = ApiEndpoints.PATIENT_MEDICAL_SUMMARY,
            params = mapOf("uhid" to uhid, "clientId" to clientId, "userId" to userId),
            emptyBody = """{"status":1,"responseValue":[]}""",
        ) ?: throw Exception("No answer and nothing saved")
        DomainResult.Success(AppGson.fromJson(body, MedicalSummaryResponse::class.java)?.responseValue.orEmpty())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DomainResult.Error(e)
    }

    override suspend fun fetchDetails(pmId: Int, clientId: String, userId: String): DomainResult<MedicalDetailsValue> = try {
        val body = fetchCached(
            prefs = prefs,
            cacheKey = "rx_detail_$pmId",
            path = ApiEndpoints.PATIENT_MEDICAL_DETAILS,
            params = mapOf("pmId" to pmId, "clientId" to clientId, "userId" to userId),
            emptyBody = """{"status":1,"responseValue":{}}""",
        ) ?: throw Exception("No answer and nothing saved")
        DomainResult.Success(AppGson.fromJson(body, MedicalDetailsResponse::class.java)?.responseValue ?: MedicalDetailsValue())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DomainResult.Error(e)
    }
}
