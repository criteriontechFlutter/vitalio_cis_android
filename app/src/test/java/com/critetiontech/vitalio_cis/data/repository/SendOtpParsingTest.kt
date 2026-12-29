package com.critetiontech.ctvitalio.data.repository

import com.critetiontech.ctvitalio.domain.model.toLoginPatient
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** SendLoginOtp response parsing: the new multi-patient shape and the old single-patient one. */
class SendOtpParsingTest {

    private fun parse(json: String) = Gson().fromJson(json, SendOtpDto::class.java).responseValue

    @Test
    fun `new shape returns every registered patient`() {
        val json = """
            {"status":1,"message":"Otp Send Successfully.","responseValue":{"mobileNo":"9000000000","otp":123456,
             "patients":[
               {"uhid":"UHID1","mobileNo":"9000000000","email":"a@b.c","patientName":"First","clientId":45,"isRegisterd":1},
               {"uhid":"UHID2","mobileNo":"9000000000","email":"","patientName":"Second","clientId":45,"isRegisterd":1},
               {"uhid":"UHID3","mobileNo":"9000000000","email":"","patientName":"Unregistered","clientId":45,"isRegisterd":0}
             ],"totalPatients":3}}
        """.trimIndent()
        val patients = parse(json).registeredPatients("9000000000")
        assertEquals(listOf("UHID1", "UHID2"), patients.map { it.uhid })
        assertEquals("First", patients[0].name)
        assertEquals(45, patients[0].clientId)
    }

    @Test
    fun `new shape with no registered patient is empty`() {
        val json = """{"status":1,"responseValue":{"patients":[{"uhid":"UHID1","isRegisterd":0}]}}"""
        assertTrue(parse(json).registeredPatients("9000000000").isEmpty())
    }

    @Test
    fun `old single-patient shape still works`() {
        val json = """{"status":1,"responseValue":{"uhid":"UHID9","patientName":"Old","clientId":1,"isRegisterd":1}}"""
        val patients = parse(json).registeredPatients("9000000000")
        assertEquals(listOf("UHID9"), patients.map { it.uhid })
    }

    @Test
    fun `old shape without uhid falls back to the entered key`() {
        val json = """{"status":1,"responseValue":{"isRegisterd":1}}"""
        assertEquals(listOf("9000000000"), parse(json).registeredPatients("9000000000").map { it.uhid })
    }

    @Test
    fun `not registered in either shape is empty`() {
        assertTrue(parse("""{"status":1,"responseValue":{"isRegisterd":0}}""").registeredPatients("x").isEmpty())
        assertTrue(parse("""{"status":0,"responseValue":{}}""").registeredPatients("x").isEmpty())
    }

    @Test
    fun `uhId and firstName lastName shape is read`() {
        val json = """
            {"status":1,"responseValue":{"mobileNo":"9000000000","patients":[
              {"pid":75,"uhId":"UHID1","firstName":"Demo","lastName":"New user","emailId":"a@b.c","clientId":45,"isRegisterd":1},
              {"pid":76,"uhId":"UHID2","firstName":"Solo","lastName":null,"emailId":"","clientId":45,"isRegisterd":1}
            ],"totalPatients":2}}
        """.trimIndent()
        val patients = parse(json).registeredPatients("9000000000")
        assertEquals(listOf("UHID1", "UHID2"), patients.map { it.uhid })
        assertEquals(listOf("Demo New user", "Solo"), patients.map { it.name })
        assertEquals("a@b.c", patients[0].email)
    }

    @Test
    fun `full profiles are attached for member switching`() {
        val json = """
            {"status":1,"responseValue":{"patients":[
              {"pid":75,"uhId":"UHID1","firstName":"Demo","lastName":"New user","dob":"2026-06-02","genderId":1,
               "cityId":1285,"stateId":15,"clientId":45,"height":"176.00cm","weight":null,"bloodGroupId":null,"isRegisterd":1},
              {"pid":0,"uhId":"UHID2","firstName":"No pid","isRegisterd":1}
            ]}}
        """.trimIndent()
        val members = attachProfiles(parse(json).registeredPatients("x"), json)
        val p = members[0].profile!!
        assertEquals(75, p.pid)
        assertEquals("UHID1", p.uhId)
        assertEquals("Demo", p.firstName)
        assertEquals(45, p.clientId)
        assertEquals("176.00cm", p.height)
        assertEquals(null, p.weight)
        // Without a pid there's no usable profile to switch to
        assertEquals(null, members[1].profile)
        assertEquals("Demo New user", p.toLoginPatient().name)
    }

    @Test
    fun `photo age and gender are read`() {
        val json = """
            {"status":1,"responseValue":{"patients":[
              {"uhId":"UHID1","firstName":"A","profileURL":"http://host:4082/Upload\\Image\\p.png","age":" 6M 6D","genderId":2,"isRegisterd":1},
              {"uhId":"UHID2","firstName":"B","profileURL":"","isRegisterd":1}
            ]}}
        """.trimIndent()
        val patients = parse(json).registeredPatients("x")
        assertEquals("http://host:4082/Upload/Image/p.png", patients[0].imageUrl)
        assertEquals("6M 6D", patients[0].age)
        assertEquals(2, patients[0].genderId)
        assertEquals("", patients[1].imageUrl)
    }
}
