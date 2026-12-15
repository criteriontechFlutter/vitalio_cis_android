package com.critetiontech.ctvitalio.digidoctor.data

import com.critetiontech.ctvitalio.digidoctor.data.dto.PrescriptionDetailsResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.PrescriptionDrugDto
import com.critetiontech.ctvitalio.digidoctor.data.dto.PrescriptionVisitDto
import com.critetiontech.ctvitalio.digidoctor.data.dto.PrescriptionVitalsDto
import com.critetiontech.ctvitalio.digidoctor.domain.model.ClinicalNotes
import com.critetiontech.ctvitalio.digidoctor.domain.model.DietAdvice
import com.critetiontech.ctvitalio.digidoctor.domain.model.Medicine
import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionDetails
import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionVisit
import com.critetiontech.ctvitalio.digidoctor.domain.model.VitalReading
import com.critetiontech.ctvitalio.digidoctor.domain.model.VitalType

/** HIS Prescription JSON → domain models. Pure Kotlin, so it can be unit tested. */
internal object PrescriptionMapper {

    fun visit(dto: PrescriptionVisitDto) = PrescriptionVisit(
        id = dto.id ?: 0L,
        date = dto.createdDate.orEmpty().trim(),
        department = plainText(dto.specialityName).ifBlank { plainText(dto.subDepartmentName) },
        doctor = plainText(dto.consultantName),
        summary = summary(dto.details),
    )

    /**
     * Only what means something to the patient: the advised tests (ids without names), next visit
     * and CR number are left out, and placeholders such as "NA" or "-" are dropped.
     */
    fun details(res: PrescriptionDetailsResponse) = PrescriptionDetails(
        vitals = res.vitals.orEmpty().firstOrNull()?.let(::vitals).orEmpty(),
        notes = res.patientHistory.orEmpty()
            .mapNotNull { h -> meaningful(h.details).takeIf { it.isNotEmpty() }?.let { h.nameMaster.orEmpty() to it } }
            .groupBy({ it.first }, { it.second })
            .map { (kind, items) -> ClinicalNotes(kind, items.distinctBy { it.lowercase() }) },
        medicines = res.prescription.orEmpty().mapNotNull(::medicine),
        diet = res.dietary.orEmpty().firstOrNull()?.let {
            DietAdvice(clean(it.recommendedDiet), clean(it.avoidedDiet), clean(it.otherDiet))
                .takeIf { d -> d.recommended.isNotEmpty() || d.avoid.isNotEmpty() || d.other.isNotEmpty() }
        },
    )

    private fun vitals(v: PrescriptionVitalsDto): List<VitalReading> = buildList {
        val sys = num(v.bP_Sys)
        val dias = num(v.bP_Dias)
        if (sys != null && dias != null) add(VitalReading(VitalType.BP, "$sys/$dias"))
        num(v.pulse)?.let { add(VitalReading(VitalType.PULSE, it)) }
        num(v.temperature)?.let { add(VitalReading(VitalType.TEMPERATURE, it)) }
        num(v.rbs)?.let { add(VitalReading(VitalType.RBS, it)) }
        num(v.weight)?.let { add(VitalReading(VitalType.WEIGHT, it)) }
        num(v.height)?.let { add(VitalReading(VitalType.HEIGHT, it)) }
        num(v.opthalTensionRE)?.let { add(VitalReading(VitalType.EYE_PRESSURE_RIGHT, it)) }
        num(v.opthalTensionLE)?.let { add(VitalReading(VitalType.EYE_PRESSURE_LEFT, it)) }
    }

