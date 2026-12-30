package com.critetiontech.ctvitalio.data.offline

import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class SendResultTest {

    private fun retried(code: Int, raw: String = ""): Boolean =
        SendResult.isNetworkFailure(Response.error<ResponseBody>(code, raw.toResponseBody(null)), raw)

    @Test
    fun `an entry is kept for later when the login ran out or the gateway is busy`() {
        assertTrue(retried(401))
        assertTrue(retried(429))
        assertTrue(retried(502))
        assertTrue(retried(500, "Exception: timeout"))
    }

    @Test
    fun `an entry the server refused is not sent again`() {
        assertFalse(retried(400))
        assertFalse(retried(500, """{"status":0}"""))
    }
}
