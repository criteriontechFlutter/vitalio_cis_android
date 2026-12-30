package com.critetiontech.ctvitalio.digidoctor.domain.repository

import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionDetails
import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionVisit
import com.critetiontech.ctvitalio.domain.model.DomainResult

/** OPD prescriptions from Digi Doctor's HIS server. [pid] is the patient's HIS id. */
interface PrescriptionRepository {
    /** Every visit, newest first. */
    suspend fun visits(pid: String): DomainResult<List<PrescriptionVisit>>

    /** [visitId] is [PrescriptionVisit.id] (the server's pmid). */
    suspend fun details(visitId: Long): DomainResult<PrescriptionDetails>
}
