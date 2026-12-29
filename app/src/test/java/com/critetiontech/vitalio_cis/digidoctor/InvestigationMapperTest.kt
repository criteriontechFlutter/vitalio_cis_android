package com.critetiontech.ctvitalio.digidoctor

import com.critetiontech.ctvitalio.digidoctor.data.InvestigationMapper
import com.critetiontech.ctvitalio.digidoctor.data.dto.LabBillsResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.LabTestsResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.MicrobiologyBillsResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.MicrobiologyReportResponse
import com.critetiontech.ctvitalio.digidoctor.data.dto.TrendResponse
import com.critetiontech.ctvitalio.utils.AppGson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Samples are trimmed copies of real HIS responses. */
class InvestigationMapperTest {

    @Test
    fun `lab bill keeps the fields the detail call sends back`() {
        val json = """{"investigationList":[{"collectionDateFormatted":"10/11/2025","createdDate":"2025-11-10T00:00:00",
            "subCategoryID":3,"subCategoryName":"HAEMATOLOGY","categoryID":1,"categoryName":"Pathology",
            "itemNames":"CBC","type":1,"testCount":12,"billNo":"25RC-220009"}]}"""
        val bill = InvestigationMapper.bill(AppGson.fromJson(json, LabBillsResponse::class.java).investigationList!!.single())
        assertEquals("25RC-220009", bill.billNo)
        assertEquals("10/11/2025", bill.collectionDate)
        assertEquals(1, bill.categoryId)
        assertEquals(3, bill.subCategoryId)
        assertEquals("CBC", bill.itemNames)
        assertEquals(12, bill.testCount)
    }

    @Test
    fun `microbiology bill takes its number from labReportNo and its name from itemName`() {
        val json = """{"microbiologyDateWiseInvestigationDetails":[{"collectionDateFormatted":"08/05/2025",
            "subCategoryID":7,"subCategoryName":"BACTERIOLOGY","categoryID":2,"categoryName":"Microbiology",
            "type":2,"itemID":2160,"itemName":"SPUTUM FOR GRAM STAIN","testCount":1,"labReportNo":"25C-075286"}]}"""
        val bill = InvestigationMapper.bill(AppGson.fromJson(json, MicrobiologyBillsResponse::class.java).microbiologyDateWiseInvestigationDetails!!.single())
        assertEquals("25C-075286", bill.billNo)
        assertEquals("SPUTUM FOR GRAM STAIN", bill.itemNames)
        assertEquals(2, bill.type)
    }

    @Test
    fun `lab test decodes its parameters from the subTest string`() {
        val json = """{"subTestListDetails":[{"itemID":1084,"itemName":"CBC","testTime":"10:33:AM",
            "collectionDate":"2025-11-10T10:33:00","displayOrder":41,"billNo":"25RC-220009",
            "subTest":"[{\"id\":271,\"subTestName\":\"Haemoglobin (Hb)\",\"result\":\"11.3\",\"unitname\":\"g\\/dl\",\"isNormalResult\":true,\"normalRange\":\"10 - 16.5 g\\/dl\"},{\"id\":999,\"subTestName\":\"Remark\",\"result\":\"Normocytic\",\"isNormalResult\":false}]"}]}"""
        val test = InvestigationMapper.labTest(AppGson.fromJson(json, LabTestsResponse::class.java).subTestListDetails!!.single())
        assertEquals("CBC", test.name)
        assertEquals(2, test.parameters.size)
        val hb = test.parameters[0]
        assertEquals(271, hb.id)
        assertEquals("11.3", hb.result)
        assertEquals("g/dl", hb.unit)
        assertEquals(true, hb.isNormal)
        assertTrue(hb.hasNumericResult)
        assertFalse(test.parameters[1].hasNumericResult)
    }

    @Test
    fun `unreadable subTest gives no parameters instead of a crash`() {
        val json = """{"subTestListDetails":[{"itemID":1,"itemName":"X","subTest":"not json"}]}"""
        val test = InvestigationMapper.labTest(AppGson.fromJson(json, LabTestsResponse::class.java).subTestListDetails!!.single())
        assertTrue(test.parameters.isEmpty())
    }

    @Test
    fun `trend drops non numeric readings, sorts by date, and hides a 0-0 range`() {
        val json = """{"graphResult":[
            {"subTestID":271,"subTestValue":"11.3","min":10.0,"max":16.5,"createdDate":"2025-11-10T12:23:10"},
            {"subTestID":271,"subTestValue":"NA","min":10.0,"max":16.5,"createdDate":"2024-01-01T00:00:00"},
            {"subTestID":271,"subTestValue":"11.9","min":0.0,"max":0.0,"createdDate":"2023-03-16T13:32:40"}]}"""
        val points = InvestigationMapper.trend(AppGson.fromJson(json, TrendResponse::class.java).graphResult!!)
        assertEquals(listOf(11.9, 11.3), points.map { it.value })
        assertNull(points[0].min)
        assertEquals(16.5, points[1].max!!, 0.0)
    }

    @Test
    fun `microbiology test reads sterile flag and results`() {
        val json = """{"microbiologySubCategoryWiseInvestigationDetails":[{"itemID":2156,"itemName":"SPUTUM FOR AFB 2 DAYS",
            "categoryID":2,"isCultureSterile":1,"collectionDate":"2025-05-08T10:39:00",
            "subTest":"[{\"id\":593,\"subTestName\":\"SPUTUM FOR AFB 2 DAYS\",\"result\":\"negative\",\"resultRemark\":\"<b>Smear</b>\"}]"}]}"""
        val test = InvestigationMapper.microbiologyTest(
            AppGson.fromJson(json, MicrobiologyReportResponse::class.java).microbiologySubCategoryWiseInvestigationDetails!!.single(),
        )
        assertTrue(test.isCultureSterile)
        assertEquals("negative", test.results.single().result)
        assertEquals("<b>Smear</b>", test.results.single().remark)
    }
}
