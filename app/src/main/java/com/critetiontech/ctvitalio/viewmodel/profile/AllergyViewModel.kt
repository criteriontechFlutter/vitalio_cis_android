package com.critetiontech.ctvitalio.viewmodel.profile

import com.critetiontech.ctvitalio.ui.feedback.Haptics

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.AllergyItem
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.utils.MyApplication
import com.google.gson.Gson
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AllergyViewModel : ViewModel() {

    private val fetchAllergiesUseCase = AppDependencies.fetchAllergies()
    private val addAllergyUseCase = AppDependencies.addAllergy()
    private val prefs = AppDependencies.prefs

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _addLoading = MutableStateFlow(false)
    val addLoading: StateFlow<Boolean> = _addLoading

    private val _medicineAllergies = MutableStateFlow<List<AllergyItem>>(emptyList())
    val medicineAllergies: StateFlow<List<AllergyItem>> = _medicineAllergies

    private val _foodAllergies = MutableStateFlow<List<AllergyItem>>(emptyList())
    val foodAllergies: StateFlow<List<AllergyItem>> = _foodAllergies

    /** The last load failed (offline or server error); the lists may be incomplete or empty. */
    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _addSuccess = MutableStateFlow(false)
    val addSuccess: StateFlow<Boolean> = _addSuccess

    /** True during a pull-to-refresh, while the current list stays on screen. */
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    fun refresh() {
        if (_refreshing.value || _loading.value) return
        fetchAllergies(asRefresh = true)
    }

    fun fetchAllergies(asRefresh: Boolean = false) {
        // A refresh keeps the list visible (refreshing flag); a first load shows the spinner (loading flag)
        val busy = if (asRefresh) _refreshing else _loading
        viewModelScope.launch {
            busy.value = true
            _errorMessage.value = null
            val patient = prefs.getPatient() ?: run { busy.value = false; return@launch }
            try {
                val medJob = async { fetchAllergiesUseCase(patient.uhId, patient.clientId, "MedicineAllergy") }
                val foodJob = async { fetchAllergiesUseCase(patient.uhId, patient.clientId, "FoodAllergy") }
                var failed = false
                when (val med = medJob.await()) {
                    is DomainResult.Success -> _medicineAllergies.value = med.data
                    is DomainResult.Error -> { failed = true; Log.e("AllergyVM", med.exception.message.orEmpty()) }
                }
                when (val food = foodJob.await()) {
                    is DomainResult.Success -> _foodAllergies.value = food.data
                    is DomainResult.Error -> { failed = true; Log.e("AllergyVM", food.exception.message.orEmpty()) }
                }
                // Never let a failed load pass for "no allergies": that is a safety statement
                _loadFailed.value = failed
                if (failed && (_medicineAllergies.value.isNotEmpty() || _foodAllergies.value.isNotEmpty())) {
                    _errorMessage.value = MyApplication.appContext.getString(R.string.profile_allergies_load_failed)
                }
            } catch (e: Exception) {
                _loadFailed.value = true
                _errorMessage.value = MyApplication.appContext.getString(R.string.profile_allergies_load_failed)
            } finally {
                busy.value = false
            }
        }
    }

    fun addAllergy(substanceName: String, severity: String, reaction: String, details: String, typeAllergy: String) {
        if (substanceName.isBlank()) { _errorMessage.value = MyApplication.appContext.getString(R.string.profile_substance_required); return }
        viewModelScope.launch {
            _addLoading.value = true
            _errorMessage.value = null
            val patient = prefs.getPatient() ?: run { _addLoading.value = false; return@launch }
            val now = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val allergyEntry = listOf(mapOf("detailID" to 0, "detailsDate" to now, "details" to details.ifBlank { "Patient reports allergy to $substanceName." }, "substanceName" to substanceName, "allergy" to severity, "reaction" to reaction))

            // Body matches the swagger AddAllergies schema exactly (additionalProperties: false);
            // typeAllergy goes in the query string, and the server derives pdmId (7 food / 8 medicine) from it.
            val body = mapOf(
                "uhId" to patient.uhId,
                "jsonAllergies" to Gson().toJson(allergyEntry),
                "userId" to 0,
                "clientId" to patient.clientId,
                "isFromPatient" to true
            )
            Log.d("AllergyVM", "addAllergy[$typeAllergy]: $body")

            when (val r = addAllergyUseCase(typeAllergy, body)) {
                is DomainResult.Success -> { _addSuccess.value = true; Haptics.success(); fetchAllergies() }
                is DomainResult.Error -> { _errorMessage.value = MyApplication.appContext.getString(R.string.profile_allergy_add_failed); Haptics.error(); Log.e("AllergyVM", r.exception.message.orEmpty()) }
            }
            _addLoading.value = false
        }
    }

    fun resetAddSuccess() { _addSuccess.value = false }
    fun clearError() { _errorMessage.value = null }
}
