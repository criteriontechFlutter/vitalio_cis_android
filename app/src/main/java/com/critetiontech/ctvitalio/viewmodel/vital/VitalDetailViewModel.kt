package com.critetiontech.ctvitalio.viewmodel.vital

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.Vital
import com.critetiontech.ctvitalio.model.VitalGraphEntry
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.ui.feedback.Haptics
import com.critetiontech.ctvitalio.utils.MyApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.critetiontech.ctvitalio.data.offline.PendingEntries

class VitalDetailViewModel : ViewModel() {

    private val fetchLastVitalUseCase = AppDependencies.fetchLastVital()
    private val addVitalUseCase = AppDependencies.addVital()
    private val fetchVitalAnalyticsUseCase = AppDependencies.fetchVitalAnalytics()
    private val prefs = AppDependencies.prefs

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _addLoading = MutableStateFlow(false)
    val addLoading: StateFlow<Boolean> = _addLoading

    /** Patient-facing reason the last save failed; cleared when a new save starts. */
    private val _addError = MutableStateFlow<String?>(null)
    val addError: StateFlow<String?> = _addError
    fun clearAddError() { _addError.value = null }

    private val _vitalList = MutableStateFlow<List<Vital>>(emptyList())
    val vitalList: StateFlow<List<Vital>> = _vitalList

    /** The last load failed with nothing saved, so an empty list doesn't mean "no vitals". */
    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed

    private val _analyticsData = MutableStateFlow<List<VitalGraphEntry>>(emptyList())
    val analyticsData: StateFlow<List<VitalGraphEntry>> = _analyticsData

    private val _analyticsLoading = MutableStateFlow(false)
    val analyticsLoading: StateFlow<Boolean> = _analyticsLoading

    fun fetchLastVital() {
        viewModelScope.launch {
            _loading.value = true
            val patient = prefs.getPatient() ?: run { _loading.value = false; return@launch }
            when (val r = fetchLastVitalUseCase(patient.uhId, patient.clientId.toString(), patient.pid.toString())) {
                is DomainResult.Success -> { _loadFailed.value = false; _vitalList.value = PendingEntries.overlayVitals(r.data) }
                is DomainResult.Error -> {
                    _loadFailed.value = true
                    _vitalList.value = PendingEntries.overlayVitals(_vitalList.value)
                    Log.e("VitalDetailVM", r.exception.message.orEmpty())
                }
            }
            _loading.value = false
        }
    }

    fun fetchVitalAnalytics(fromDate: String, toDate: String, searchIds: String) {
        viewModelScope.launch {
            _analyticsLoading.value = true
            _analyticsData.value = emptyList()
            val patient = prefs.getPatient() ?: run { _analyticsLoading.value = false; return@launch }
            val params = mapOf("fromDate" to fromDate, "toDate" to toDate, "uhid" to patient.uhId, "clientId" to patient.clientId.toString(), "userId" to patient.pid.toString(), "searchId" to searchIds)
            when (val r = fetchVitalAnalyticsUseCase(params)) {
                is DomainResult.Success -> _analyticsData.value = r.data
                is DomainResult.Error -> Log.e("VitalDetailVM", r.exception.message.orEmpty())
            }
            _analyticsLoading.value = false
        }
    }

    fun addVital(vmValueBPSys: String = "", vmValueBPDias: String = "", vmValueSPO2: String = "", vmValueRespiratoryRate: String = "", vmValueHeartRate: String = "", vmValuePulse: String = "", vmValueRbs: String = "", vmValueTemperature: String = "", vmValueWeight: String = "", vmValueHeight: String = "", onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _addLoading.value = true
            _addError.value = null
            val patient = prefs.getPatient() ?: run {
                _addError.value = MyApplication.appContext.getString(R.string.home_session_expired)
                _addLoading.value = false
                return@launch
            }
            val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            val body = mapOf("vmValueBPSys" to vmValueBPSys, "vmValueBPDias" to vmValueBPDias, "vmValueSPO2" to vmValueSPO2, "vmValueRespiratoryRate" to vmValueRespiratoryRate, "vmValueHeartRate" to vmValueHeartRate, "vmValuePulse" to vmValuePulse, "vmValueRbs" to vmValueRbs, "vmValueTemperature" to vmValueTemperature, "weight" to vmValueWeight, "height" to vmValueHeight, "uhid" to patient.uhId, "userId" to patient.pid.toString(), "vitalDate" to currentDate, "vitalTime" to currentTime, "clientId" to patient.clientId.toString(), "isFromPatient" to "true", "isFromMachine" to "0", "positionId" to "0")
            when (val r = addVitalUseCase(body)) {
                is DomainResult.Success -> { Haptics.success(); fetchLastVital(); onSuccess() }
                is DomainResult.Error -> {
                    _addError.value = r.exception.message ?: MyApplication.appContext.getString(R.string.home_vital_save_failed)
                    Haptics.error()
                    Log.e("VitalDetailVM", r.exception.message.orEmpty())
                }
            }
            _addLoading.value = false
        }
    }
}
