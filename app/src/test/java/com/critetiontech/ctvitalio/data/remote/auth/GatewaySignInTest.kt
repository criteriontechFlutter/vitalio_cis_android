package com.critetiontech.ctvitalio.data.remote.auth

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class GatewaySignInTest {

    private val gateway = MockWebServer()
    private val service = MockWebServer()
    private val client = OkHttpClient.Builder()
        .addInterceptor(GatewaySignIn { it.newBuilder().port(service.port).removePathSegment(0).build() })
        .build()

    @Before
    fun setUp() {
        gateway.start()
        service.start()
        service.enqueue(MockResponse(code = 200, body = "service"))
    }

    @After
    fun tearDown() {
        gateway.close()
        service.close()
    }

    private fun post(path: String): Pair<Int, String> =
        client.newCall(Request.Builder().url(gateway.url(path)).post("otp".toRequestBody()).build())
            .execute().use { it.code to it.body.string() }

    @Test
    fun `sign-in stays on the gateway when it lets the call through`() {
        gateway.enqueue(MockResponse(code = 200, body = "gateway"))
        assertEquals(200 to "gateway", post(VERIFY))
        assertEquals(0, service.requestCount)
    }

    @Test
    fun `sign-in goes to the service when the gateway itself refuses it`() {
        gateway.enqueue(MockResponse(code = 401))
        assertEquals(200 to "service", post(VERIFY))
        val sent = service.takeRequest()
        assertEquals("/api/Users/VerifyPatientOTP", sent.url.encodedPath)
        assertEquals("otp", sent.body?.utf8())
    }

    @Test
    fun `a wrong OTP is not tried again`() {
        val wrong = """{"status":0,"message":"No record found."}"""
        gateway.enqueue(MockResponse(code = 401, body = wrong))
        assertEquals(401 to wrong, post(VERIFY))
        assertEquals(0, service.requestCount)
    }

    @Test
    fun `other calls never go around the gateway`() {
        gateway.enqueue(MockResponse(code = 401))
        assertEquals(401, post("/VitalioService/api/PatientVital/AddVital").first)
        assertEquals(0, service.requestCount)
    }

    private companion object {
        const val VERIFY = "/UserService/api/Users/VerifyPatientOTP"
    }
}
