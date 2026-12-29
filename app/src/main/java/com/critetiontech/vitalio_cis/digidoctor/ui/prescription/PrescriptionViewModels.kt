package com.critetiontech.ctvitalio.digidoctor.ui.prescription

import androidx.lifecycle.ViewModel
import com.critetiontech.ctvitalio.digidoctor.di.DigiDoctorModule
import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionDetails
import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionVisit
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.LoadState
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.currentHisPid
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.loadInto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PrescriptionListViewModel : ViewModel() {
    private val fetch = DigiDoctorModule.fetchPrescriptionVisits()
    private val _visits = MutableStateFlow<LoadState<List<PrescriptionVisit>>>(LoadState.Loading)
    val visits: StateFlow<LoadState<List<PrescriptionVisit>>> = _visits.asStateFlow()

    init { refresh() }

    fun refresh() {
        val pid = currentHisPid()
        loadInto(_visits) { fetch(pid) }
    }
}

class PrescriptionDetailViewModel : ViewModel() {
    private val fetch = DigiDoctorModule.fetchPrescriptionDetails()
    private val _details = MutableStateFlow<LoadState<PrescriptionDetails>>(LoadState.Loading)
    val details: StateFlow<LoadState<PrescriptionDetails>> = _details.asStateFlow()
    private var visitId: Long? = null

    fun load(visitId: Long, force: Boolean = false) {
        if (!force && this.visitId == visitId && _details.value !is LoadState.Failed) return
        this.visitId = visitId
        loadInto(_details) { fetch(visitId) }
    }

    fun retry() { visitId?.let { load(it, force = true) } }
}
