package com.critetiontech.ctvitalio.digidoctor.domain.usecase

import com.critetiontech.ctvitalio.digidoctor.domain.repository.PrescriptionRepository

class FetchPrescriptionVisitsUseCase(private val repo: PrescriptionRepository) {
    suspend operator fun invoke(pid: String) = repo.visits(pid)
}

class FetchPrescriptionDetailsUseCase(private val repo: PrescriptionRepository) {
    suspend operator fun invoke(visitId: Long) = repo.details(visitId)
}
