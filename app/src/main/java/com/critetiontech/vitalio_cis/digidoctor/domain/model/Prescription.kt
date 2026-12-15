package com.critetiontech.ctvitalio.digidoctor.domain.model

/** One OPD visit in the HIS; [id] is the visit's pmid, used to fetch its prescription. */
data class PrescriptionVisit(
    val id: Long,
    /** "dd/MM/yyyy", as the server sends it. */
    val date: String,
    val department: String,
    val doctor: String,
    /** Plain-text complaints and diagnoses, e.g. "diabetes, fever, Typhoid fever"; may be blank. */
    val summary: String,
)

/** What the doctor recorded and prescribed at one visit. */
data class PrescriptionDetails(
    val vitals: List<VitalReading>,
    /** Symptoms, history, examination, diagnosis… in the server's order. */
    val notes: List<ClinicalNotes>,
    val medicines: List<Medicine>,
    val diet: DietAdvice?,
)

enum class VitalType { BP, PULSE, TEMPERATURE, RBS, WEIGHT, HEIGHT, EYE_PRESSURE_RIGHT, EYE_PRESSURE_LEFT }

data class VitalReading(val type: VitalType, val value: String) {
    /** Temperature in °C when the reading is plainly Celsius (under 50), otherwise °F. */
    val isCelsius: Boolean get() = type == VitalType.TEMPERATURE && (value.toDoubleOrNull() ?: 99.0) < 50

    /**
     * Normal or not, against the usual adult ranges. Pulse and BP ranges differ for children, so
     * for them ([adult] false) those two are [HealthStatus.UNKNOWN]; weight and height always are.
     */
    fun status(adult: Boolean): HealthStatus {
        val n = value.toDoubleOrNull()
        return when (type) {
            VitalType.BP -> {
                if (!adult) return HealthStatus.UNKNOWN
                val sys = value.substringBefore('/').trim().toDoubleOrNull()
                val dia = value.substringAfter('/', "").trim().toDoubleOrNull()
                if (sys == null || dia == null) HealthStatus.UNKNOWN
                else HealthStatus.of(sys in 90.0..139.0 && dia in 60.0..89.0)
            }
            VitalType.PULSE -> if (!adult || n == null) HealthStatus.UNKNOWN else HealthStatus.of(n in 60.0..100.0)
            VitalType.TEMPERATURE -> when {
                n == null -> HealthStatus.UNKNOWN
                isCelsius -> HealthStatus.of(n in 36.1..37.5)
                else -> HealthStatus.of(n in 97.0..99.5)
            }
            VitalType.RBS -> if (n == null) HealthStatus.UNKNOWN else HealthStatus.of(n in 70.0..140.0)
            VitalType.EYE_PRESSURE_RIGHT, VitalType.EYE_PRESSURE_LEFT ->
                if (n == null) HealthStatus.UNKNOWN else HealthStatus.of(n in 10.0..21.0)
            VitalType.WEIGHT, VitalType.HEIGHT -> HealthStatus.UNKNOWN
        }
    }
}

/** [kind] is the server's group name (e.g. "diagnosisDetails"); the UI turns it into a heading. */
data class ClinicalNotes(val kind: String, val items: List<String>)

data class Medicine(
    val name: String,
    /** e.g. "Tablet · 650 mg" */
    val form: String,
    val frequency: String,
    /** Doses a day read from [frequency] (OD = 1, BD = 2, TDS = 3, QID = 4); 0 when unclear, e.g. SOS. */
    val dosesPerDay: Int,
    val duration: String,
    val remark: String,
    /** The course in days, from the duration or the frequency ("TDS FOR 7 DAYS"); null when not given. */
    val durationDays: Int? = null,
)

data class DietAdvice(val recommended: String, val avoid: String, val other: String)
