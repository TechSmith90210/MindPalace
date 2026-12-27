package com.mindpalace.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TimeFormatTest {
    @Test
    fun `stored UTC times are shown in the reader's own time`() {
        val india = ZoneId.of("Asia/Kolkata")
        listOf("2026-12-26T21:03:00.123456", "2026-12-26T21:03:00.123Z").forEach {
            val shown = formatCustomDateTime(it, india)
            assertTrue(shown, shown.startsWith("27 Dec 2026, 02:33"))
        }
    }

    @Test
    fun `the date on the hills has a year only when it is another year`() {
        val written = parseStoredTime("2026-12-28T04:11:00", ZoneId.of("Asia/Kolkata"))!!
        assertEquals("Monday 28 December", longDay(written, LocalDate.of(2026, 12, 30)))
        assertEquals("Monday 28 December 2026", longDay(written, LocalDate.of(2027, 1, 1)))
    }
}
