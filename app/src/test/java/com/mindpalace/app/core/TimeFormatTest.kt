package com.mindpalace.app.core

import org.junit.Assert.assertTrue
import org.junit.Test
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
}
