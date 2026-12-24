// Astryxbook, 2026
package com.astryx.book.utils

import com.astryx.book.utils.ConnectionReading.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionReadingTest {

    @Test
    fun noConnection_orAWeakSignal_orASlowUpload_isWeak() {
        assertTrue(ConnectionReading(Kind.NONE).weak)
        assertTrue(ConnectionReading(Kind.CELLULAR, bars = 1).weak)
        assertTrue(ConnectionReading(Kind.CELLULAR, bars = 0, upKbps = 50_000).weak)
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
        // Unknown readings (a VPN with nothing under it, Android giving no estimate) blame nothing.
        assertFalse(ConnectionReading(Kind.OTHER, vpn = true).weak)
    }

    @Test
    fun theLogLine_saysWhatAndroidGave_only() {
        assertEquals("cellular (VPN), 1 of 4 bars, -112 dBm, 1500 kbps down, 300 up",
            ConnectionReading(Kind.CELLULAR, vpn = true, bars = 1, dbm = -112, downKbps = 1500, upKbps = 300).toString())
        assertEquals("wifi", ConnectionReading(Kind.WIFI).toString())
    }
}
