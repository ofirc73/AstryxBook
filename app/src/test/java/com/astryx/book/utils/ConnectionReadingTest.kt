// Astryxbook, 2026
package com.astryx.book.utils

import com.astryx.book.utils.ConnectionReading.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionReadingTest {

    @Test
    fun noConnection_orAWeakSignal_orASlowUpload_isWeak() {
        assertTrue(ConnectionReading(Kind.NONE).weak)
        assertTrue(ConnectionReading(Kind.CELLULAR, bars = 1).weak)
        assertTrue(ConnectionReading(Kind.WIFI, dbm = -85).weak)
        // The photo goes up to Facebook first: a slow upload, whatever the bars.
        assertTrue(ConnectionReading(Kind.CELLULAR, bars = 4, upKbps = 300).weak)
    }

    @Test
    fun aGoodSignal_orNothingKnown_isntWeak() {
        assertFalse(ConnectionReading(Kind.CELLULAR, bars = 2, upKbps = 5_000).weak)
        assertFalse(ConnectionReading(Kind.WIFI, dbm = -60, upKbps = 20_000).weak)
        // A cell's dBm isn't compared: its bars say it, and their range differs by technology.
        assertFalse(ConnectionReading(Kind.CELLULAR, dbm = -110).weak)
        // 0 bars is Android's "none or unknown".
        assertFalse(ConnectionReading(Kind.CELLULAR, bars = 0).weak)
        // A reading that couldn't be taken, or a VPN over nothing Android names, blames nothing.
        assertFalse(ConnectionReading.UNKNOWN.weak)
        assertFalse(ConnectionReading(Kind.OTHER, vpn = true).weak)
    }

    @Test
    fun theLogLine_saysWhatAndroidGave_only() {
        assertEquals("cellular (VPN), 1 of 4 bars, -112 dBm, 1500 kbps down, 300 kbps up",
            ConnectionReading(Kind.CELLULAR, vpn = true, bars = 1, dbm = -112, downKbps = 1500, upKbps = 300).toString())
        assertEquals("wifi, 300 kbps up", ConnectionReading(Kind.WIFI, upKbps = 300).toString())
    }

    private val wifi = NetworkFacts(cellular = false, wifi = true, dbm = -55, downKbps = 30_000, upKbps = 12_000)
    private val mobile = NetworkFacts(cellular = true, wifi = false, dbm = -115, downKbps = 2_000, upKbps = 500)

    @Test
    fun theNetworkInUse_isRead_withItsBars_onlyWhenCellular() {
        assertEquals(Kind.NONE, connectionReading(null, emptyList()) { 3 }.kind)
        assertEquals(ConnectionReading(Kind.WIFI, dbm = -55, downKbps = 30_000, upKbps = 12_000),
            connectionReading(wifi, emptyList()) { error("no bars for Wi-Fi") })
        assertEquals(ConnectionReading(Kind.CELLULAR, bars = 1, dbm = -115, downKbps = 2_000, upKbps = 500),
            connectionReading(mobile, emptyList()) { 1 })
    }

    @Test
    fun aVpnOverWifi_withMobileDataUpToo_isReadAsTheWifi() {
        // Android keeps mobile data up beside Wi-Fi: the VPN's own transports and estimates say which
        // it runs over, and only its missing dBm comes from the other network, of that kind.
        val vpn = NetworkFacts(cellular = false, wifi = true, vpn = true, downKbps = 25_000, upKbps = 10_000)
        val reading = connectionReading(vpn, listOf(mobile, wifi, vpn)) { error("no bars for Wi-Fi") }
        assertEquals(ConnectionReading(Kind.WIFI, vpn = true, dbm = -55, downKbps = 25_000, upKbps = 10_000), reading)
        assertFalse(reading.weak)
    }

    @Test
    fun aVpnOverNothingKnown_orOverBoth_isOther_withNoSignal() {
        val overNothing = NetworkFacts(cellular = false, wifi = false, vpn = true)
        assertEquals(ConnectionReading(Kind.OTHER, vpn = true), connectionReading(overNothing, listOf(mobile, wifi)) { 1 })
        val overBoth = NetworkFacts(cellular = true, wifi = true, vpn = true, upKbps = 500)
        val reading = connectionReading(overBoth, listOf(mobile, wifi)) { 1 }
        assertEquals(Kind.OTHER, reading.kind)
        assertNull(reading.dbm)
        assertNull(reading.bars)
    }

    @Test
    fun aVpnOverMobile_withTwoMobileNetworks_givesNoDbm() {
        val vpn = NetworkFacts(cellular = true, wifi = false, vpn = true, upKbps = 800)
        val reading = connectionReading(vpn, listOf(mobile, mobile.copy(dbm = -90))) { 2 }
        assertEquals(ConnectionReading(Kind.CELLULAR, vpn = true, bars = 2, upKbps = 800), reading)
    }
}
