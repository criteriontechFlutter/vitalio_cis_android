package com.critetiontech.ctvitalio.digidoctor

import com.critetiontech.ctvitalio.digidoctor.data.PrescriptionMapper
import com.critetiontech.ctvitalio.digidoctor.data.dto.PrescriptionDetailsResponse
import com.critetiontech.ctvitalio.digidoctor.domain.model.HealthStatus.ABNORMAL
import com.critetiontech.ctvitalio.digidoctor.domain.model.HealthStatus.NORMAL
import com.critetiontech.ctvitalio.digidoctor.domain.model.HealthStatus.UNKNOWN
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabParameter
import com.critetiontech.ctvitalio.digidoctor.domain.model.VitalReading
import com.critetiontech.ctvitalio.digidoctor.domain.model.VitalType
import com.critetiontech.ctvitalio.digidoctor.domain.model.rangeStatus
import com.critetiontech.ctvitalio.digidoctor.ui.prescription.isAdult
import com.critetiontech.ctvitalio.utils.AppGson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Green / red colouring: lab results against their range, prescription vitals against adult ranges. */
class HealthStatusTest {

    @Test
    fun `numeric result against common range formats`() {
        assertEquals(NORMAL, rangeStatus("14.2", "13 - 17"))
        assertEquals(NORMAL, rangeStatus("13", "13-17"))
        assertEquals(ABNORMAL, rangeStatus("12.9", "13-17"))
        assertEquals(ABNORMAL, rangeStatus("18", "13 – 17"))
        assertEquals(NORMAL, rangeStatus("5", "4.0 to 11.0"))
        assertEquals(NORMAL, rangeStatus("180", "< 200"))
        assertEquals(ABNORMAL, rangeStatus("200", "<200"))
        assertEquals(NORMAL, rangeStatus("5", "<=5"))
        assertEquals(ABNORMAL, rangeStatus("40", "> 60"))
        assertEquals(NORMAL, rangeStatus("60", ">=60"))
    }

    @Test
    fun `text results and unreadable ranges get no colour`() {
        assertEquals(UNKNOWN, rangeStatus("Negative", "Negative"))
        assertEquals(UNKNOWN, rangeStatus("5", ""))
        assertEquals(UNKNOWN, rangeStatus("5", "Male: 13-17 Female: 12-15"))
    }

    @Test
    fun `server flag wins over the range`() {
        fun p(result: String, range: String, flag: Boolean?) = LabParameter(1, "Hb", result, "g/dL", range, flag, "")
        assertEquals(ABNORMAL, p("14", "13-17", false).status)
        assertEquals(NORMAL, p("20", "13-17", true).status)
        assertEquals(ABNORMAL, p("20", "13-17", null).status)
    }

    @Test
    fun `adult vitals`() {
        fun s(type: VitalType, v: String) = VitalReading(type, v).status(adult = true)
        assertEquals(NORMAL, s(VitalType.BP, "120/80"))
        assertEquals(ABNORMAL, s(VitalType.BP, "150/95"))
        assertEquals(ABNORMAL, s(VitalType.BP, "120/95"))
        assertEquals(NORMAL, s(VitalType.PULSE, "72"))
        assertEquals(ABNORMAL, s(VitalType.PULSE, "120"))
        assertEquals(NORMAL, s(VitalType.TEMPERATURE, "98.6"))
        assertEquals(ABNORMAL, s(VitalType.TEMPERATURE, "101"))
        assertEquals(NORMAL, s(VitalType.TEMPERATURE, "37"))
        assertEquals(ABNORMAL, s(VitalType.TEMPERATURE, "38.5"))
        assertEquals(ABNORMAL, s(VitalType.RBS, "250"))
        assertEquals(NORMAL, s(VitalType.EYE_PRESSURE_LEFT, "15"))
        assertEquals(UNKNOWN, s(VitalType.WEIGHT, "70"))
    }

    @Test
    fun `child pulse and BP are not judged by adult ranges`() {
        assertEquals(UNKNOWN, VitalReading(VitalType.PULSE, "130").status(adult = false))
        assertEquals(UNKNOWN, VitalReading(VitalType.BP, "90/55").status(adult = false))
        assertEquals(ABNORMAL, VitalReading(VitalType.TEMPERATURE, "102").status(adult = false))
    }

    @Test
    fun `adult from birth date`() {
        val today = LocalDate.of(2026, 12, 8)
        assertTrue(isAdult("1990-01-01T00:00:00", today))
        assertFalse(isAdult("2026-06-02", today))
        assertTrue(isAdult("08/12/2008", today))
        assertFalse(isAdult("09/12/2008", today))
        assertTrue(isAdult(null, today))
    }

    @Test
    fun `prescription keeps only meaningful data`() {
        val json = """{"vitals":[{"pulse":"0","bP_Sys":"120","bP_Dias":"80","temperature":""}],
            "patientHistory":[{"details":"Fever","nameMaster":"symptomsDetails"},{"details":"NA","nameMaster":"patientHistory"}],
            "prescription":[{"drugName":"Paracetamol","dosageForm":"Tablet","doseStrength":"0","doseUnit":"mg",
              "doseFrequency":"BD","duration":"5 Days","remark":"-"}],
            "dietary":[{"recommendedDiet":"NA","avoidedDiet":"","otherDiet":null}],
            "investigation":[{"itemID":12}],"nextVisitDate":[{"nextVisitDate":"10/12/2026","crNo":"CR1"}]}"""
        val d = PrescriptionMapper.details(AppGson.fromJson(json, PrescriptionDetailsResponse::class.java))
        assertEquals(listOf(VitalReading(VitalType.BP, "120/80")), d.vitals)
        assertEquals(listOf("symptomsDetails"), d.notes.map { it.kind })
        val med = d.medicines.single()
        assertEquals("Tablet", med.form)
        assertEquals("", med.remark)
        assertEquals("5 Days", med.duration)
        assertEquals(null, d.diet)
    }
}
