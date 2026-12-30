package com.critetiontech.ctvitalio.data.repository

import com.critetiontech.ctvitalio.data.remote.network.serverError
import android.content.Context
import com.critetiontech.ctvitalio.data.remote.network.ApiClients
import com.critetiontech.ctvitalio.data.remote.network.ApiEndpoints
import com.critetiontech.ctvitalio.data.remote.network.ApiHelper
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.DashboardRepository
import com.critetiontech.ctvitalio.model.DashboardResponse
import com.critetiontech.ctvitalio.utils.AppGson
import kotlinx.coroutines.CancellationException

class DashboardRepositoryImpl(private val context: Context) : DashboardRepository {

    private val endpoint = ApiEndpoints.GET_PATIENT_DASHBOARD_DATA

    override fun savedDashboard(): DashboardResponse? =
        ApiHelper().cachedBody(context, endpoint)?.let { runCatching { parse(it) }.getOrNull() }

    override suspend fun fetchDashboard(uhid: String, clientId: Int, cache: Boolean): DomainResult<DashboardResponse?> = try {
        val params = mapOf("UHID" to uhid, "clientId" to clientId.toString())
        val response = ApiHelper().callApi(context, endpoint, cacheResponse = cache) { url ->
            ApiClients.module4082.dynamicGet(url = url, params = params)
        }
        if (response.isSuccessful) DomainResult.Success(parse(response.body()?.string()))
        else DomainResult.Error(response.serverError())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DomainResult.Error(e)
    }

    private fun parse(body: String?): DashboardResponse? = AppGson.fromJson(body, DashboardResponse::class.java)
}
