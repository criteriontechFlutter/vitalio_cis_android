package com.critetiontech.ctvitalio.data.repository

import com.critetiontech.ctvitalio.data.remote.network.friendly
import com.critetiontech.ctvitalio.data.remote.network.serverError
import com.critetiontech.ctvitalio.data.remote.network.ApiClients
import com.critetiontech.ctvitalio.data.remote.network.ApiEndpoints
import com.critetiontech.ctvitalio.data.remote.network.fetchCached
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.SubscriptionRepository
import com.critetiontech.ctvitalio.model.AddOnOption
import com.critetiontech.ctvitalio.model.FeatureUsage
import com.critetiontech.ctvitalio.model.PatientBill
import com.critetiontech.ctvitalio.model.PaymentMode
import com.critetiontech.ctvitalio.model.PlanOption
import com.critetiontech.ctvitalio.model.SubscriptionBill
import com.critetiontech.ctvitalio.model.SubscriptionDetails
import com.critetiontech.ctvitalio.data.remote.network.ApiService
import com.critetiontech.ctvitalio.utils.AppGson
import com.critetiontech.ctvitalio.model.Patient
import com.critetiontech.ctvitalio.utils.PrefsManager
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Response
import java.net.URLEncoder
import java.time.LocalDate
import java.util.Locale

class SubscriptionRepositoryImpl(private val prefs: PrefsManager) : SubscriptionRepository {

    private val endpoints = ApiEndpoints

    override suspend fun fetchSubscription(pid: Int, clientId: Int): DomainResult<SubscriptionDetails?> = result {
        // Saved copy is shown when offline; "No record found" is cached as an empty list
        val body = fetchCached(
            prefs = prefs,
            cacheKey = "subscription_$pid",
            path = endpoints.GET_SUBSCRIPTION_DETAILS,
            params = mapOf("pid" to pid, "ClientId" to clientId),
            emptyBody = """{"status":1,"responseValue":[]}""",
        ) ?: throw Exception("No answer and nothing saved")
        val value = JsonParser.parseString(body).asJsonObject.get("responseValue")
        if (value == null || !value.isJsonArray) throw Exception("Unexpected answer")
        val plans = AppGson.fromJson(value, Array<SubscriptionDetails>::class.java).toList()
        // Prefer the active plan if the server ever sends history alongside it.
        plans.firstOrNull { it.isActive } ?: plans.firstOrNull()
    }

    override suspend fun fetchPlans(): DomainResult<List<PlanOption>> =
        result { getList(endpoints.GET_ALL_SUBSCRIPTION_PLANS, Array<PlanOption>::class.java) }

    override suspend fun fetchAddOns(): DomainResult<List<AddOnOption>> =
        result { getList(endpoints.GET_ALL_FEATURE_ADD_ON, Array<AddOnOption>::class.java) }

    override suspend fun fetchPaymentModes(clientId: Int): DomainResult<List<PaymentMode>> = result {
        getList(endpoints.GET_PAYMENT_MODES, Array<PaymentMode>::class.java, ApiClients.module4119, mapOf("clientId" to clientId))
    }

    /** Query parameters, no body. */
    override suspend fun upgradePlan(patient: Patient, planId: Int, addOnIds: Set<Int>): DomainResult<Unit> = result {
        val params = mapOf<String, Any>(
            "pid" to patient.pid,
            "packageId" to planId,
            "addOnjson" to URLEncoder.encode(addOnJson(addOnIds), "UTF-8"),
            "clientId" to patient.clientId,
        )
        val response = ApiClients.module4082.queryDynamicRawPost(url = endpoints.UPGRADE_PATIENT_PLAN, params = params)
        val json = response.parseJson()
        if (!response.isSuccessful || json?.status() != 1) {
            throw response.serverError(json?.toString())
        }
    }

