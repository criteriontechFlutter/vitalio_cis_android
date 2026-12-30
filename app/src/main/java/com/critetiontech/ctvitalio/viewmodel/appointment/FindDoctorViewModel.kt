package com.critetiontech.ctvitalio.viewmodel.appointment

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.Doctor
import com.critetiontech.ctvitalio.model.DoctorDetails
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class FindDoctorViewModel : ViewModel() {

    private val deps = AppDependencies
    private val prefs = deps.prefs

    var searchText by mutableStateOf(""); private set
    fun onSearchChange(value: String) { searchText = value }

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    /** The last load failed with nothing saved, so an empty list doesn't mean "no doctors". */
    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed

    /** Department of the last list load, for Try again. */
    private var lastDepartmentId = 0

    private val _doctorList = MutableStateFlow<List<Doctor>>(emptyList())
    val doctorList: StateFlow<List<Doctor>> = _doctorList

    private val _doctorProfiles = MutableStateFlow<Map<Int, DoctorDetails>>(emptyMap())
    val doctorProfiles: StateFlow<Map<Int, DoctorDetails>> = _doctorProfiles

    private val _departmentList = MutableStateFlow<List<com.critetiontech.ctvitalio.model.Department>>(emptyList())
    val departmentList: StateFlow<List<com.critetiontech.ctvitalio.model.Department>> = _departmentList

    var selectedDepartmentId by mutableStateOf<Int?>(null)
        private set

    fun onDepartmentSelected(id: Int?) {
        selectedDepartmentId = id
        fetchDoctorsAvalability(id ?: 0)
    }

    fun fetchDepartments() {
        viewModelScope.launch {
            val patient = prefs.getPatient() ?: return@launch
            when (val r = deps.fetchDepartments()(patient.clientId.toString())) {
                is DomainResult.Success -> _departmentList.value = r.data
                is DomainResult.Error -> Log.e("FindDoctorVM", r.exception.message.orEmpty())
            }
        }
    }

    fun retryDoctors() = fetchDoctorsAvalability(lastDepartmentId)

    fun fetchDoctorsAvalability(departmentId: Int = 0) {
        lastDepartmentId = departmentId
        viewModelScope.launch {
            _loading.value = true
            val patient = prefs.getPatient() ?: run { _loading.value = false; return@launch }
            when (val r = deps.fetchDoctors()(patient.clientId.toString(), departmentId.toString())) {
                is DomainResult.Success -> {
                    _loadFailed.value = false
                    _doctorList.value = r.data
                    fetchDoctorProfiles(r.data, patient.clientId.toString())
                }
                is DomainResult.Error -> { _loadFailed.value = true; Log.e("FindDoctorVM", r.exception.message.orEmpty()) }
            }
            _loading.value = false
        }
    }

    private fun fetchDoctorProfiles(doctors: List<Doctor>, clientId: String) {
        viewModelScope.launch {
            val results = doctors.map { doctor ->
                async {
                    try {
                        when (val r = deps.fetchDoctorProfile()(clientId, doctor.assignedUserId.toString())) {
                            is DomainResult.Success -> r.data?.let { doctor.assignedUserId to it }
                            is DomainResult.Error -> null
                        }
                    } catch (e: Exception) { null }
                }
            }.awaitAll()
            _doctorProfiles.value = results.filterNotNull().toMap()
        }
    }
}
