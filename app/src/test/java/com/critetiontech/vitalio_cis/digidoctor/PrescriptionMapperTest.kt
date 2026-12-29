package com.critetiontech.ctvitalio.digidoctor

import com.critetiontech.ctvitalio.digidoctor.data.PrescriptionMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrescriptionMapperTest {

    @Test
    fun dosesPerDay_readsCodeAtStartOfLongerLine() {
        assertEquals(2, PrescriptionMapper.dosesPerDay("B.D."))
        assertEquals(1, PrescriptionMapper.dosesPerDay("od"))
        assertEquals(3, PrescriptionMapper.dosesPerDay("TDS FOR 7 DAYS"))
        assertEquals(2, PrescriptionMapper.dosesPerDay("1-0-1"))
        assertEquals(0, PrescriptionMapper.dosesPerDay("SOS"))
        assertEquals(0, PrescriptionMapper.dosesPerDay(""))
    }

    @Test
    fun durationDays_readsCourses() {
        assertEquals(5, PrescriptionMapper.durationDays("5 Days"))
        assertEquals(5, PrescriptionMapper.durationDays("5"))
        assertEquals(14, PrescriptionMapper.durationDays("2 Weeks"))
        assertEquals(30, PrescriptionMapper.durationDays("1 month"))
        assertEquals(7, PrescriptionMapper.durationDays("TDS FOR 7 DAYS"))
    }

    @Test
    fun durationDays_ignoresClockTimesAndBlanks() {
        assertNull(PrescriptionMapper.durationDays("7:54 am"))
        assertNull(PrescriptionMapper.durationDays(""))
        assertNull(PrescriptionMapper.durationDays(null))
        assertNull(PrescriptionMapper.durationDays("0"))
        assertNull(PrescriptionMapper.durationDays("B.D."))
    }
}
