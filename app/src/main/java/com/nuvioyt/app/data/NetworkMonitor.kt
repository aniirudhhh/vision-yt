package com.nuvioyt.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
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
 *
 * Online transitions are emitted immediately. Offline transitions are briefly debounced so
 * Samsung Doze wake-ups and Wi-Fi/cellular handoffs never flash a false "No internet" state.
 */
object NetworkMonitor {
    private const val OFFLINE_DEBOUNCE_MS = 1_500L

    private var connectivityManager: ConnectivityManager? = null
    private var registered = false
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val pendingOfflineRunnable = Runnable {
        val liveType = readActiveNetworkType()
        publishType(liveType)
    }

    private val _networkType = MutableStateFlow(NetworkType.NONE)
    val networkType: StateFlow<NetworkType> = _networkType.asStateFlow()

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refresh()
        }

        override fun onLost(network: Network) {
            val cm = connectivityManager
            val active = runCatching { cm?.activeNetwork }.getOrNull()
            // Ignore loss of a stale network when a newer active network is already connected.
            if (active != null && active != network) {
                refresh()
                return
            }
            scheduleOfflineConfirm()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val type = classifyCapabilities(networkCapabilities)
            if (type != NetworkType.NONE) {
                publishType(type)
            } else {
                val active = runCatching { connectivityManager?.activeNetwork }.getOrNull()
                if (active == null || active == network) {
                    scheduleOfflineConfirm()
                }
            }
        }
    }

    fun init(context: Context) {
        val cm = context.applicationContext.getSystemService(ConnectivityManager::class.java) ?: return
        connectivityManager = cm
        publishType(readActiveNetworkType())
        if (!registered) {
            runCatching {
                cm.registerDefaultNetworkCallback(callback)
                registered = true
            }
        }
    }

    /**
     * Re-reads the live active network synchronously.
     * - Returns the immediate live connectivity state (`true` if online right now).
     * - Emits going online immediately; debounces going offline briefly unless [immediateOffline] is true.
     */
    fun refresh(immediateOffline: Boolean = false): Boolean {
        val type = readActiveNetworkType()
        if (type != NetworkType.NONE || immediateOffline) {
            publishType(type)
        } else {
            scheduleOfflineConfirm()
        }
        return type != NetworkType.NONE
    }

    private fun readActiveNetworkType(): NetworkType {
        val cm = connectivityManager ?: return if (_isOnline.value) NetworkType.WIFI else NetworkType.NONE
        return runCatching {
            val active = cm.activeNetwork ?: return@runCatching NetworkType.NONE
            val caps = cm.getNetworkCapabilities(active) ?: return@runCatching NetworkType.NONE
            classifyCapabilities(caps)
        }.getOrDefault(NetworkType.NONE)
    }

    private fun classifyCapabilities(caps: NetworkCapabilities): NetworkType {
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return NetworkType.NONE
        val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkType.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkType.WIFI
            isValidated -> NetworkType.WIFI
            else -> NetworkType.NONE
        }
    }

    private fun publishType(type: NetworkType) {
        mainHandler.removeCallbacks(pendingOfflineRunnable)
        _networkType.value = type
        _isOnline.value = type != NetworkType.NONE
    }

    private fun scheduleOfflineConfirm() {
        mainHandler.removeCallbacks(pendingOfflineRunnable)
        mainHandler.postDelayed(pendingOfflineRunnable, OFFLINE_DEBOUNCE_MS)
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
