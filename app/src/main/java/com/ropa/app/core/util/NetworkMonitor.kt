package com.ropa.app.core.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Observes connectivity - used by ViewModels to show the offline state. */
@Singleton
class NetworkMonitor @Inject constructor(
    @ApplicationContext context: Context,
) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnline = MutableStateFlow(currentOnline())

    val isOnline: Flow<Boolean> = _isOnline

    fun isOnlineNow(): Boolean = currentOnline()

    private fun currentOnline(): Boolean {
        val network: Network = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    init {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = true
            }

            override fun onLost(network: Network) {
                _isOnline.value = currentOnline()
            }
        }
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(callback)
        }
    }
}
