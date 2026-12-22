package com.nuvioyt.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NetworkType {
    NONE,
    WIFI,
    CELLULAR,
    ETHERNET,
}

/**
 * Lightweight live connectivity monitor backed by `ConnectivityManager.NetworkCallback`.
 * Checks both `NET_CAPABILITY_INTERNET` and transport type / validation.
 */
object NetworkMonitor {
    private var connectivityManager: ConnectivityManager? = null
    private var registered = false

    private val _networkType = MutableStateFlow(NetworkType.NONE)
    val networkType: StateFlow<NetworkType> = _networkType.asStateFlow()

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refresh()
        }

        override fun onLost(network: Network) {
            refresh()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            refresh()
        }
    }

    fun init(context: Context) {
        val cm = context.applicationContext.getSystemService(ConnectivityManager::class.java) ?: return
        connectivityManager = cm
        refresh()
        if (!registered) {
            runCatching {
                cm.registerDefaultNetworkCallback(callback)
                registered = true
            }
        }
    }

    fun refresh(): Boolean {
        val cm = connectivityManager ?: return _isOnline.value
        val type = runCatching {
            val active = cm.activeNetwork ?: return@runCatching NetworkType.NONE
            val caps = cm.getNetworkCapabilities(active) ?: return@runCatching NetworkType.NONE
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            if (!hasInternet) return@runCatching NetworkType.NONE
            val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkType.ETHERNET
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.CELLULAR
                isValidated -> NetworkType.WIFI
                else -> NetworkType.NONE
            }
        }.getOrDefault(NetworkType.NONE)

        _networkType.value = type
        val online = type != NetworkType.NONE
        _isOnline.value = online
        return online
    }

    /** Pure, unit-testable gate deciding whether inline feed autoplay is allowed on [network]. */
    fun isAutoplayAllowed(mode: AutoplayMode, network: NetworkType): Boolean {
        if (network == NetworkType.NONE) return false
        return when (mode) {
            AutoplayMode.ALWAYS_ON -> true
            AutoplayMode.WIFI_ONLY -> network == NetworkType.WIFI || network == NetworkType.ETHERNET
            AutoplayMode.MOBILE_ONLY -> network == NetworkType.CELLULAR
            AutoplayMode.OFF -> false
        }
    }
}
