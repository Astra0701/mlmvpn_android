package com.onix.mae.internal.probe

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

/**
 * Faithful extraction of the upstream GameNetwork physical-network selection.
 * Kept internal to MAE; selection order and capability checks are unchanged.
 */
internal object GameNetwork {
    data class Picked(val network: Network, val caps: NetworkCapabilities) {
        val isWifi: Boolean get() = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val isCellular: Boolean get() = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    fun pick(context: Context): Picked? {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null
        return try {
            cm.activeNetwork?.let { n -> cm.getNetworkCapabilities(n)?.takeIf { it.isPhysicalInternet() }?.let { Picked(n, it) } }
                ?: cm.allNetworks
                    .mapNotNull { n -> cm.getNetworkCapabilities(n)?.takeIf { it.isPhysicalInternet() }?.let { Picked(n, it) } }
                    .sortedWith(
                        compareByDescending<Picked> { it.caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) }
                            .thenByDescending { it.isWifi || it.caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) }
                    )
                    .firstOrNull()
        } catch (e: Exception) {
            null
        }
    }

    fun standbyCellular(context: Context): Network? {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null
        return try {
            @Suppress("DEPRECATION")
            cm.allNetworks.firstOrNull { n ->
                cm.getNetworkCapabilities(n)?.let {
                    it.isPhysicalInternet() && it.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
                        it.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                } == true
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun NetworkCapabilities.isPhysicalInternet(): Boolean =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && !hasTransport(NetworkCapabilities.TRANSPORT_VPN)
}
