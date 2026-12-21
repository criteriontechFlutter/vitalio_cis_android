package com.critetiontech.ctvitalio.network

import com.critetiontech.ctvitalio.config.ApiConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Whether our servers actually answered the last call.
 *
 * The phone can report a working network (Wi-Fi without internet, a weak signal, a captive
 * portal) while no request gets through. The connectivity callbacks can't see that, so every
 * call reports here: any HTTP answer means reachable, a failure to connect means not.
 * [NetworkMonitor.isOnline] combines this with connectivity so the offline banner shows then too.
 */
object ServerReachability {

    private val _reachable = MutableStateFlow(true)
    val reachable: StateFlow<Boolean> = _reachable

    fun markReachable() { _reachable.value = true }
    fun markUnreachable() { _reachable.value = false }

    /**
     * Watches every call on the shared client. Only calls to our own backend count: a third-party
     * service being down isn't the phone being offline. A cancelled call says nothing either.
     */
    val interceptor = Interceptor { chain ->
        val ours = chain.request().url.toString().startsWith(ApiConfig.host)
        if (!ours) return@Interceptor chain.proceed(chain.request())
        val response: Response = try {
            chain.proceed(chain.request())
        } catch (e: IOException) {
            if (!chain.call().isCanceled()) markUnreachable()
            throw e
        }
        markReachable()
        response
    }
}
