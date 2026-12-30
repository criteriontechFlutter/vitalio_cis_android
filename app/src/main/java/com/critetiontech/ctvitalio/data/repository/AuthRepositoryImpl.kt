package com.critetiontech.ctvitalio.data.repository

import com.critetiontech.ctvitalio.utils.AppGson

import android.content.Context
import com.critetiontech.ctvitalio.data.remote.auth.SessionTokens
import com.critetiontech.ctvitalio.data.remote.auth.TokenAuth
import com.critetiontech.ctvitalio.data.remote.auth.Tokens
import com.critetiontech.ctvitalio.data.remote.auth.VitalioAuth
import com.critetiontech.ctvitalio.data.remote.network.ApiClients
import com.critetiontech.ctvitalio.data.remote.network.ApiHelper
import com.critetiontech.ctvitalio.data.remote.network.ApiEndpoints
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.model.LoginPatient
import com.critetiontech.ctvitalio.domain.repository.AuthRepository
import com.critetiontech.ctvitalio.model.Patient
import com.critetiontech.ctvitalio.utils.PrefsManager
import com.critetiontech.ctvitalio.model.VerifyOtpPatient
import com.critetiontech.ctvitalio.model.VerifyOtpResponse
import com.critetiontech.ctvitalio.utils.bloodGroupNameFor
import com.critetiontech.ctvitalio.utils.genderNameFor
import com.critetiontech.ctvitalio.utils.profileImageUrl
import com.critetiontech.ctvitalio.utils.resolveDeviceToken
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

data class SendOtpDto(
    val status: Int = 0,
    val message: String = "",
    val responseValue: SendOtpResponseValue = SendOtpResponseValue()
)

data class SendOtpResponseValue(
    val uhid: String? = null,
    val mobileNo: String? = null,
    val otp: Int? = null,
    val patientName: String? = null,
    val clientId: Int? = null,
    val isRegisterd: Int? = null,
    // Newer backend: one mobile can map to several patients, each with its own isRegisterd
    val patients: List<SendOtpPatient>? = null
) {
    /** Registered patients, from the new `patients` list or, for the old single-patient shape, the top-level fields. */
    fun registeredPatients(enteredKey: String): List<LoginPatient> {
        val list = patients.orEmpty()
            .filter { it.isRegisterd == 1 && !it.uhid.isNullOrBlank() }
            .map {
                LoginPatient(
                    uhid = it.uhid!!, name = it.displayName, email = it.email.orEmpty(), clientId = it.clientId,
                    imageUrl = profileImageUrl(it.profileUrl), age = it.age?.trim().orEmpty(), genderId = it.genderId
                )
            }
            .distinctBy { it.uhid }
        if (list.isNotEmpty() || !patients.isNullOrEmpty()) return list
        return if (isRegisterd == 1) {
            listOf(LoginPatient(uhid = uhid?.takeIf { it.isNotBlank() } ?: enteredKey, name = patientName.orEmpty(), clientId = clientId))
        } else emptyList()
    }
}

// The backend has sent both spellings (uhid/uhId, email/emailId) and both name shapes
data class SendOtpPatient(
    @SerializedName(value = "uhid", alternate = ["uhId", "UHID"]) val uhid: String? = null,
    val mobileNo: String? = null,
    @SerializedName(value = "email", alternate = ["emailId"]) val email: String? = null,
    val patientName: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    @SerializedName(value = "profileURL", alternate = ["profileUrl", "imageUrl"]) val profileUrl: String? = null,
    val age: String? = null,
    val genderId: Int? = null,
    val clientId: Int? = null,
    val isRegisterd: Int? = null
) {
    val displayName: String
        get() = patientName?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(firstName, lastName).joinToString(" ") { it.trim() }.trim()
}

/** SendLoginOtp's patients carry the same full profile as VerifyOTP; read them with VerifyOTP's model. */
private data class SendOtpProfilesDto(val responseValue: SendOtpProfiles? = null)
private data class SendOtpProfiles(val patients: List<VerifyOtpPatient>? = null)

/** Login's patient model → the app's saved [Patient]. Shared by VerifyOTP and the member list. */
fun VerifyOtpPatient.toPatient(): Patient = Patient(
    pid = pid, uhId = uhId.orEmpty(), firstName = firstName.orEmpty(), lastName = lastName,
    dob = dob.orEmpty(), genderId = genderId, mobileNo = mobileNo.orEmpty(), emailAddress = emailId.orEmpty(),
    age = age.orEmpty(), address = address.orEmpty(), cityId = cityId, stateId = stateId,
    bloodGroupId = bloodGroupId, clientId = clientId, countryCallingCode = "",
    guardianRelationId = 0, guardianName = "", countryId = 0, imageUrl = profileImageUrl(profileURL),
    // City/state come as ids only; Personal Info looks their names up once
    zip = "", isActive = true, departmentName = null, cityName = "", stateName = "",
    countryName = "", genderName = genderNameFor(genderId), guardianRelationName = null,
    bloodGroupName = bloodGroupNameFor(bloodGroupId),
    crNo = crNo,  // ← capture crNo from login response
    height = height?.takeIf { it.isNotBlank() },
    weight = weight?.takeIf { it.isNotBlank() }
)

