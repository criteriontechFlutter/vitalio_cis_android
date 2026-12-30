package com.critetiontech.ctvitalio.viewmodel.report


import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.InsertMedicineRequest
import com.critetiontech.ctvitalio.model.MedicalDetailMedicine
import com.critetiontech.ctvitalio.model.MedicalDetailsValue
import com.critetiontech.ctvitalio.model.MedicalSummaryItem
import com.critetiontech.ctvitalio.reminder.MedicineReminderScheduler
import com.critetiontech.ctvitalio.ui.feedback.Haptics
import com.critetiontech.ctvitalio.utils.MyApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface RxUiState<out T> {
    data object Loading : RxUiState<Nothing>
    data class Error(val message: String) : RxUiState<Nothing>
    data class Success<T>(val data: T) : RxUiState<T>
}

private data class PatientKeys(val uhid: String, val clientId: String, val userId: String)

/** Null when there is no usable login: no silent fallback to another hospital's clientId. */
private fun patientKeys(): PatientKeys? {
    val patient = AppDependencies.prefs.getPatient() ?: return null
    if (patient.uhId.isBlank() || patient.pid <= 0 || patient.clientId <= 0) return null
    return PatientKeys(uhid = patient.uhId, clientId = patient.clientId.toString(), userId = patient.pid.toString())
}

private fun str(id: Int, vararg args: Any): String = MyApplication.appContext.getString(id, *args)

/** Why a prescription load failed, in words: offline says so instead of "Something went wrong". */
private fun loadFailedText(): String {
    val online = com.critetiontech.ctvitalio.network.ServerReachability.reachable.value &&
        com.critetiontech.ctvitalio.utils.NetworkUtils.isConnected(MyApplication.appContext)
    return str(if (online) R.string.load_failed_server else R.string.load_failed_offline)
}

// List ViewModel

class PrescriptionHistoryViewModel : ViewModel() {

    private val _state = MutableStateFlow<RxUiState<List<MedicalSummaryItem>>>(RxUiState.Loading)
    val state: StateFlow<RxUiState<List<MedicalSummaryItem>>> = _state.asStateFlow()

    /** True during a pull-to-refresh, while the current list stays on screen. */
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = RxUiState.Loading
            _state.value = fetch()
        }
    }

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            val result = fetch()
            // Keep what's on screen if the refresh failed and there was something to show
            if (result is RxUiState.Success || _state.value !is RxUiState.Success) _state.value = result
            _refreshing.value = false
        }
    }

    private suspend fun fetch(): RxUiState<List<MedicalSummaryItem>> {
        val keys = patientKeys() ?: return RxUiState.Error(str(R.string.report_error_patient_not_found))
        return when (val r = AppDependencies.fetchMedicalSummaries()(keys.uhid, keys.clientId, keys.userId)) {
            is DomainResult.Success -> RxUiState.Success(r.data)
            is DomainResult.Error -> {
                Log.e("PrescriptionHistoryVM", "Summary failed", r.exception)
                RxUiState.Error(loadFailedText())
            }
        }
    }
}

// Detail ViewModel

sealed interface RxReminderState {
    data object Idle : RxReminderState
    data object Saving : RxReminderState
    data class Added(val count: Int) : RxReminderState
    data object Failed : RxReminderState
}

class PrescriptionDetailViewModel : ViewModel() {

    private val _state = MutableStateFlow<RxUiState<MedicalDetailsValue>>(RxUiState.Loading)
    val state: StateFlow<RxUiState<MedicalDetailsValue>> = _state.asStateFlow()

    private val _reminders = MutableStateFlow<RxReminderState>(RxReminderState.Idle)
    val reminders: StateFlow<RxReminderState> = _reminders.asStateFlow()

    private var loadedPmId: Int? = null

