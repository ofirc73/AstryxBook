// Astryxbook, 2026
package com.astryx.book.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager

/**
 * What Android says of the connection in use, for the music picker: what it is, the cell signal's
 * bars, the network's signal strength and Android's estimate of its speed (each null when Android
 * gives none). With a VPN on (Ofir's phone in the field had one, 2026-12-24), Android gives the VPN's
 * network the transports and the speed estimates of the networks it runs over, but no signal
 * strength: that one is read from the network of the same kind. These are estimates, not a
 * measurement: a cell with full bars can still be slow.
 */
data class ConnectionReading(
    val kind: Kind,
    val vpn: Boolean = false,
    /** The cell signal's level, 0 to 4, as the status bar shows it (a cellular network only; 0 is
     *  Android's "none or unknown"). */
    val bars: Int? = null,
    /** The network's signal strength in dBm (Wi-Fi's RSSI, a cell's), when Android gives one. */
    val dbm: Int? = null,
    val downKbps: Int? = null,
    val upKbps: Int? = null,
) {
    enum class Kind { NONE, CELLULAR, WIFI, OTHER }

    /**
     * Whether these show a weak or slow connection: none at all, a cell signal of one bar, a Wi-Fi
     * signal at [WEAK_WIFI_DBM] or under, or an upload estimate under [SLOW_UP_KBPS] (the photo goes
     * up to Facebook first). Unknown readings, 0 bars included, count as not weak.
     */
    val weak: Boolean
        get() = kind == Kind.NONE ||
            (bars != null && bars in 1..WEAK_BARS) ||
            (kind == Kind.WIFI && dbm != null && dbm <= WEAK_WIFI_DBM) ||
            (upKbps != null && upKbps < SLOW_UP_KBPS)

    /** For the log: "cellular (VPN), 1 of 4 bars, -112 dBm, 1500 kbps down, 300 kbps up". */
    override fun toString(): String = listOfNotNull(
        kind.name.lowercase() + if (vpn) " (VPN)" else "",
        bars?.let { "$it of 4 bars" },
        dbm?.let { "$it dBm" },
        downKbps?.let { "$it kbps down" },
        upKbps?.let { "$it kbps up" },
    ).joinToString(", ")

    companion object {
        const val WEAK_BARS = 1
        const val WEAK_WIFI_DBM = -80
        const val SLOW_UP_KBPS = 1000

        /** Nothing known: a reading that couldn't be taken. Blames nothing. */
        val UNKNOWN = ConnectionReading(Kind.OTHER)
    }
}

/** What a network's capabilities say, for [connectionReading]. */
data class NetworkFacts(
    val cellular: Boolean,
    val wifi: Boolean,
    val vpn: Boolean = false,
    val dbm: Int? = null,
    val downKbps: Int? = null,
    val upKbps: Int? = null,
)

/**
 * The reading for the network in use, [active] (null: none), given the device's other networks
 * that reach the internet, [others], and the cell's bars ([bars], asked for only on a cellular
 * one). A network that is both or neither cellular and Wi-Fi (a VPN over both, or over nothing
 * Android names) is OTHER. Under a VPN the kind and the speeds are the VPN's (Android's, from what it
 * runs over) and the dBm the other network's of that kind, when exactly one is up: with mobile data
 * kept up beside Wi-Fi (Android's default), the first network of any kind could be the wrong one.
 */
fun connectionReading(active: NetworkFacts?, others: List<NetworkFacts>, bars: () -> Int?): ConnectionReading {
    if (active == null) return ConnectionReading(ConnectionReading.Kind.NONE)
    val kind = when {
        active.cellular && !active.wifi -> ConnectionReading.Kind.CELLULAR
        active.wifi && !active.cellular -> ConnectionReading.Kind.WIFI
        else -> ConnectionReading.Kind.OTHER
    }
    val dbm = if (!active.vpn) active.dbm else when (kind) {
        ConnectionReading.Kind.CELLULAR -> others.filter { !it.vpn && it.cellular }.singleOrNull()?.dbm
        ConnectionReading.Kind.WIFI -> others.filter { !it.vpn && it.wifi }.singleOrNull()?.dbm
        else -> null
    }
    return ConnectionReading(
        kind = kind,
        vpn = active.vpn,
        bars = if (kind == ConnectionReading.Kind.CELLULAR) bars() else null,
        dbm = dbm,
        downKbps = active.downKbps,
        upKbps = active.upKbps,
    )
}

/**
 * The connection in use now ([ConnectionReading]). Needs only ACCESS_NETWORK_STATE. Never throws:
 * Android's calls can (WorkManager guards the same ones), and a reading for a log and a message
 * mustn't break ♪; one that can't be taken is [ConnectionReading.UNKNOWN].
 */
fun readConnection(context: Context): ConnectionReading = runCatching {
    val manager = context.getSystemService(ConnectivityManager::class.java) ?: return@runCatching ConnectionReading.UNKNOWN
    val active = manager.activeNetwork?.let(manager::getNetworkCapabilities)?.facts()
    @Suppress("DEPRECATION")
    val others = if (active?.vpn != true) emptyList() else manager.allNetworks.mapNotNull {
        manager.getNetworkCapabilities(it)?.takeIf { caps -> caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) }?.facts()
    }
    connectionReading(active, others) { runCatching { dataSimLevel(context) }.getOrNull() }
}.getOrDefault(ConnectionReading.UNKNOWN)

private fun NetworkCapabilities.facts() = NetworkFacts(
    cellular = hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
    wifi = hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
    vpn = hasTransport(NetworkCapabilities.TRANSPORT_VPN),
    dbm = signalStrength.takeIf { it != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED },
    downKbps = linkDownstreamBandwidthKbps.takeIf { it > 0 },
    upKbps = linkUpstreamBandwidthKbps.takeIf { it > 0 },
)

// The bars of the SIM that carries data (with two SIMs, the default TelephonyManager is the voice one).
private fun dataSimLevel(context: Context): Int? {
    val telephony = context.getSystemService(TelephonyManager::class.java) ?: return null
    val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) SubscriptionManager.getActiveDataSubscriptionId()
        else SubscriptionManager.getDefaultDataSubscriptionId()
    val sim = if (data == SubscriptionManager.INVALID_SUBSCRIPTION_ID) telephony else telephony.createForSubscriptionId(data)
    return sim.signalStrength?.level
}
