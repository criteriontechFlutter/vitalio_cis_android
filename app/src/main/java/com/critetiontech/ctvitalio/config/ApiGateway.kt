package com.critetiontech.ctvitalio.config

import okhttp3.HttpUrl

/**
 * The backend's API gateway: one port for every service, with the service named in the path
 * ("host:4107/VitalioService/api/…"). It answers 401 to calls without a login token.
 */
object ApiGateway {

    private const val PORT = 4107

    private val SERVICES = mapOf(
        4082 to "VitalioService",
        4084 to "UserService",
        4088 to "BillingService",
        4090 to "LabService",
        4096 to "DietService",
        4119 to "GlobalService",
    )

    /**
     * Base URL of the service on [port]: through the gateway, or straight to its port. Services the
     * gateway has no usable route for (chat, whose paths aren't "api/…/…", and 44374) always go direct.
     */
    fun serviceUrl(host: String, port: Int, viaGateway: Boolean): String {
        val service = SERVICES[port].takeIf { viaGateway }
        return if (service != null) "$host:$PORT/$service/" else "$host:$port/"
    }

    /** The address of a gateway [url] on the service's own port, or null if it isn't a gateway address. */
    fun directUrl(url: HttpUrl): HttpUrl? {
        if (url.port != PORT) return null
        val port = SERVICES.entries.find { it.value == url.pathSegments.first() }?.key ?: return null
        return url.newBuilder().port(port).removePathSegment(0).build()
    }
}
