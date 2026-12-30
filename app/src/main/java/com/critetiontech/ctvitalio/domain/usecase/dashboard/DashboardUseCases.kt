package com.critetiontech.ctvitalio.domain.usecase.dashboard

import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.DashboardRepository
import com.critetiontech.ctvitalio.model.DashboardResponse

class GetSavedDashboardUseCase(private val repository: DashboardRepository) {
    operator fun invoke(): DashboardResponse? = repository.savedDashboard()
}

class FetchDashboardUseCase(private val repository: DashboardRepository) {
    suspend operator fun invoke(uhid: String, clientId: Int, cache: Boolean): DomainResult<DashboardResponse?> =
        repository.fetchDashboard(uhid, clientId, cache)
}
