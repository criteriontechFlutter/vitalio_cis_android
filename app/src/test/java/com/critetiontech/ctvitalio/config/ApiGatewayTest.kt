package com.critetiontech.ctvitalio.config

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class ApiGatewayTest {

    private val host = "http://10.0.0.1"

    @Test
    fun `gateway names the service in the path`() {
        assertEquals("http://10.0.0.1:4107/VitalioService/", ApiGateway.serviceUrl(host, 4082, viaGateway = true))
        assertEquals("http://10.0.0.1:4107/DietService/", ApiGateway.serviceUrl(host, 4096, viaGateway = true))
    }

    @Test
    fun `without the gateway, or without a route on it, calls go to the service's port`() {
        assertEquals("http://10.0.0.1:4082/", ApiGateway.serviceUrl(host, 4082, viaGateway = false))
        assertEquals("http://10.0.0.1:4100/", ApiGateway.serviceUrl(host, 4100, viaGateway = true))
        assertEquals("http://10.0.0.1:44374/", ApiGateway.serviceUrl(host, 44374, viaGateway = true))
    }

    @Test
    fun `finds the service's own address behind a gateway address`() {
        fun direct(url: String) = ApiGateway.directUrl(url.toHttpUrl())?.toString()
        assertEquals("http://10.0.0.1:4084/api/Users/VerifyPatientOTP?a=b%20c", direct("http://10.0.0.1:4107/UserService/api/Users/VerifyPatientOTP?a=b%20c"))
        assertEquals(null, direct("http://10.0.0.1:4084/api/Users/VerifyPatientOTP"))
        assertEquals(null, direct("http://10.0.0.1:4107/"))
    }
}
