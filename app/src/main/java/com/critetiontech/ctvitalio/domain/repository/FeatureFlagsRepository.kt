package com.critetiontech.ctvitalio.domain.repository

import com.critetiontech.ctvitalio.config.AppFeature
import com.critetiontech.ctvitalio.domain.model.DomainResult
import kotlinx.coroutines.flow.Flow

/** Admin side of the feature switches: what is saved, and saving a change. */
interface FeatureFlagsRepository {
    /** The saved switches, live; null data when nothing was ever saved. */
    fun observeSaved(): Flow<DomainResult<Map<AppFeature, Boolean>?>>
    /** Completes once the server confirms. [mobileNo] and [uhid] record who made the change. */
    suspend fun save(feature: AppFeature, enabled: Boolean, mobileNo: String, uhid: String): DomainResult<Unit>
}
