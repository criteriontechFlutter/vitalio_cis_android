package com.critetiontech.ctvitalio.digidoctor.data

import com.critetiontech.ctvitalio.digidoctor.DigiDoctorConfig
import com.critetiontech.ctvitalio.data.remote.network.ApiService
import com.critetiontech.ctvitalio.data.remote.network.RetrofitInstance
import okhttp3.Credentials

/** Retrofit client for Digi Doctor's HIS server; every call carries its Basic auth. */
internal object DigiDoctorHisApi {

    val service: ApiService by lazy {
        RetrofitInstance.createApiService(
            baseUrl = DigiDoctorConfig.HIS_BASE_URL,
            includeAuthHeader = true,
            additionalHeaders = mapOf(
                "Authorization" to Credentials.basic(DigiDoctorConfig.HIS_USERNAME, DigiDoctorConfig.HIS_PASSWORD),
            ),
        )
    }

    // Prescription endpoints go through [service] with the same Basic auth as the investigation ones.
    const val PRESCRIPTION_VISITS = "Prescription/GetPatientHistory"
    const val PRESCRIPTION_DETAILS = "Prescription/GetHistoryDetails"

    // Endpoints, as the Digi Doctor app calls them.
    const val LAB_BILLS = "Investigation/GetInvestigationBillForDigiDoctor"
    const val LAB_TESTS = "InvestigationSubCategoryWise/GetInvestigationDetailsDigiDoctor"
    const val PARAMETER_TREND = "InvestigationSubCategoryWise/GetGraphByTestIdSubCategoryWise"
    const val RADIOLOGY_BILLS = "InvestigationSubCategoryWise/GetRadioDateWiseInvestigationDetailsDigiDoctor"
    const val RADIOLOGY_REPORT = "InvestigationSubCategoryWise/GetRadioSubcategoryWiseInvestigationDetailsDigiDoctor"
    const val PACS_URL = "ICUDailyChart/GetPACSURL"
    const val MICROBIOLOGY_BILLS = "InvestigationSubCategoryWise/GetMicrobiologyInvestigationsDigiDoctor"
    const val MICROBIOLOGY_REPORT = "InvestigationSubCategoryWise/GetMicrobiologySubCategoryWiseInvestigationsDigiDoctor"
}
