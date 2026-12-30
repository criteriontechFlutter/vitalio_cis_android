package com.critetiontech.ctvitalio.data.remote.network

import com.critetiontech.ctvitalio.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerMessageTest {

    @Test
    fun `shows the server's own words`() {
        assertEquals("Invalid Uhid Number", ServerMessage.find("""{"status":0,"message":"Invalid Uhid Number"}"""))
        assertEquals("Already Exists!", ServerMessage.find("""{"status":0,"message":"failure","responseValue":"Already Exists!"}"""))
        assertEquals("No record found.", ServerMessage.find("""{"Status":0,"Message":"No record found.","ResponseValue":null}"""))
    }

    @Test
    fun `a validation error names the field`() {
        val raw = """{"title":"One or more validation errors occurred.","errors":{"Zip":["The Zip field is required."]}}"""
        assertEquals("The Zip field is required.", ServerMessage.find(raw))
    }

    @Test
    fun `code errors and empty words are not shown`() {
        assertNull(ServerMessage.find("""{"status":0,"message":"failed","responseValue":"String reference not set to an instance of a String. (Parameter 's')"}"""))
        assertNull(ServerMessage.find("""{"message":"failure","responseValue":[]}"""))
        assertNull(ServerMessage.find("""{"message":"success","responseValue":"12"}"""))
        assertNull(ServerMessage.find("<html>502 Bad Gateway</html>"))
        assertNull(ServerMessage.find(null as String?))
    }

    @Test
    fun `without a reason the line fits what went wrong`() {
        assertEquals(R.string.error_no_internet, ServerMessage.fallback(504, "No Connection & No Cache"))
        assertEquals(R.string.error_cannot_reach_server, ServerMessage.fallback(500, "Exception: timeout"))
        assertEquals(R.string.error_sign_in_again, ServerMessage.fallback(401, ""))
        assertEquals(R.string.error_too_many_requests, ServerMessage.fallback(429, ""))
        assertEquals(R.string.error_server_trouble, ServerMessage.fallback(502, ""))
        assertEquals(R.string.error_something_wrong, ServerMessage.fallback(400, ""))
    }
}
