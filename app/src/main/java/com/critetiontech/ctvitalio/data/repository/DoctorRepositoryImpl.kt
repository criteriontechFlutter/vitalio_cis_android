package com.critetiontech.ctvitalio.data.repository

import com.critetiontech.ctvitalio.data.remote.network.serverError
import com.critetiontech.ctvitalio.utils.AppGson

import android.content.Context
import com.critetiontech.ctvitalio.data.remote.network.ApiClients
import com.critetiontech.ctvitalio.data.remote.network.ApiHelper
import com.critetiontech.ctvitalio.data.remote.network.ApiEndpoints
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.BookingException
import com.critetiontech.ctvitalio.domain.repository.DoctorRepository
import com.critetiontech.ctvitalio.model.AppointmentHistoryItem
import com.critetiontech.ctvitalio.model.AppointmentHistoryResponse
import com.critetiontech.ctvitalio.model.Doctor
import com.critetiontech.ctvitalio.model.DoctorDetails
import com.critetiontech.ctvitalio.model.DoctorResponse
import com.critetiontech.ctvitalio.model.DoctorResponsedata
import com.critetiontech.ctvitalio.model.ShiftData
import com.critetiontech.ctvitalio.model.ShiftResponse
import com.critetiontech.ctvitalio.model.UpcomingAppointmentItem
import com.critetiontech.ctvitalio.model.UpcomingAppointmentsResponse
import com.critetiontech.ctvitalio.utils.PrefsManager
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DoctorRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: PrefsManager
) : DoctorRepository {
    private val endpoints = ApiEndpoints

    override suspend fun fetchDoctors(clientId: String, departmentId: String): DomainResult<List<Doctor>> = try {
        val params = mutableMapOf<String, Any>("clientId" to clientId)
        if (departmentId != "0" && departmentId.isNotEmpty()) {
            params["departmentId"] = departmentId
        }
        val json = prefs.getData(key = "${endpoints.FETCH_DOCTORS_AVALABILITY}_${clientId}_$departmentId", shouldSave = true) {
            val response = ApiHelper().callApi(context, endpoints.FETCH_DOCTORS_AVALABILITY, showNoConnectionToast = false) { url ->
                ApiClients.module4082.dynamicGet(url = url, params = params)
            }
            if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        }
        val list = if (!json.isNullOrEmpty()) {
            val response = AppGson.fromJson(json, DoctorResponse::class.java)
            response.responseValue.map { it.copy(assignedUserId = if (it.assignedUserId != 0) it.assignedUserId else it.doctorId) }
        } else emptyList()
        DomainResult.Success(list)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun fetchDepartments(clientId: String): DomainResult<List<com.critetiontech.ctvitalio.model.Department>> = try {
        val params = mapOf("clientId" to clientId)
        // Departments are read through the module 4082 client.
        val json = prefs.getData(key = endpoints.GET_ALL_DEPARTMENT_MASTER, shouldSave = true) {
            val response = ApiHelper().callApi(context, endpoints.GET_ALL_DEPARTMENT_MASTER, showNoConnectionToast = false) { url ->
                ApiClients.module4082.dynamicGet(url = url, params = params)
            }
            if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        }
        val list = if (!json.isNullOrEmpty()) AppGson.fromJson(json, com.critetiontech.ctvitalio.model.DepartmentResponse::class.java).responseValue else emptyList()
        DomainResult.Success(list)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun fetchDoctorProfile(clientId: String, doctorId: String): DomainResult<DoctorDetails?> = try {
        val params = mapOf("clientID" to clientId, "doctorId" to doctorId)
        val json = prefs.getData(key = "${endpoints.GET_DOCTOR_PROFILE}_${clientId}_$doctorId", shouldSave = true) {
            val response = ApiHelper().callApi(context, endpoints.GET_DOCTOR_PROFILE, showNoConnectionToast = false) { url ->
                ApiClients.module4084.dynamicGet(url = url, params = params as Map<String, @JvmSuppressWildcards Any>)
            }
            if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        }
        // The server sends explicit nulls (e.g. "departmentName": null). Gson would write those into
        // DoctorDetails' non-null fields and crash later, so drop them and let the defaults apply.
        val doctor = if (!json.isNullOrEmpty()) {
            val root = JsonParser.parseString(json).withoutNulls()
            AppGson.fromJson(root, DoctorResponsedata::class.java).responseValue.firstOrNull()
        } else null
        DomainResult.Success(doctor)
    } catch (e: Exception) { DomainResult.Error(e) }

    /** Copy of this JSON with every null member removed, at any depth. */
    private fun JsonElement.withoutNulls(): JsonElement = when {
        isJsonObject -> JsonObject().also { out ->
            asJsonObject.entrySet().forEach { (k, v) -> if (!v.isJsonNull) out.add(k, v.withoutNulls()) }
        }
        isJsonArray -> JsonArray().also { out ->
            asJsonArray.forEach { if (!it.isJsonNull) out.add(it.withoutNulls()) }
        }
        else -> this
    }

    override suspend fun fetchAvailableSlots(doctorId: String, scheduleDate: String, clientId: String): DomainResult<List<ShiftData>> = try {
        val params = mapOf("doctorId" to doctorId, "scheduleDate" to scheduleDate, "userId" to "1362", "clientID" to clientId)
        // Availability changes by the minute, so never fall back to a cached copy (it could be
        // another doctor's or day's slots). The server answers 400 "No record found" for a day
        // without slots.
        val response = ApiHelper().callApi(context, endpoints.FETCH_AVAILABLE_SLOTS, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicGet(url = url, params = params)
        }
        val json = when {
            response.isSuccessful -> response.body()?.string()
            response.code() == 400 || response.code() == 404 -> null
            else -> throw response.serverError()
        }
        val list = if (!json.isNullOrEmpty()) AppGson.fromJson(json, ShiftResponse::class.java).responseValue.orEmpty() else emptyList()
        DomainResult.Success(list)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun bookAppointment(params: Map<String, Any>): DomainResult<String?> = try {
        val response = ApiHelper().callApi(context, endpoints.BOOK_APPOINTMENT, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicRawPost(url = url, body = params)
        }
        // Success: {"status":1,"responseValue":[{"visitNo":"VNO…", …}]}.
        // Refusal (sent as HTTP 500 or 200): {"status":0,"message":"failure","responseValue":"This appointment is already booked."}.
        val raw = if (response.isSuccessful) response.body()?.string() else response.errorBody()?.string()
        val body = runCatching { org.json.JSONObject(raw.orEmpty()) }.getOrNull()
        val status = body?.opt("status")?.toString()?.toIntOrNull()
        when {
            // A body we can't read, or one without a status, still counts as booked.
            response.isSuccessful && (status == null || status == 1) -> {
                val visitNo = body?.optJSONArray("responseValue")?.optJSONObject(0)
                    ?.optString("visitNo")?.takeIf { it.isNotBlank() && it != "null" }
                DomainResult.Success(visitNo)
            }
            // ApiHelper's offline answer.
            response.code() == 504 && raw.orEmpty().startsWith("No Connection") ->
                DomainResult.Error(BookingException("No internet connection. Check your network and try again."))
            // ApiHelper's answer when the request itself failed (timeout, DNS, …).
            raw.orEmpty().startsWith("Exception:") ->
                DomainResult.Error(BookingException("Couldn't reach the server. Check your connection and try again."))
            else -> DomainResult.Error(BookingException(bookingRefusalMessage(body, response.code())))
        }
    } catch (e: Exception) { DomainResult.Error(BookingException("Couldn't reach the server. Check your connection and try again.")) }

    /** The server's reason for refusing a booking, or a plain fallback for the patient. */
    private fun bookingRefusalMessage(body: org.json.JSONObject?, code: Int): String {
        val generic = setOf("", "null", "failure", "failed", "error", "success")
        val reason = (body?.opt("responseValue") as? String)?.trim()?.takeIf { it.lowercase() !in generic }
            ?: body?.optString("message")?.trim()?.takeIf { it.lowercase() !in generic }
        return when {
            reason == null && code >= 500 -> "The clinic's server is having trouble right now. Please try again in a few minutes."
            reason == null -> "This appointment couldn't be booked. Please try a different time."
            reason.contains("already booked", ignoreCase = true) ->
                "$reason If you already have an appointment with this doctor on this day, you'll find it in My Appointments; otherwise please pick another time."
            else -> reason
        }
    }

    override suspend fun fetchUpcomingAppointments(pid: String, clientId: String): DomainResult<List<UpcomingAppointmentItem>> = try {
        val params = mapOf("pid" to pid, "ClientId" to clientId)
        val response = ApiHelper().callApi(context, endpoints.FETCH_UPCOMING_APPOINTMENT_LIST, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicGet(url = url, params = params)
        }
        val json = if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        val list = if (!json.isNullOrEmpty()) AppGson.fromJson(json, UpcomingAppointmentsResponse::class.java).responseValue else emptyList()
        DomainResult.Success(list)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun fetchAppointmentHistory(pid: String, clientId: String, userId: String): DomainResult<List<AppointmentHistoryItem>> = try {
        val params = mapOf("pid" to pid, "clientId" to clientId, "userId" to userId)
        val response = ApiHelper().callApi(context, endpoints.APPOINTMENT_HISTORY, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicGet(url = url, params = params)
        }
        val json = if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        val list = if (!json.isNullOrEmpty()) AppGson.fromJson(json, AppointmentHistoryResponse::class.java).responseValue else emptyList()
        DomainResult.Success(list)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun fetchShiftTypeSetting(doctorId: String, clientId: String): DomainResult<List<com.critetiontech.ctvitalio.model.ShiftTypeSetting>> = try {
        val params = mapOf("assigneduserId" to doctorId, "clientId" to clientId)
        val response = ApiHelper().callApi(context, endpoints.FETCH_SHIFT_TYPE_SETTING, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicGet(url = url, params = params)
        }
        val json = if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        val list = if (!json.isNullOrEmpty()) AppGson.fromJson(json, com.critetiontech.ctvitalio.model.ShiftTypeSettingResponse::class.java).responseValue else emptyList()
        DomainResult.Success(list)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun fetchDoctorShiftConfig(doctorId: String, clientId: String): DomainResult<com.critetiontech.ctvitalio.model.Doctor?> = try {
        val params = mapOf("doctorId" to doctorId, "clientId" to clientId)
        val json = prefs.getData(key = "${endpoints.FETCH_DOCTOR_SHIFT_CONFIG}_$doctorId", shouldSave = true) {
            val response = ApiHelper().callApi(context, endpoints.FETCH_DOCTOR_SHIFT_CONFIG, showNoConnectionToast = false) { url ->
                ApiClients.module4082.dynamicGet(url = url, params = params)
            }
            if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        }
        val doctor = if (!json.isNullOrEmpty()) AppGson.fromJson(json, com.critetiontech.ctvitalio.model.SingleDoctorResponse::class.java).responseValue else null
        DomainResult.Success(doctor)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun fetchSchedule(doctorId: String, clientId: String, dayId: String): DomainResult<List<com.critetiontech.ctvitalio.model.DoctorSchedule>> = try {
        val params = mapOf("doctorId" to doctorId, "clientId" to clientId, "dayId" to dayId)
        val response = ApiHelper().callApi(context, endpoints.FETCH_SCHEDULE, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicGet(url = url, params = params)
        }
        val json = if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        val list = if (!json.isNullOrEmpty()) AppGson.fromJson(json, com.critetiontech.ctvitalio.model.ScheduleResponse::class.java).responseValue else emptyList()
        DomainResult.Success(list)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun getLatestToken(doctorId: String, scheduleDate: String, shiftId: String, departmentId: String, clientId: String): DomainResult<List<com.critetiontech.ctvitalio.model.LatestToken>> = try {
        val params = mapOf("doctorId" to doctorId, "targetDate" to scheduleDate, "shiftId" to shiftId, "clientId" to clientId)
        val response = ApiHelper().callApi(context, endpoints.GET_LATEST_TOKEN, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicGet(url = url, params = params)
        }
        val json = if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        val list = if (!json.isNullOrEmpty()) AppGson.fromJson(json, com.critetiontech.ctvitalio.model.LatestTokenResponse::class.java).responseValue else emptyList()
        DomainResult.Success(list)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun fetchConsent(clientId: String): DomainResult<List<com.critetiontech.ctvitalio.model.ConsentItem>> = try {
        val params = mapOf("clientId" to clientId)
        val response = ApiHelper().callApi(context, endpoints.FETCH_CONSENT, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicGet(url = url, params = params)
        }
        val json = if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        val list = if (!json.isNullOrEmpty()) AppGson.fromJson(json, com.critetiontech.ctvitalio.model.ConsentResponse::class.java).responseValue else emptyList()
        DomainResult.Success(list)
    } catch (e: Exception) { DomainResult.Error(e) }

    override suspend fun addConsent(params: Map<String, Any>): DomainResult<String?> = try {
        val response = ApiHelper().callApi(context, endpoints.ADD_CONSENT, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicRawPost(url = url, body = params)
        }
        val json = if (response.isSuccessful) response.body()?.string() else throw response.serverError()
        val msg = if (!json.isNullOrEmpty()) AppGson.fromJson(json, com.critetiontech.ctvitalio.model.AddConsentResponse::class.java).message else null
        DomainResult.Success(msg)
    } catch (e: Exception) { DomainResult.Error(e) }
}
