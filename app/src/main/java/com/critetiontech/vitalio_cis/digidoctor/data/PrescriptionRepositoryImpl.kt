package com.critetiontech.ctvitalio.digidoctor.data

import com.critetiontech.ctvitalio.digidoctor.data.dto.PrescriptionDetailsResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.PrescriptionVisitsResponse
import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionDetails
import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionVisit
import com.critetiontech.ctvitalio.digidoctor.domain.repository.PrescriptionRepository
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.networking.ApiService

class PrescriptionRepositoryImpl internal constructor(
    private val api: ApiService = DigiDoctorHisApi.service,
) : PrescriptionRepository {

    override suspend fun visits(pid: String): DomainResult<List<PrescriptionVisit>> =
        hisPost(api, PrescriptionVisitsResponse::class.java, DigiDoctorHisApi.PRESCRIPTION_VISITS, mapOf("PID" to pid)) {
            it.patientHistory.orEmpty().map(PrescriptionMapper::visit).filter { v -> v.id > 0 }
        }

    override suspend fun details(visitId: Long): DomainResult<PrescriptionDetails> =
        hisPost(
            api,
            PrescriptionDetailsResponse::class.java,
            DigiDoctorHisApi.PRESCRIPTION_DETAILS,
            mapOf("pmid" to visitId.toString()),
            PrescriptionMapper::details,
        )
}
