package com.simpleenergy.vehicledashboard.ui.common

import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `adds units to readings`() {
        assertEquals("82%", formatPercent(82))
        assertEquals("172 km", formatKilometres(172))
        assertEquals("34 km/h", formatSpeed(34))
    }

    @Test
    fun `shows a dash for a missing reading`() {
        assertEquals("—", formatPercent(null))
        assertEquals("—", formatKilometres(null))
        assertEquals("—", formatSpeed(null))
        assertEquals("—", formatLastUpdated(null))
    }

    @Test
    fun `shows the last update in the local time zone`() {
        val instant = Instant.parse("2026-12-24T11:30:00Z")

        val text = formatLastUpdated(instant, ZoneId.of("Asia/Kolkata"), Locale.UK)

        assertEquals("24 Dec 2026, 17:00", text)
    }
}
