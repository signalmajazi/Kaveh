package ir.kaveh.browser

import ir.kaveh.browser.util.JalaliDate
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class JalaliDateTest {

    @Test
    fun nowruz1403() {
        assertArrayEquals(intArrayOf(1403, 1, 1), JalaliDate.toJalali(2024, 3, 20))
    }

    @Test
    fun nowruz1404() {
        assertArrayEquals(intArrayOf(1404, 1, 1), JalaliDate.toJalali(2025, 3, 21))
    }

    @Test
    fun firstDayOfDey1403() {
        assertArrayEquals(intArrayOf(1403, 10, 1), JalaliDate.toJalali(2024, 12, 21))
    }

    @Test
    fun endOfYear1403() {
        // 1403 is a leap year in the Jalali calendar (Esfand has 30 days).
        assertArrayEquals(intArrayOf(1403, 12, 30), JalaliDate.toJalali(2025, 3, 20))
    }

    @Test
    fun persianDigits() {
        assertEquals("۱۴۰۳/۱۰/۰۲", JalaliDate.toPersianDigits("1403/10/02"))
    }
}