    private fun medicine(dto: PrescriptionDrugDto): Medicine? {
        val name = meaningful(dto.drugName).ifEmpty { return null }
        // A strength of "0" means none was entered; then the unit alone says nothing
        val strength = meaningful(dto.doseStrength).takeIf { it.isNotEmpty() && it.toDoubleOrNull() != 0.0 }
            ?.let { listOf(it, meaningful(dto.doseUnit)).filter(String::isNotEmpty).joinToString(" ") }.orEmpty()
        return Medicine(
            name = name,
            form = listOf(meaningful(dto.dosageForm), strength).filter { it.isNotEmpty() }.joinToString(" · "),
            frequency = meaningful(dto.doseFrequency),
            dosesPerDay = dosesPerDay(dto.doseFrequency),
            // The HIS sometimes holds a clock time here ("7:54 am"): not a duration, so not shown
            duration = meaningful(dto.duration)
                .takeUnless { it.substringBefore(' ').toDoubleOrNull() == 0.0 || CLOCK_TIME.containsMatchIn(it) }.orEmpty(),
            remark = meaningful(dto.remark),
            // Some doctors write the course into the frequency instead: "TDS FOR 7 DAYS"
            durationDays = durationDays(dto.duration) ?: durationDays(dto.doseFrequency),
        )
    }

    /** Doses a day from the usual Rx abbreviations ("BD", "B.D.", "1-0-1"…); 0 when it can't be told. */
    fun dosesPerDay(raw: String?): Int {
        val f = raw.orEmpty().uppercase().filter { it.isLetterOrDigit() || it == '-' }
        // "1-0-1" style: count the non-zero doses
        if ('-' in f && f.split('-').all { p -> p.isNotEmpty() && p.all(Char::isDigit) }) {
            return f.split('-').count { it.toInt() > 0 }
        }
        fun code(c: String) = when (c) {
            "OD", "QD", "HS", "ONCEADAY", "ONCEDAILY", "DAILY" -> 1
            "BD", "BID", "TWICEADAY", "TWICEDAILY" -> 2
            "TDS", "TID", "THRICEADAY" -> 3
            "QID", "QDS" -> 4
            else -> 0
        }
        // Whole text first, then its first word, for lines like "TDS FOR 7 DAYS"
        return code(f).takeIf { it > 0 }
            ?: code(raw.orEmpty().trim().uppercase().substringBefore(' ').filter { it.isLetterOrDigit() })
    }

    private val CLOCK_TIME = Regex("""\d{1,2}:\d{2}""")
    private val COURSE = Regex("""(\d+(?:\.\d+)?)\s*(days?|d|weeks?|wks?|w|months?|mon|m|years?|yrs?|y)\b""", RegexOption.IGNORE_CASE)

    /**
     * Days in a course such as "5 Days", "2 Weeks", "for 1 month" or a bare "5"; null when the
     * text holds none, or holds a clock time ("7:54 am") rather than a duration.
     */
    fun durationDays(raw: String?): Int? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || CLOCK_TIME.containsMatchIn(text)) return null
        text.toDoubleOrNull()?.let { n -> return n.takeIf { it > 0 }?.let { it.toInt().coerceIn(1, 365) } }
        val match = COURSE.find(text) ?: return null
        val n = match.groupValues[1].toDoubleOrNull()?.takeIf { it > 0 } ?: return null
        val perUnit = when (match.groupValues[2].lowercase().first()) {
            'w' -> 7
            'm' -> 30
            'y' -> 365
            else -> 1
        }
        return (n * perUnit).toInt().coerceIn(1, 365)
    }

    /** A reading the doctor actually entered: blank and "0" mean not taken. */
    private fun num(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotEmpty() && it.toDoubleOrNull() != 0.0 }

    /** The list row's details: HTML parts flattened, duplicates dropped, e.g. "diabetes, fever". */
    private fun summary(raw: String?): String =
        plainText(raw).split(',').map { it.trim() }.filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }.joinToString(", ")

    /** Free text with stray separators trimmed, e.g. "Other Advice," → "Other Advice". */
    private fun clean(raw: String?) = meaningful(plainText(raw).trim(',', ' '))

    private val placeholders = setOf("na", "n/a", "nil", "none", "null", "-", "--", ".", "0", "select")

    /** [plainText], but blank when the server only sent a placeholder such as "NA" or "-". */
    fun meaningful(raw: String?): String = plainText(raw).takeUnless { it.lowercase() in placeholders }.orEmpty()

    private val tag = Regex("<[^>]*>")
    private val space = Regex("\\s+")

    /** Server HTML as one plain line: tags gone, common entities decoded, whitespace collapsed. */
    fun plainText(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.replace(tag, " ")
            .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
            .replace(space, " ")
            .trim()
    }
}
