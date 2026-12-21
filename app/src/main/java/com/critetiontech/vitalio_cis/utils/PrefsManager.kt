package com.critetiontech.ctvitalio.utils
import android.content.Context
import android.util.Log
import androidx.core.content.edit
 import com.google.gson.Gson


data class PatientResponse(
    val status: Int,
    val message: String,
    val responseValue: List<Patient>
)

/**
 * VerifyOTP's patient. Text fields are nullable on purpose: Gson writes a JSON null straight into the
 * field (ignoring Kotlin's non-null type and the default), so a non-null String here would crash login
 * for any patient with, say, no height or email on file.
 */
data class VerifyOtpPatient(
    val pid: Int = 0,
    val pmId: Int = 0,
    val uhId: String? = "",
    val firstName: String? = "",
    val lastName: String? = null,
    val profileURL: String? = null,
    val mobileNo: String? = "",
    val emailId: String? = "",
    val address: String? = "",
    val loginDateTime: String? = "",
    val age: String? = "",
    val ageType: String? = "",
    val dob: String? = "",
    val genderId: Int = 0,
    val cityId: Int = 0,
    val stateId: Int = 0,
    val clientId: Int = 0,
    val height: String? = "",
    val weight: String? = "",
    val bloodGroupId: Int = 0,
    val joinedOn: String? = "",
    val lastVisitDate: String? = null,
    val patientStatus: String? = null,
    val crNo: String? = null      // CR Number — used by PatientOPDAllHistory API
)

data class VerifyOtpResponse(
    val status: Int = 0,
    val message: String = "",
    val responseValue: VerifyOtpPatient? = null
)

data class Patient(
    val pid: Int,
    val uhId: String,
    val firstName: String,
    val lastName: String?,
    val dob: String,
    val genderId: Int,
    val countryCallingCode: String,
    val mobileNo: String,
    val emailAddress: String,
    val age: String,
    val guardianRelationId: Int,
    val guardianName: String,
    val countryId: Int,
    val stateId: Int,
    val cityId: Int,
    val address: String,
    val imageUrl: String,
    val bloodGroupId: Int,
    val zip: String,
    val isActive: Boolean,
    val clientId: Int,
    val departmentName: String?,
    val cityName: String,
    val stateName: String,
    val countryName: String,
    val genderName: String,
    val guardianRelationName: String?,
    val bloodGroupName: String?,
    val crNo: String? = null,  // CR Number — required by PatientOPDAllHistory API
    // Nullable: patients saved before these existed come back from Gson with null
    val height: String? = null, // as the login API sends it, e.g. "176.00/cm"
    val weight: String? = null  // e.g. "76.00/kg"
)

fun genderNameFor(id: Int): String = when (id) {
    1 -> "Male"
    2 -> "Female"
    else -> "Other"
}

fun bloodGroupNameFor(id: Int): String? = when (id) {
    1 -> "A+"; 2 -> "A-"; 3 -> "B+"; 4 -> "B-"
    5 -> "O+"; 6 -> "O-"; 7 -> "AB+"; 8 -> "AB-"
    else -> null
}

/** The server sends photo paths with backslashes ("…/Upload\\Image\\x.jpg") and sometimes without a host. */
fun profileImageUrl(raw: String?): String {
    val path = raw?.trim()?.replace('\\', '/').orEmpty()
    if (path.isBlank()) return ""
    if (path.startsWith("http")) return path
    return com.critetiontech.ctvitalio.config.ApiConfig.MODULE_4082 + path.trimStart('/')
}

/**
 * Tags a photo URL with a version so image caches fetch the new photo even when the server
 * keeps the same file name. Replaces an earlier `v=` tag instead of stacking them.
 */
fun withPhotoVersion(url: String, version: Long): String {
    if (url.isBlank()) return url
    val base = url.substringBefore('?')
    val kept = url.substringAfter('?', "").split('&')
        .filter { it.isNotBlank() && !it.startsWith("v=") }
    return base + "?" + (kept + "v=$version").joinToString("&")
}
data class EmployeeGoal(
    val pid: Int,
    val vmId: Int,
    val vitalName: String,
    val targetValue: Int,
    val unit: String
)
class PrefsManager(context: Context) {
    private val sharedPref = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = AppGson

