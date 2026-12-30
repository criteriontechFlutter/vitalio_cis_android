package com.critetiontech.ctvitalio.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.critetiontech.ctvitalio.utils.NetworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn

class NetworkMonitor(context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The device has a network; says nothing about whether our server answers on it. */
    private val connected = callbackFlow {
        // Callbacks arrive per network (Wi-Fi and mobile data separately); losing one while
        // another is still up must not read as offline.
        val networks = java.util.concurrent.ConcurrentHashMap.newKeySet<Network>()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                networks += network
                // A new network deserves a fresh try; the next call will say if it works
                ServerReachability.markReachable()
                trySend(true)
            }
            override fun onLost(network: Network) { networks -= network; trySend(networks.isNotEmpty()) }
            override fun onUnavailable() { trySend(networks.isNotEmpty()) }
        }

        // Not VALIDATED: a LAN test server answers on Wi-Fi that has no internet. Whether calls
        // really get through is ServerReachability's job.
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        connectivityManager.registerNetworkCallback(request, callback)
        trySend(NetworkUtils.isConnected(context))

        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }

    /**
     * Online means a network is up and our server answered the last call on it. Weak signal or
     * Wi-Fi without internet reads as offline once a call fails, not after every screen times out.
     */
    val isOnline: StateFlow<Boolean> = combine(connected, ServerReachability.reachable) { up, reachable -> up && reachable }
        .distinctUntilChanged()
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NetworkUtils.isConnected(context) && ServerReachability.reachable.value
        )
}