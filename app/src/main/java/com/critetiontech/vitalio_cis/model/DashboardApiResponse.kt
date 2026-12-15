package com.critetiontech.ctvitalio.model

data class DashboardResponse(
    val status: Int = 0,
    val message: String = "",
    val responseValue: DashboardData = DashboardData()
)

data class DashboardData(
    val pendingMedicines: List<PendingMedicine> = emptyList(),
    val latestVitals: List<Vital> = emptyList(),
    val upcomingAppointments: List<UpcomingAppointment> = emptyList(),
    /** Follow-up details the hospital recorded at the last visit. */
    val patientInfo: List<PatientVisitInfo> = emptyList(),
    /** Care-team member looking after the patient (the nurse the chat goes to). Null when none. */
    val activeMember: List<ActiveMember>? = null
)

data class ActiveMember(
    val pid: Int = 0,
    /** Nurse's user id: SendTo for SaveUserChat and GetUserChat. */
    val activeMemberId: Int = 0
)

data class PatientVisitInfo(
    val pmId: Int = 0,
    val pid: Int = 0,
    val crNo: String? = null,
    /** e.g. "2026-12-09T00:00:00". */
    val nextVisitDate: String? = null,
    /** Comma-separated, e.g. "Dengue, Typhoid". */
    val diagnosis: String? = null
) {
    val hasContent: Boolean get() = !nextVisitDate.isNullOrBlank() || !diagnosis.isNullOrBlank()
}

data class UpcomingAppointment(
    val appointmentId: Int = 0,
    val doctorId: Int = 0,
    val doctorName: String = "",
    val qualification: String = "",
    val departmentName: String = "",
    val profileImage: String = "",
    val clinicName: String = "",
    val appointmentDate: String = "",
    val slotTime: String = ""
)

data class PendingMedicine(
    val id: Int = 0,
    val pid: Int = 0,
    val isTaken: Boolean = false,
    val medicineId: Int = 0,
    val medicineName: String = "",
    val frequency: String = "",
    val instructions: String = "",
    val scheduledDateTime: String = ""
)