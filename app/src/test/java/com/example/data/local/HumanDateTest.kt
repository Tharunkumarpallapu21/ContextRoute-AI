package com.example.data.local

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class HumanDateTest {
    @Test fun formatsTodayTomorrowAndYesterday() {
        val today = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 24, 19, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        fun day(offset: Int) = (today.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, offset)
        }.timeInMillis
        assertEquals("Today, 7:00 PM", IndiaFormatters.formatIndiaDateTime(day(0), day(0)))
        assertEquals("Tomorrow, 7:00 PM", IndiaFormatters.formatIndiaDateTime(day(1), day(0)))
        assertEquals("Yesterday, 7:00 PM", IndiaFormatters.formatIndiaDateTime(day(-1), day(0)))
    }
}