    /** Bills the plan and add-ons just upgraded to, on the billing service. */
    override suspend fun addBill(patient: Patient, bill: SubscriptionBill): DomainResult<Unit> = result {
        val today = LocalDate.now()
        val jsonData = listOf(
            linkedMapOf(
                "id" to 1,
                "categoryId" to BILL_CATEGORY_ID,
                "itemId" to PatientBill.SUBSCRIPTION_ITEM_ID,
                "itemCharge" to bill.total,
                "itemQuantity" to 1,
                "totalAmount" to String.format(Locale.US, "%.2f", bill.total),
                "consultationFeeId" to 0,
            )
        )
        val copayment = linkedMapOf(
            "paymentModeId" to bill.paymentModeId.toString(),
            "paymentTransactionNumber" to "",
            "amount" to bill.total,
            "UserId" to patient.pid,
            "ClientId" to patient.clientId,
            "isPartial" to "1",
        )
        val body = linkedMapOf<String, Any>(
            "jsonData" to AppGson.toJson(jsonData),
            "jsonCopayment" to AppGson.toJson(copayment),
            "UserId" to patient.pid,
            "ClientId" to patient.clientId,
            "uhid" to patient.uhId.orEmpty(),
            "pmid" to 0,
            "deptId" to 0,
            "crNo" to patient.crNo.orEmpty(),
            "totalAmount" to bill.subtotal,
            "totalPaybleAmount" to bill.total,
            "totalDiscount" to bill.discount,
            "totalPaidAmount" to bill.total,
            "totalBalanceAmount" to 0,
            "discountRemark" to "",
            // Same subscription fields as the web billing page (SubcriptionBilling.jsx).
            "isFromSubscription" to true,
            "packageId" to bill.planId,
            "addonJsons" to addOnJson(bill.addOnIds),
            "doctorId" to 0,
            "fromDate" to today.toString(),
            "toDate" to today.plusMonths(bill.months.toLong()).toString(),
        )
        val response = ApiClients.module4088.dynamicRawPost(url = endpoints.ADD_BILL, body = body)
        val json = response.parseJson()
        if (!response.isSuccessful || json?.status() != 1) {
            throw response.serverError(json?.toString())
        }
    }

    override suspend fun fetchBills(uhid: String, clientId: Int, pid: Int): DomainResult<List<PatientBill>> = result {
        val response = ApiClients.module4088.dynamicGet(
            url = endpoints.FETCH_PREVIOUS_BILLS,
            params = mapOf("uhId" to uhid, "clientId" to clientId, "userId" to pid, "pmId" to 0),
        )
        val json = response.parseJson() ?: throw response.serverError(null)
        val value = json.get("responseValue")
        when {
            value != null && value.isJsonArray -> AppGson.fromJson(value, Array<PatientBill>::class.java).toList()
            // No bills yet comes back as status 0 / a message, not an empty array.
            json.status() == 0 && value?.isJsonPrimitive == true &&
                value.asString.contains("no record", ignoreCase = true) -> emptyList()
            json.status() == 0 -> throw response.serverError(json.toString())
            else -> emptyList()
        }
    }

    override suspend fun fetchFeatureUsage(pid: Int, planId: Int, featureId: Int): DomainResult<FeatureUsage> = result {
        val response = ApiClients.module4082.dynamicGet(
            url = endpoints.GET_FEATURE_USAGE,
            params = mapOf("pid" to pid, "activePlanId" to planId),
        )
        if (!response.isSuccessful) throw response.serverError()
        val rows = JSONObject(response.body()?.string().orEmpty()).optJSONArray("responseValue")
            ?: throw Exception("Unexpected answer")
        (0 until rows.length()).map { rows.getJSONObject(it) }
            .firstOrNull { it.optInt("featureId") == featureId }
            ?.let { FeatureUsage(it.optInt("usageLimit"), it.optInt("usedCount"), it.optBoolean("isLimitExceeded")) }
            // Nothing logged yet for this feature: nothing used.
            ?: FeatureUsage(0, 0, false)
    }

    override suspend fun logFeatureUse(
        pid: Int, planId: Int, featureId: Int, activityType: String, exhausted: Boolean,
    ): DomainResult<Unit> = result {
        val response = ApiClients.module4082.dynamicRawPost(
            url = endpoints.LOG_FEATURE_USE,
            body = mapOf(
                "pid" to pid,
                "featureId" to featureId,
                "planId" to planId,
                "activityType" to activityType,
                "isExhausted" to exhausted,
            ),
        )
        if (!response.isSuccessful) throw response.serverError()
    }

    private suspend fun <T> getList(
        path: String,
        type: Class<Array<T>>,
        api: ApiService = ApiClients.module4082,
        params: Map<String, Any> = emptyMap(),
    ): List<T> {
        val response = api.dynamicGet(url = path, params = params)
        val json = response.parseJson() ?: throw response.serverError(null)
        if (json.status() == 0) throw response.serverError(json.toString())
        val value = json.get("responseValue")?.takeIf { it.isJsonArray } ?: return emptyList()
        return AppGson.fromJson(value, type).toList()
    }

    private fun addOnJson(ids: Set<Int>): String = AppGson.toJson(ids.map { mapOf("addOnId" to it) })

    private inline fun <T> result(block: () -> T): DomainResult<T> = try {
        DomainResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DomainResult.Error(e.friendly())
    }

    private fun Response<ResponseBody>.parseJson(): JsonObject? {
        val text = (if (isSuccessful) body() else errorBody())?.string()
        return text?.let { runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull() }
    }

    private fun JsonObject.status(): Int? =
        get("status")?.takeIf { it.isJsonPrimitive }?.let { runCatching { it.asInt }.getOrNull() }

    private companion object {
        /** The subscription-upgrade bill category, as given for this flow. */
        const val BILL_CATEGORY_ID = 1005
    }
}
