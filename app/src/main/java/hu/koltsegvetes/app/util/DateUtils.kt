package hu.koltsegvetes.app.util

import java.util.Calendar
import java.util.TimeZone

/** A hónapok mindenhol 0..11 közöttiek, a [Calendar.MONTH] szerint. */
object DateUtils {

    /** Folytonos hónapsorszám, amellyel évhatáron át is lehet számolni. */
    fun monthIndex(year: Int, month: Int): Int = year * 12 + month

    fun monthIndex(calendar: Calendar): Int =
        monthIndex(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH))

    /** A hónap adott napja; ha a hónap rövidebb, akkor az utolsó napja. */
    fun dateInMonth(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 12,
        minute: Int = 0,
        second: Int = 0
    ): Long {
        val calendar = Calendar.getInstance()
        calendar.clear()
        // Előbb a hónap elsejére állunk, különben a 31-e átcsordulna a következő hónapba.
        calendar.set(year, month, 1, hour, minute, second)
        val lastDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        calendar.set(Calendar.DAY_OF_MONTH, day.coerceIn(1, lastDay))
        return calendar.timeInMillis
    }

    /** Új tétel alapdátuma: most, vagy a kiválasztott hónap ugyanezen napja. */
    fun defaultDateFor(year: Int, month: Int, now: Calendar = Calendar.getInstance()): Long {
        if (monthIndex(year, month) == monthIndex(now)) return now.timeInMillis
        return dateInMonth(
            year = year,
            month = month,
            day = now.get(Calendar.DAY_OF_MONTH),
            hour = now.get(Calendar.HOUR_OF_DAY),
            minute = now.get(Calendar.MINUTE),
            second = now.get(Calendar.SECOND)
        )
    }

    /** A mostani időpont [days] nappal korábban. */
    fun daysAgo(days: Int): Long =
        Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -days) }.timeInMillis

    /** A dátumválasztó UTC éjfélt vár; ez a helyi naptári napot alakítja át. */
    fun localDateToUtcMidnight(localMillis: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = localMillis }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }

    /** A dátumválasztóban kijelölt nap helyi időben, a [timeSource] időpontjával. */
    fun utcMidnightToLocalDate(utcMillis: Long, timeSource: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
        return Calendar.getInstance().apply {
            timeInMillis = timeSource
            set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }
}