    companion object {
        /**
         * Bumped on every [savePatient]. Screens that show patient data (dashboard avatar, drawer)
         * collect it so a new photo or name appears without reopening them.
         */
        private val _patientRevision = kotlinx.coroutines.flow.MutableStateFlow(0)
        val patientRevision: kotlinx.coroutines.flow.StateFlow<Int> = _patientRevision

        const val PREFS_NAME = "patient_prefs"
        const val KEY_PATIENT = "current_patient"
        private const val KEY_Allergies = "allergies_length"
        private const val KEY_Emergency = "Emergency_length"
        private const val KEY_SmartWatch = "SmartWatch_length"
        private const val KEY_DEVICE_TOKEN = "deviceToken"
        private const val KEY_IS_DARK_THEME = "is_dark_theme"
        private const val KEY_LINKED_MEMBERS = "linked_members"

        /** Device-level keys that survive a member switch; everything else in these prefs belongs to the patient. */
        private val DEVICE_KEYS = setOf(KEY_IS_DARK_THEME, KEY_DEVICE_TOKEN, KEY_LINKED_MEMBERS)
    }

    /** Every patient linked to the logged-in mobile number, saved after OTP verification. */
    fun saveLinkedMembers(members: List<Patient>) {
        sharedPref.edit { putString(KEY_LINKED_MEMBERS, gson.toJson(members)) }
    }

    fun getLinkedMembers(): List<Patient> = try {
        val json = sharedPref.getString(KEY_LINKED_MEMBERS, null)
        if (json.isNullOrBlank()) emptyList()
        else gson.fromJson(json, Array<Patient>::class.java)?.toList().orEmpty()
    } catch (e: Exception) {
        emptyList()
    }

    /**
     * Removes the current patient and every patient-scoped cache (API responses cached by [getData],
     * smart-ring tokens, counts) but keeps device settings and the linked members.
     */
    fun clearPatientScopedData() {
        val keys = sharedPref.all.keys - DEVICE_KEYS
        // Patient first, in its own edit, so watch-sync listeners see it go
        sharedPref.edit { remove(KEY_PATIENT) }
        sharedPref.edit { keys.forEach { remove(it) } }
    }
    fun saveTheme(isDark: Boolean) {
        sharedPref.edit().putBoolean(KEY_IS_DARK_THEME, isDark).apply()
    }


    fun saveString(context: Context, key: String, value: String) {
        sharedPref.edit { putString(key, value) }
    }

    fun getString(context: Context, key: String): String? {
        return sharedPref.getString(key, null)
    }

    fun getTheme(): Boolean {
        return sharedPref.getBoolean(KEY_IS_DARK_THEME, false) // default LIGHT
    }
    // Save patient object
    fun savePatient(patient: Patient) {
        sharedPref.edit {
            putString(KEY_PATIENT, gson.toJson(patient))
        }
        _patientRevision.value++
    }



    fun saveSmartWatch(smartWatchLength: String) {
        sharedPref.edit {
            putString(KEY_SmartWatch,smartWatchLength)
        }
    }


    fun saveDeviceToken(deviceToken: String) {
        sharedPref.edit {
            putString(KEY_DEVICE_TOKEN,deviceToken)
        }
    }

    fun getDeviceToken(): String? {
        return sharedPref.getString(KEY_DEVICE_TOKEN, null)

    }

    // Retrieve patient with null safety
    fun getPatient(): Patient? {
        return try {
            gson.fromJson(
                sharedPref.getString(KEY_PATIENT, null),
                Patient::class.java
            )
        } catch (e: Exception) {
            null
        }
    }
    fun getAllergies(): String? {
        return try {

            return sharedPref.getString(KEY_Allergies, "")
        } catch (e: Exception) {
            ""
        }
    }