/** Attaches each member's full profile from the SendLoginOtp body, matched by UHID. */
internal fun attachProfiles(members: List<LoginPatient>, body: String?): List<LoginPatient> {
    val profiles = runCatching {
        AppGson.fromJson(body, SendOtpProfilesDto::class.java)?.responseValue?.patients.orEmpty()
    }.getOrDefault(emptyList())
        .filter { !it.uhId.isNullOrBlank() && it.pid != 0 }
        .associateBy { it.uhId!! }
    return members.map { m -> profiles[m.uhid]?.let { m.copy(profile = it.toPatient()) } ?: m }
}

private const val HTTP_NOT_FOUND = 404
private const val HTTP_METHOD_NOT_ALLOWED = 405

@Singleton
class AuthRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: PrefsManager
) : AuthRepository {
    private val endpoints = ApiEndpoints

    override suspend fun sendOtp(mobile: String): DomainResult<List<LoginPatient>> = try {
        // Sent as query params AND JSON body: production still binds them from the query,
        // the testing build binds [FromBody] SendloginAppOtp. Each server ignores the other half.
        val request = mapOf<String, Any>(
            "key" to mobile,
            "deviceToken" to resolveDeviceToken(context),
            "ifLoggedOutFromAllDevices" to true
        )
        val response = ApiHelper().callApi(context, endpoints.corporateEmployeeLogin, showNoConnectionToast = true) { url ->
            ApiClients.module4082.queryAndBodyPost(url = url, params = request, body = request)
        }
        if (response.isSuccessful) {
            val body = response.body()?.string()
            val parsed = AppGson.fromJson(body, SendOtpDto::class.java)
            DomainResult.Success(attachProfiles(parsed.responseValue.registeredPatients(mobile), body))
        } else {
            DomainResult.Error(Exception("API Error: ${response.code()}"))
        }
    } catch (e: Exception) {
        DomainResult.Error(e)
    }

    override suspend fun verifyOtp(uhid: String, otp: String, deviceToken: String): DomainResult<Patient> = try {
        // The API documents otp as a number.
        val request = mapOf<String, Any>(
            "key" to uhid,
            "otp" to (otp.toIntOrNull() ?: 0),
            "deviceToken" to deviceToken,
            "ifLoggedOutFromAllDevices" to true
        )
        val response = ApiHelper().callApi(context, endpoints.verifyPatientOtp, showNoConnectionToast = true) { url ->
            val withToken = ApiClients.module4084.dynamicRawPost(url = url, body = request)
            // Staging and Production don't have the token sign-in yet; use the older API there.
            if (withToken.code() == HTTP_NOT_FOUND) verifyOtpWithoutToken(request) else withToken
        }
        if (response.isSuccessful) {
            val body = response.body()?.string()
            val parsed = AppGson.fromJson(body, VerifyOtpResponse::class.java)
            if (parsed.status == 1 && parsed.responseValue != null) {
                val patient = parsed.responseValue.toPatient()
                SessionTokens.set(Tokens.from(body))
                prefs.savePatient(patient)
                prefs.saveLoginUhid(uhid)
                DomainResult.Success(patient)
            } else {
                DomainResult.Error(Exception(parsed.message.ifEmpty { "OTP verification failed" }))
            }
        } else {
            // e.g. 401 {"status":0,"message":"No record found."} for a wrong OTP
            val message = runCatching {
                AppGson.fromJson(response.errorBody()?.string(), VerifyOtpResponse::class.java)?.message
            }.getOrNull()
            DomainResult.Error(Exception(message?.takeIf { it.isNotBlank() } ?: "API Error: ${response.code()}"))
        }
    } catch (e: Exception) {
        DomainResult.Error(e)
    }

    private suspend fun verifyOtpWithoutToken(request: Map<String, Any>): Response<ResponseBody> {
        val url = endpoints.verifyLogInOTPForSHFCApp
        val posted = ApiClients.module4082.dynamicRawPost(url = url, body = request)
        // Servers with an older build have this as a GET and answer 405 to a POST.
        return if (posted.code() == HTTP_METHOD_NOT_ALLOWED) ApiClients.module4082.dynamicGet(url = url, params = request)
        else posted
    }

    override suspend fun logout(uhid: String, deviceToken: String, tokens: Tokens?): DomainResult<Unit> = try {
        // The tokens are already off the phone by now, so this call carries its own.
        val headers = tokens?.let { mapOf(TokenAuth.HEADER to TokenAuth.BEARER + it.access) }.orEmpty()
        val params = mapOf("UHID" to uhid, "deviceToken" to deviceToken)
        val response = ApiHelper().callApi(context, endpoints.logout, showNoConnectionToast = false) { url ->
            ApiClients.module4082.dynamicGet(url = url, headers = headers, params = params)
        }
        tokens?.refresh?.let { refresh ->
            withContext(Dispatchers.IO) { runCatching { VitalioAuth.revoke(refresh) } }
        }
        when {
            response.isSuccessful -> DomainResult.Success(Unit)
            // HTTP 500 {"responseValue":"Already Logged Out"}: the server had ended this login before
            response.errorBody()?.string()?.contains("already logged out", ignoreCase = true) == true -> DomainResult.Success(Unit)
            else -> DomainResult.Error(Exception("API Error: ${response.code()}"))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DomainResult.Error(e)
    }
}
