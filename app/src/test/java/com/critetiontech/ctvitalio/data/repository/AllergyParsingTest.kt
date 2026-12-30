package com.critetiontech.ctvitalio.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AllergyParsingTest {

    @Test
    fun `reads the record id apart from detailID`() {
        val list = parseAllergies(true, """{"status":1,"responseValue":[{"id":812,"detailID":0,"substanceName":"Milk"}]}""")
        assertEquals(812, list!!.single().id)
        assertEquals("Milk", list.single().substanceName)
    }

    @Test
    fun `no record found is an empty list, so a deleted last allergy goes away`() {
        assertEquals(0, parseAllergies(false, """{"status":0,"message":"failure","responseValue":"No record found"}""")!!.size)
    }

    @Test
    fun `any other failure is never an empty list`() {
        assertNull(parseAllergies(false, """{"status":0,"responseValue":"Patient not exists..!!"}"""))
        assertNull(parseAllergies(false, "No Connection & No Cache"))
        assertNull(parseAllergies(true, """{"status":0,"responseValue":null}"""))
        assertNull(parseAllergies(true, null))
    }
}
