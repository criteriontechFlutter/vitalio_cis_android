package com.critetiontech.ctvitalio.digidoctor.di

import com.critetiontech.ctvitalio.digidoctor.data.InvestigationRepositoryImpl
import com.critetiontech.ctvitalio.digidoctor.domain.repository.InvestigationRepository
import com.critetiontech.ctvitalio.digidoctor.domain.usecase.FetchLabBillsUseCase
import com.critetiontech.ctvitalio.digidoctor.domain.usecase.FetchLabTestsUseCase
import com.critetiontech.ctvitalio.digidoctor.domain.usecase.FetchMicrobiologyBillsUseCase
import com.critetiontech.ctvitalio.digidoctor.domain.usecase.FetchMicrobiologyReportUseCase
import com.critetiontech.ctvitalio.digidoctor.domain.usecase.FetchParameterTrendUseCase
import com.critetiontech.ctvitalio.digidoctor.domain.usecase.FetchRadiologyBillsUseCase
import com.critetiontech.ctvitalio.digidoctor.domain.usecase.FetchRadiologyReportUseCase

/** Service locator for the Digi Doctor features, kept apart from the app's own AppDependencies. */
object DigiDoctorModule {
    private val investigationRepository: InvestigationRepository by lazy { InvestigationRepositoryImpl() }

    fun fetchLabBills() = FetchLabBillsUseCase(investigationRepository)
    fun fetchLabTests() = FetchLabTestsUseCase(investigationRepository)
    fun fetchParameterTrend() = FetchParameterTrendUseCase(investigationRepository)
    fun fetchRadiologyBills() = FetchRadiologyBillsUseCase(investigationRepository)
    fun fetchRadiologyReport() = FetchRadiologyReportUseCase(investigationRepository)
    fun fetchMicrobiologyBills() = FetchMicrobiologyBillsUseCase(investigationRepository)
    fun fetchMicrobiologyReport() = FetchMicrobiologyReportUseCase(investigationRepository)
}
