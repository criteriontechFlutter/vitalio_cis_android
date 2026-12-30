package com.critetiontech.ctvitalio.viewmodel.profile

import com.critetiontech.ctvitalio.domain.model.ServerException
import com.critetiontech.ctvitalio.data.remote.network.reasonOr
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AllergyViewModel : ViewModel() {

    private val fetchAllergiesUseCase = AppDependencies.fetchAllergies()
    private val addAllergyUseCase = AppDependencies.addAllergy()
    private val updateAllergyUseCase = AppDependencies.updateAllergy()
    private val deleteAllergyUseCase = AppDependencies.deleteAllergy()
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

    /** True while an allergy is being deleted; [deleteDone] turns true when that ends. */
    private val _deleting = MutableStateFlow(false)
    val deleting: StateFlow<Boolean> = _deleting
    private val _deleteDone = MutableStateFlow(false)
    val deleteDone: StateFlow<Boolean> = _deleteDone

    /** True during a pull-to-refresh, while the current list stays on screen. */
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    fun refresh() {
        if (_refreshing.value || _loading.value) return
        fetchAllergies(asRefresh = true)
    }

    fun fetchAllergies(asRefresh: Boolean = false) {
        viewModelScope.launch { load(asRefresh) }
    }

    private suspend fun load(asRefresh: Boolean) {
        // A refresh keeps the list visible (refreshing flag); a first load shows the spinner (loading flag)
        val busy = if (asRefresh) _refreshing else _loading
        coroutineScope {
            busy.value = true
            _errorMessage.value = null
            val patient = prefs.getPatient() ?: run { busy.value = false; return@coroutineScope }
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
            } catch (e: CancellationException) {
                throw e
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
            val allergyEntry = listOf(mapOf("detailID" to 0, "detailsDate" to now, "details" to details.ifBlank { defaultDetails(substanceName) }, "substanceName" to substanceName, "allergy" to severity, "reaction" to reaction))

            // Body matches the swagger AddAllergies schema exactly (additionalProperties: false);
            // typeAllergy goes in the query string, and the server derives pdmId (7 food / 8 medicine) from it.
            val body = mapOf(
                "uhId" to patient.uhId,
                "jsonAllergies" to Gson().toJson(allergyEntry),
                "userId" to 0,
                "clientId" to patient.clientId,
                "isFromPatient" to true
            )

            when (val r = addAllergyUseCase(typeAllergy, body)) {
                is DomainResult.Success -> { _addSuccess.value = true; Haptics.success(); fetchAllergies() }
                is DomainResult.Error -> { _errorMessage.value = r.reasonOr(R.string.profile_allergy_add_failed); Haptics.error(); Log.e("AllergyVM", r.exception.message.orEmpty()) }
            }
            _addLoading.value = false
        }
    }

    /** Saves the edited fields of [item]; its type can't be changed. */
    fun updateAllergy(item: AllergyItem, substanceName: String, severity: String, reaction: String, details: String) {
        if (_addLoading.value) return
        if (substanceName.isBlank()) { _errorMessage.value = text(R.string.profile_substance_required); return }
        val edited = item.copy(
            substanceName = substanceName,
            allergy = severity,
            reaction = reaction,
            details = details.ifBlank { defaultDetails(substanceName) },
        )
        viewModelScope.launch {
            _addLoading.value = true
            _errorMessage.value = null
            var reason: String? = null
            val saved = when (val r = updateAllergyUseCase(edited)) {
                is DomainResult.Success -> {
                    load(asRefresh = true)
                    // The server says success even when it changed nothing, so look at the record.
                    find(item.id)?.let {
                        it.substanceName == edited.substanceName && it.allergy == edited.allergy && it.reaction == edited.reaction
                    } == true
                }
                is DomainResult.Error -> { Log.e("AllergyVM", r.exception.message.orEmpty()); reason = (r.exception as? ServerException)?.reason; false }
            }
            if (saved) { _addSuccess.value = true; Haptics.success() }
            else { _errorMessage.value = reason ?: text(R.string.profile_allergy_update_failed); Haptics.error() }
            _addLoading.value = false
        }
    }

    fun deleteAllergy(item: AllergyItem) {
        if (_deleting.value) return
        viewModelScope.launch {
            _deleting.value = true
            _errorMessage.value = null
            var reason: String? = null
            val gone = when (val r = deleteAllergyUseCase(item.id)) {
                is DomainResult.Success -> {
                    load(asRefresh = true)
                    find(item.id) == null
                }
                is DomainResult.Error -> { Log.e("AllergyVM", r.exception.message.orEmpty()); reason = (r.exception as? ServerException)?.reason; false }
            }
            if (gone) Haptics.success()
            else { _errorMessage.value = reason ?: text(R.string.profile_allergy_delete_failed); Haptics.error() }
            _deleteDone.value = true
            _deleting.value = false
        }
    }

    private fun find(id: Int) = (_medicineAllergies.value + _foodAllergies.value).firstOrNull { it.id == id }

    private fun text(res: Int) = MyApplication.appContext.getString(res)

    fun resetDeleteDone() { _deleteDone.value = false }
    fun resetAddSuccess() { _addSuccess.value = false }
    fun clearError() { _errorMessage.value = null }
}

/** The note saved when the patient writes none. */
internal fun defaultDetails(substanceName: String) = "Patient reports allergy to $substanceName."
