package com.example

import com.example.data.PayrollMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun payWeek_startsFridayAndEndsThursday() {
        // Friday Dec 25, 2026 starts its own week
        assertEquals("2026-12-25", PayrollMath.weekStartForDate("2026-12-25"))
        // Saturday Dec 26 .. Wednesday Dec 30 .. Thursday Dec 31 belong to Dec 25 week
        assertEquals("2026-12-25", PayrollMath.weekStartForDate("2026-12-26"))
        assertEquals("2026-12-25", PayrollMath.weekStartForDate("2026-12-30"))
        assertEquals("2026-12-25", PayrollMath.weekStartForDate("2026-12-31"))
        // Thursday Dec 24, 2026 is the last day of the Dec 18 week
        assertEquals("2026-12-18", PayrollMath.weekStartForDate("2026-12-24"))
        // Friday Jan 1, 2027 starts the next week
        assertEquals("2027-01-01", PayrollMath.weekStartForDate("2027-01-01"))
    }

    @Test
    fun payday_isFollowingFridayForWeeklyAndBiweekly() {
        assertEquals("2027-01-01", PayrollMath.paydayForPeriod("2026-12-25", weeks = 1))
        assertEquals("2027-01-08", PayrollMath.paydayForPeriod("2026-12-25", weeks = 2))
        assertEquals("Fri, Jan 1", PayrollMath.formatPayday("2026-12-25", weeks = 1))
        assertEquals("Fri, Jan 8", PayrollMath.formatPayday("2026-12-25", weeks = 2))
    }

    @Test
    fun holidays_onlyThanksgivingChristmasEveAndChristmasDay() {
        // 2025: 4th Thursday in Nov is Nov 27
        assertEquals("Thanksgiving", PayrollMath.holidayNameForDate("2025-11-27"))
        // 2026: 4th Thursday in Nov is Nov 26
        assertEquals("Thanksgiving", PayrollMath.holidayNameForDate("2026-11-26"))
        // 2027: 4th Thursday in Nov is Nov 25
        assertEquals("Thanksgiving", PayrollMath.holidayNameForDate("2027-11-25"))

        // Christmas Eve & Christmas Day
        assertEquals("Christmas Eve", PayrollMath.holidayNameForDate("2026-12-24"))
        assertEquals("Christmas Day", PayrollMath.holidayNameForDate("2026-12-25"))
        assertTrue(PayrollMath.isCompanyHoliday("2026-11-26"))
        assertTrue(PayrollMath.isCompanyHoliday("2026-12-24"))
        assertTrue(PayrollMath.isCompanyHoliday("2026-12-25"))

        // Non-holidays must not qualify
        assertNull(PayrollMath.holidayNameForDate("2026-12-30"))
        assertNull(PayrollMath.holidayNameForDate("2026-12-26"))
        assertNull(PayrollMath.holidayNameForDate("2026-11-27"))
        assertNull(PayrollMath.holidayNameForDate("2026-07-04"))
        assertNull(PayrollMath.holidayNameForDate("2027-01-01"))
        assertFalse(PayrollMath.isCompanyHoliday("2026-12-30"))
    }

    @Test
    fun holidayPay_computes15xStraightTime() {
        val (reg, hol, total) = PayrollMath.computeTotalPay(
            regularHours = 0.0,
            holidayHours = 8.0,
            hourlyRate = 20.0,
        )
        assertEquals(0.0, reg, 0.001)
        assertEquals(240.0, hol, 0.001)
        assertEquals(240.0, total, 0.001)
    }
}
