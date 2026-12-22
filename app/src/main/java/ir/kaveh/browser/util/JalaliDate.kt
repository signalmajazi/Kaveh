package ir.kaveh.browser.util

import ir.kaveh.browser.ui.i18n.tr
import java.util.Calendar

/**
 * Small, dependency-free Jalali (Solar Hijri) date helper so the UI never depends on
 * device locale data being present. Pure JVM, unit-tested.
 */
object JalaliDate {

    private val monthNames: Array<String>
        get() = arrayOf(
            tr("فروردین", "Farvardin"), tr("اردیبهشت", "Ordibehesht"), tr("خرداد", "Khordad"),
            tr("تیر", "Tir"), tr("مرداد", "Mordad"), tr("شهریور", "Shahrivar"),
            tr("مهر", "Mehr"), tr("آبان", "Aban"), tr("آذر", "Azar"),
            tr("دی", "Dey"), tr("بهمن", "Bahman"), tr("اسفند", "Esfand"),
        )

    private val weekDays: Array<String>
        get() = arrayOf(
            tr("شنبه", "Saturday"), tr("یک‌شنبه", "Sunday"), tr("دوشنبه", "Monday"),
            tr("سه‌شنبه", "Tuesday"), tr("چهارشنبه", "Wednesday"),
            tr("پنج‌شنبه", "Thursday"), tr("جمعه", "Friday"),
        )

    /** Converts a Gregorian date to Jalali. Returns [year, month(1..12), day(1..31)]. */
    fun toJalali(gy0: Int, gm0: Int, gd0: Int): IntArray {
        val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy = gy0 - 1600
        val gm = gm0 - 1
        val gd = gd0 - 1
        var gDayNo = 365 * gy + (gy + 3) / 4 - (gy + 99) / 100 + (gy + 399) / 400 +
            gd + gDaysInMonth[gm]
        val leap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        if (gm > 1 && leap) gDayNo += 1
        var jDayNo = gDayNo - 79
        val jNp = jDayNo / 12053
        jDayNo %= 12053
        var jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)
        jDayNo %= 1461
        if (jDayNo >= 366) {
            jy += (jDayNo - 1) / 365
            jDayNo = (jDayNo - 1) % 365
        }
        // In a leap year the 366th day (day index 365) is Esfand 30. The fixed month table
        // below only has 29 days for Esfand, so handle that single day explicitly.
        if (jDayNo >= 365) {
            return intArrayOf(jy, 12, 30)
        }
        val jMonthLens = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29)
        var jm = 0
        while (jm < 12 && jDayNo >= jMonthLens[jm]) {
            jDayNo -= jMonthLens[jm]
            jm++
        }
        return intArrayOf(jy, jm + 1, jDayNo + 1)
    }

    fun toPersianDigits(text: String): String = buildString(text.length) {
        for (ch in text) {
            if (ch in '0'..'9') append('۰' + (ch - '0')) else append(ch)
        }
    }

    /** Formats a moment as «سه‌شنبه ۱ دی ۱۴۰۳». */
    fun format(calendar: Calendar, withWeekday: Boolean = true): String {
        val j = toJalali(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH),
        )
        val weekdayIndex = calendar.get(Calendar.DAY_OF_WEEK) % 7
        val date = "${toPersianDigits(j[2].toString())} ${monthNames[j[1] - 1]} ${toPersianDigits(j[0].toString())}"
        return if (withWeekday) "${weekDays[weekdayIndex]} $date" else date
    }

    fun formatNow(withWeekday: Boolean = true): String = format(Calendar.getInstance(), withWeekday)

    fun formatMillis(millis: Long, withWeekday: Boolean = false): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return format(cal, withWeekday)
    }

    fun formatDateTime(millis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        val h = toPersianDigits(cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0'))
        val m = toPersianDigits(cal.get(Calendar.MINUTE).toString().padStart(2, '0'))
        return "${format(cal, withWeekday = false)} — $h:$m"
    }
}