    fun getEmergency(): String? {
        return try {

            return sharedPref.getString(KEY_Emergency, "")
        } catch (e: Exception) {
            ""
        }
    }
    fun getSmartWatch(): String? {
        return try {

            return sharedPref.getString(KEY_SmartWatch, "")
        } catch (e: Exception) {
            ""
        }
    }

    // Clear patient data
    fun clearPatient() {
        sharedPref.edit { remove(KEY_PATIENT) }
        sharedPref.edit { remove(KEY_Allergies) }
        sharedPref.edit { remove(KEY_Emergency) }
        sharedPref.edit { remove(KEY_SmartWatch) }
        sharedPref.edit { remove(KEY_DEVICE_TOKEN) }
    }

    // Optional: Direct property access

    suspend fun getData(
        key: String,
        shouldSave: Boolean = true,
        apiCall: suspend () -> String?
    ): String? = try {
        val apiResult = apiCall()

        if (!apiResult.isNullOrEmpty()) {
            if (shouldSave) {
                save(key, apiResult)
            }

            apiResult  // ✅ Directly return API result
        } else {
            val localData = get(key, String::class.java)
            Log.d("CACHE", "API empty, fallback to cache for $key")
            localData
        }
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        val localData = get(key, String::class.java)
        Log.d("CACHE", "API failed, fallback to cache for $key: ${e.message}")
        // Offline with nothing saved: the failure must reach the screen. Returning null here read
        // as "no records" and showed e.g. "No allergies recorded yet" to a patient who was offline.
        // A server answer (some lists come back as HTTP 400 "No record found") keeps meaning empty.
        val offline = !NetworkUtils.isConnected(MyApplication.appContext) ||
            !com.critetiontech.ctvitalio.network.ServerReachability.reachable.value
        if (localData.isNullOrEmpty() && offline) throw e
        localData
    }

//    suspend fun <T> getData(
//        key: String,
//        clazz: Class<T>,
//        shouldSave: Boolean = true, // 🔥 NEW FLAG
//        apiCall: suspend () -> T?
//    ): T? {
//        return withContext(Dispatchers.IO) {
//
//            try {
//                // 🔥 1️⃣ API CALL
//                val apiResult = apiCall()
//
//                if (apiResult != null) {
//
//                    // 🔥 2️⃣ SAVE ONLY IF ALLOWED
//                    if (shouldSave) {
//                        save(key, apiResult)
//                        val localData = get(key, clazz)
//                        Log.d("CACHE", "Saved tonnnnn local"+localData.toString())
//                    } else {
//                        Log.d("CACHE", "Save skipped (shouldSave = false)")
//                    }
//
//                    // 🔥 3️⃣ RETURN DIRECT RESULT (no need to re-fetch)
//                    return@withContext apiResult
//                }
//
//            } catch (e: Exception) {
//                Log.e("CACHE", "API Failed: ${e.message}")
//            }
//
//            // 🔥 4️⃣ FALLBACK TO LOCAL
//            val localData = get(key, clazz)
//
//            if (localData != null) {
//                Log.d("CACHE", "Fetched from local: ${Gson().toJson(localData)}")
//            } else {
//                Log.d("CACHE", "No local data found")
//            }
//
//            return@withContext localData
//        }
//    }

    // Save any object to SharedPreferences as JSON
    private fun <T> save(key: String, obj: T) {
        val json = gson.toJson(obj)
        sharedPref.edit().putString(key, json).apply()
    }

    // Get object from SharedPreferences
    fun <T> get(key: String, clazz: Class<T>): T? {
        val json = sharedPref.getString(key, null) ?: return null
        return try {
            gson.fromJson(json, clazz)
        } catch (e: Exception) {
            null
        }
    }

    // Optional: clear key
    fun clearKey(key: String) {
        sharedPref.edit().remove(key).apply()
    }

    // Optional: clear all
    fun clearAll() {
        // Remove the patient separately first: below API 30, clear() doesn't notify listeners (watch sync)
        sharedPref.edit().remove(KEY_PATIENT).apply()
        sharedPref.edit().clear().apply()
    }
}