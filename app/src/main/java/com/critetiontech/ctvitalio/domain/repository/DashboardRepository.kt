package com.critetiontech.ctvitalio.domain.repository

import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.DashboardResponse

interface DashboardRepository {
    /** The last saved dashboard, to show before the network answers; null when nothing is saved. */
    fun savedDashboard(): DashboardResponse?
    /** [cache] saves the answer, and falls back to the saved one when offline. Null data: an empty answer. */
    suspend fun fetchDashboard(uhid: String, clientId: Int, cache: Boolean): DomainResult<DashboardResponse?>
}
