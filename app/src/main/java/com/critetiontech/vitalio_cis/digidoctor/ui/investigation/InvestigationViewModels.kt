package com.critetiontech.ctvitalio.digidoctor.ui.investigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.digidoctor.DigiDoctorConfig
import com.critetiontech.ctvitalio.digidoctor.di.DigiDoctorModule
import com.critetiontech.ctvitalio.digidoctor.domain.model.InvestigationBill
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabTest
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabTrendPoint
import com.critetiontech.ctvitalio.digidoctor.domain.model.MicrobiologyTest
import com.critetiontech.ctvitalio.digidoctor.domain.model.ReportResult
import com.critetiontech.ctvitalio.domain.model.DomainResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What a screen section shows while its data loads. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data object Failed : LoadState<Nothing>
    data class Loaded<T>(val data: T) : LoadState<T>
}

internal fun currentHisPid(): String = DigiDoctorConfig.hisPid(AppDependencies.prefs.getPatient())

/** Runs [block] into [state]: Loading first, then Loaded or Failed. */
internal fun <T> ViewModel.loadInto(state: MutableStateFlow<LoadState<T>>, block: suspend () -> DomainResult<T>) {
    state.value = LoadState.Loading
    viewModelScope.launch {
        state.value = when (val result = block()) {
            is DomainResult.Success -> LoadState.Loaded(result.data)
            is DomainResult.Error -> LoadState.Failed
        }
    }
}

enum class InvestigationTab { LAB, RADIOLOGY, MICROBIOLOGY }

/** Period filter of the lab tab; [months] is the server's own value. */
enum class LabPeriod(val months: Int) { ALL(-1), LAST_3(-3), LAST_6(-6), LAST_12(-12) }

class InvestigationListViewModel : ViewModel() {
    private val pid = currentHisPid()
    private val fetchLab = DigiDoctorModule.fetchLabBills()
    private val fetchRadiology = DigiDoctorModule.fetchRadiologyBills()
    private val fetchMicrobiology = DigiDoctorModule.fetchMicrobiologyBills()

    private val _period = MutableStateFlow(LabPeriod.LAST_6)
    val period: StateFlow<LabPeriod> = _period.asStateFlow()

    private val _lab = MutableStateFlow<LoadState<List<InvestigationBill>>>(LoadState.Loading)
    val lab: StateFlow<LoadState<List<InvestigationBill>>> = _lab.asStateFlow()

    private val _radiology = MutableStateFlow<LoadState<List<InvestigationBill>>>(LoadState.Loading)
    val radiology: StateFlow<LoadState<List<InvestigationBill>>> = _radiology.asStateFlow()

    private val _microbiology = MutableStateFlow<LoadState<List<InvestigationBill>>>(LoadState.Loading)
    val microbiology: StateFlow<LoadState<List<InvestigationBill>>> = _microbiology.asStateFlow()

    private val loaded = mutableSetOf<InvestigationTab>()

    /** Loads a tab the first time it is shown. */
    fun onTabShown(tab: InvestigationTab) {
        if (loaded.add(tab)) refresh(tab)
    }

    fun refresh(tab: InvestigationTab) = when (tab) {
        InvestigationTab.LAB -> loadInto(_lab) { fetchLab(pid, _period.value.months) }
        InvestigationTab.RADIOLOGY -> loadInto(_radiology) { fetchRadiology(pid) }
        InvestigationTab.MICROBIOLOGY -> loadInto(_microbiology) { fetchMicrobiology(pid) }
    }

    fun setPeriod(period: LabPeriod) {
        if (period == _period.value) return
        _period.value = period
        refresh(InvestigationTab.LAB)
    }
}

class LabReportViewModel : ViewModel() {
    private val fetch = DigiDoctorModule.fetchLabTests()
    private val _tests = MutableStateFlow<LoadState<List<LabTest>>>(LoadState.Loading)
    val tests: StateFlow<LoadState<List<LabTest>>> = _tests.asStateFlow()
    private var bill: InvestigationBill? = null

    fun load(bill: InvestigationBill) {
        if (this.bill == bill && _tests.value !is LoadState.Failed) return
        this.bill = bill
        loadInto(_tests) { fetch(currentHisPid(), bill) }
    }

    fun retry() { bill?.let { this.bill = null; load(it) } }
}

class ParameterTrendViewModel : ViewModel() {
    private val fetch = DigiDoctorModule.fetchParameterTrend()
    private val _points = MutableStateFlow<LoadState<List<LabTrendPoint>>>(LoadState.Loading)
    val points: StateFlow<LoadState<List<LabTrendPoint>>> = _points.asStateFlow()
    private var parameterId: Int? = null

    fun load(parameterId: Int, force: Boolean = false) {
        if (!force && this.parameterId == parameterId && _points.value !is LoadState.Failed) return
        this.parameterId = parameterId
        loadInto(_points) { fetch(currentHisPid(), parameterId) }
    }

    fun retry() { parameterId?.let { load(it, force = true) } }
}

/** A radiology bill opens either its written report (type 3) or links to its images (type 4). */
sealed interface RadiologyContent {
    data class Report(val results: List<ReportResult>) : RadiologyContent
    data class Images(val links: List<String>) : RadiologyContent
}

class RadiologyReportViewModel : ViewModel() {
    private val fetch = DigiDoctorModule.fetchRadiologyReport()
    private val _content = MutableStateFlow<LoadState<RadiologyContent>>(LoadState.Loading)
    val content: StateFlow<LoadState<RadiologyContent>> = _content.asStateFlow()
    private var bill: InvestigationBill? = null

    fun load(bill: InvestigationBill, force: Boolean = false) {
        if (!force && this.bill == bill && _content.value !is LoadState.Failed) return
        this.bill = bill
        val pid = currentHisPid()
        loadInto(_content) {
            if (bill.type == PACS_TYPE) {
                when (val r = fetch.images(pid)) {
                    is DomainResult.Success -> DomainResult.Success(RadiologyContent.Images(r.data))
                    is DomainResult.Error -> r
                }
            } else {
                when (val r = fetch.report(pid, bill)) {
                    is DomainResult.Success -> DomainResult.Success(RadiologyContent.Report(r.data))
                    is DomainResult.Error -> r
                }
            }
        }
    }

    fun retry() { bill?.let { load(it, force = true) } }

    private companion object { const val PACS_TYPE = 4 }
}

class MicrobiologyReportViewModel : ViewModel() {
    private val fetch = DigiDoctorModule.fetchMicrobiologyReport()
    private val _tests = MutableStateFlow<LoadState<List<MicrobiologyTest>>>(LoadState.Loading)
    val tests: StateFlow<LoadState<List<MicrobiologyTest>>> = _tests.asStateFlow()
    private var billNo: String? = null

    fun load(billNo: String, force: Boolean = false) {
        if (!force && this.billNo == billNo && _tests.value !is LoadState.Failed) return
        this.billNo = billNo
        loadInto(_tests) { fetch(billNo) }
    }

    fun retry() { billNo?.let { load(it, force = true) } }
}
