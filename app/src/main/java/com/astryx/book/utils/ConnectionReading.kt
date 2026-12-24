// Astryxbook, 2026
package com.astryx.book.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.telephony.TelephonyManager

/**
 * What Android says of the connection in use, for the music picker: what it is, the cell signal's
 * bars, the network's signal strength and Android's estimate of its speed (each null when Android
 * gives none). With a VPN on, the readings are of the network the VPN runs over: the VPN's own
 * network has no signal and no estimate of its own (Ofir's phone in the field had one, 2026-12-24).
 * These are estimates, not a measurement: a cell with full bars can still be slow.
 */
data class ConnectionReading(
    val kind: Kind,
    val vpn: Boolean = false,
    /** The cell signal's level, 0 to 4, as the status bar shows it (a cellular network only). */
    val bars: Int? = null,
    /** The network's signal strength in dBm (Wi-Fi's RSSI, a cell's), when Android gives one. */
    val dbm: Int? = null,
    val downKbps: Int? = null,
    val upKbps: Int? = null,
) {
    enum class Kind { NONE, CELLULAR, WIFI, OTHER }

    /**
     * Whether these show a weak or slow connection: none at all, a cell signal of one bar or none,
     * a Wi-Fi signal at [WEAK_WIFI_DBM] or under, or an upload estimate under [SLOW_UP_KBPS] (the
     * photo goes up to Facebook first). Unknown readings count as not weak.
     */
    val weak: Boolean
        get() = kind == Kind.NONE ||
            (bars != null && bars <= WEAK_BARS) ||
            (kind == Kind.WIFI && dbm != null && dbm <= WEAK_WIFI_DBM) ||
            (upKbps != null && upKbps < SLOW_UP_KBPS)

    /** For the log: "cellular (VPN), 1 of 4 bars, -112 dBm, 1500 kbps down, 300 up". */
    override fun toString(): String = listOfNotNull(
        kind.name.lowercase() + if (vpn) " (VPN)" else "",
        bars?.let { "$it of 4 bars" },
        dbm?.let { "$it dBm" },
        downKbps?.let { "$it kbps down" },
        upKbps?.let { "$it up" },
    ).joinToString(", ")

    companion object {
        const val WEAK_BARS = 1
        const val WEAK_WIFI_DBM = -80
        const val SLOW_UP_KBPS = 1000
    }
}

/** The connection in use now ([ConnectionReading]). Needs only ACCESS_NETWORK_STATE. */
fun readConnection(context: Context): ConnectionReading {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    val active = manager?.activeNetwork?.let(manager::getNetworkCapabilities)
        ?: return ConnectionReading(ConnectionReading.Kind.NONE)
    val vpn = active.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    val network = if (vpn) underVpn(manager) ?: active else active
    val kind = when {
        network.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionReading.Kind.CELLULAR
        network.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionReading.Kind.WIFI
        else -> ConnectionReading.Kind.OTHER
    }
    val bars = if (kind != ConnectionReading.Kind.CELLULAR) null else
        runCatching { context.getSystemService(TelephonyManager::class.java)?.signalStrength?.level }.getOrNull()
    return ConnectionReading(
        kind = kind,
        vpn = vpn,
        bars = bars,
        dbm = network.signalStrength.takeIf { it != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED },
        downKbps = network.linkDownstreamBandwidthKbps.takeIf { it > 0 },
        upKbps = network.linkUpstreamBandwidthKbps.takeIf { it > 0 },
    )
}

// The network a VPN runs over: the one other network that reaches the internet. (Android's own
// getUnderlyingNetworks is for the system only.)
@Suppress("DEPRECATION")
private fun underVpn(manager: ConnectivityManager): NetworkCapabilities? =
    manager.allNetworks.mapNotNull(manager::getNetworkCapabilities).firstOrNull {
        !it.hasTransport(NetworkCapabilities.TRANSPORT_VPN) &&
            it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
