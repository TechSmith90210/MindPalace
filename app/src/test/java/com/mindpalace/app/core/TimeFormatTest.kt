package com.mindpalace.app.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TimeFormatTest {
    @Test
    fun `stored UTC times are shown in the reader's own time`() {
        val india = ZoneId.of("Asia/Kolkata")
        listOf("2026-12-26T21:03:00.123456", "2026-12-26T21:03:00.123Z").forEach {
            val shown = parseStoredTime(it, india)!!.toLocalDateTime()
            assertEquals(LocalDateTime.of(2026, 12, 27, 2, 33), shown.withNano(0))
        }
    }

    @Test
    fun `the date on the hills has a year only when it is another year`() {
        val written = parseStoredTime("2026-12-28T04:11:00", ZoneId.of("Asia/Kolkata"))!!
        assertEquals("Monday 28 December", longDay(written, LocalDate.of(2026, 12, 30)))
        assertEquals("Monday 28 December 2026", longDay(written, LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun `lists name today and yesterday and shorten other days`() {
        val zone = ZoneId.of("Asia/Kolkata")
        fun shown(input: String) = shortDay(input, LocalDate.of(2026, 12, 28), zone)
        assertEquals("Today", shown("2026-12-27T21:00:00"))
        assertEquals("Yesterday", shown("2026-12-27T04:00:00"))
        assertEquals("23 Dec", shown("2026-12-23T04:00:00"))
        assertEquals("23 Dec 2025", shown("2025-12-23T04:00:00"))
        assertEquals(null, shown(""))
    }

    @Test
    fun `the month someone joined is read from a time or a date`() {
        val zone = ZoneId.of("Asia/Kolkata")
        assertEquals("June 2025", monthAndYear("2025-05-31T20:00:00.123+00:00", zone))
        assertEquals("June 2025", monthAndYear("2025-06-04", zone))
        assertEquals(null, monthAndYear("soon", zone))
    }
}