    fun load(pmId: Int, force: Boolean = false) {
        if (!force && loadedPmId == pmId && _state.value is RxUiState.Success) return
        loadedPmId = pmId
        viewModelScope.launch {
            _state.value = RxUiState.Loading
            val keys = patientKeys()
            if (keys == null) {
                _state.value = RxUiState.Error(str(R.string.report_error_patient_not_found))
                return@launch
            }
            _state.value = when (val r = AppDependencies.fetchMedicalDetails()(pmId, keys.clientId, keys.userId)) {
                is DomainResult.Success -> RxUiState.Success(r.data)
                is DomainResult.Error -> {
                    Log.e("PrescriptionDetailVM", "Details failed", r.exception)
                    RxUiState.Error(loadFailedText())
                }
            }
        }
    }

    /**
     * Puts the prescribed medicines into the patient's medicine schedule (the same API the
     * Upload Prescription flow uses), so reminders ring for them. Starts today and ends after each
     * medicine's duration.
     */
    fun addToReminders(medicines: List<MedicalDetailMedicine>) {
        if (_reminders.value == RxReminderState.Saving) return
        val patient = AppDependencies.prefs.getPatient()
        val usable = medicines.filter { it.drugId > 0 }
        if (patient == null || patient.pid <= 0 || patient.clientId <= 0 || usable.isEmpty()) {
            _reminders.value = RxReminderState.Failed
            return
        }
        viewModelScope.launch {
            _reminders.value = RxReminderState.Saving
            val today = LocalDate.now()
            var added = 0
            for (med in usable) {
                val request = InsertMedicineRequest(
                    pid = "${patient.pid}",
                    medicineId = med.drugId,
                    dosageType = med.dosageForm?.takeIf { it.isNotBlank() } ?: "Tablet",
                    dosageStrength = med.dosageStrength?.trim()?.toDoubleOrNull()?.toInt() ?: 0,
                    frequency = "Every day",
                    frequencyValue = "0",
                    weekDays = "",
                    monthDates = "",
                    instructions = med.remark?.trim()?.takeIf { it.isNotEmpty() && it != "0" } ?: "As Prescribed",
                    timeSlotsJson = timeSlotsFor(med.doseFrequency),
                    startdate = today.toString(),
                    enddate = today.plusDays(durationDays(med.duration)).toString(),
                    clientId = "${patient.clientId}",
                )
                when (val r = AppDependencies.insertMedicine()(request)) {
                    is DomainResult.Success -> if (r.data.status == 1) added++
                        else Log.w("PrescriptionDetailVM", "medicine not added: status ${r.data.status}")
                    is DomainResult.Error -> Log.e("PrescriptionDetailVM", "medicine not added: ${r.exception.message}")
                }
            }
            if (added > 0) {
                Haptics.success()
                _reminders.value = RxReminderState.Added(added)
                // Ring for the new doses without waiting for the daily resync
                runCatching { MedicineReminderScheduler.sync(MyApplication.appContext) }
            } else {
                Haptics.error()
                _reminders.value = RxReminderState.Failed
            }
        }
    }

    fun reminderMessageShown() {
        if (_reminders.value is RxReminderState.Failed) _reminders.value = RxReminderState.Idle
    }

    companion object {
        /** "Once a Day (24 Hourly)", "Twice a Day (12 Hourly)", … → the schedule's time slots. */
        fun timeSlotsFor(doseFrequency: String?): String {
            val f = doseFrequency.orEmpty().lowercase()
            val slots = when {
                "four" in f || "6 hourly" in f || "qid" in f -> listOf("08:00", "12:00", "16:00", "21:00")
                "thrice" in f || "three" in f || "8 hourly" in f || "tds" in f || "tid" in f -> listOf("08:00", "14:00", "21:00")
                "twice" in f || "12 hourly" in f || "bd" == f.trim() || "bid" in f -> listOf("08:00", "21:00")
                "night" in f || "bedtime" in f || "hs" == f.trim() -> listOf("21:00")
                else -> listOf("08:00")
            }
            return slots.joinToString(prefix = "[", postfix = "]") { """{"timeSlot":"$it"}""" }
        }

        /** The API sends duration in days ("2", "10"); fall back to a week when it's missing. */
        fun durationDays(duration: String?): Long =
            duration?.trim()?.toLongOrNull()?.takeIf { it > 0 } ?: 7L
    }
}
