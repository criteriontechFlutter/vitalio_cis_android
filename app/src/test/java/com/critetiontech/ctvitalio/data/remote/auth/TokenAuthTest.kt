package com.critetiontech.ctvitalio.data.remote.auth

import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class TokenAuthTest {

    private class MemoryStore(@Volatile var tokens: Tokens?) : TokenStore {
        override fun get() = tokens
        override fun set(tokens: Tokens?) { this.tokens = tokens }
    }

    private val server = MockWebServer()
    private val store = MemoryStore(Tokens("old", "refresh1"))
    private val refreshes = AtomicInteger()
    private var expired = 0

    /** Accepts only this token, like the gateway. */
    @Volatile private var goodToken = "new"

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = MockResponse(
                code = if (request.headers["Authorization"] == "Bearer $goodToken") 200 else 401,
                body = request.body?.utf8().orEmpty(),
            )
        }
        server.start()
    }

    @After
    fun tearDown() = server.close()

    private fun client(
        ownServer: Boolean = true,
        tokenRequired: Boolean = true,
        refresh: (String) -> RefreshResult = { RefreshResult.Renewed(Tokens("new", "refresh2")) },
    ): OkHttpClient = TokenAuth(
        store, { ownServer }, tokenRequired,
        refresh = { refreshes.incrementAndGet(); refresh(it) },
        onSessionExpired = { expired++ },
    ).applyTo(OkHttpClient.Builder()).build()

    private fun OkHttpClient.get(path: String = "/api/PatientVital/FetchLastVital"): Int =
        newCall(Request.Builder().url(server.url(path)).build()).execute().use { it.code }

    @Test
    fun `sends the saved token`() {
        goodToken = "old"
        assertEquals(200, client().get())
        assertEquals(0, refreshes.get())
    }

    @Test
    fun `never sends the token to other servers`() {
        assertEquals(401, client(ownServer = false).get())
        assertNull(server.takeRequest().headers["Authorization"])
        assertEquals(0, refreshes.get())
    }

    @Test
    fun `an expired token is renewed and the same call sent again`() {
        val call = Request.Builder().url(server.url("/api/PatientVital/AddVital")).post("weight=70".toRequestBody()).build()
        client().newCall(call).execute().use {
            assertEquals(200, it.code)
            assertEquals("weight=70", it.body.string())
        }
        assertEquals(Tokens("new", "refresh2"), store.tokens)
        assertEquals(0, expired)
    }

    @Test
    fun `calls that fail together share one refresh`() {
        val client = client(refresh = { Thread.sleep(200); RefreshResult.Renewed(Tokens("new", "refresh2")) })
        val pool = Executors.newFixedThreadPool(8)
        val start = CountDownLatch(1)
        val results = (1..8).map { pool.submit<Int> { start.await(); client.get() } }
        start.countDown()
        assertEquals(List(8) { 200 }, results.map { it.get(10, TimeUnit.SECONDS) })
        assertEquals(1, refreshes.get())
        pool.shutdown()
    }

    @Test
    fun `a refused refresh ends the session`() {
        assertEquals(401, client(refresh = { RefreshResult.Refused }).get())
        assertEquals(1, expired)
    }

    @Test
    fun `no network during the refresh keeps the patient signed in`() {
        assertEquals(401, client(refresh = { RefreshResult.Unavailable }).get())
        assertEquals(0, expired)
        assertEquals("old", store.tokens?.access)
    }

    @Test
    fun `a renewed token that is refused too is not renewed again`() {
        goodToken = "another"
        assertEquals(401, client().get())
        assertEquals(1, refreshes.get())
    }

    @Test
    fun `without a refresh token only the gateway's 401 ends the session`() {
        store.tokens = Tokens("old")
        client(tokenRequired = false).get()
        assertEquals(0, expired)
        client(tokenRequired = true).get()
        assertEquals(1, expired)
        store.tokens = null
        client(tokenRequired = true).get()
        assertEquals(2, expired)
    }

    @Test
    fun `a wrong OTP is not an ended session`() {
        assertEquals(401, client().get("/api/Users/VerifyPatientOTP"))
        assertNull(server.takeRequest().headers["Authorization"])
        assertEquals(0, expired)
        assertEquals(0, refreshes.get())
    }

    @Test
    fun `signing out during a refresh does not bring the token back`() {
        client(refresh = { store.tokens = null; RefreshResult.Renewed(Tokens("new", "refresh2")) }).get()
        assertNull(store.tokens)
    }

    @Test
    fun `reads tokens from the login answer`() {
        assertEquals(Tokens("a"), Tokens.from("""{"status":1,"responseValue":{"pid":1},"token":"a"}"""))
        assertEquals(Tokens("a", "b"), Tokens.from("""{"token":"a","refreshToken":"b"}"""))
        assertNull(Tokens.from("""{"status":1,"token":null}"""))
        assertNull(Tokens.from("not json"))
    }
}
