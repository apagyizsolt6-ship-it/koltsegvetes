package hu.koltsegvetes.app

import hu.koltsegvetes.app.util.DateUtils
import hu.koltsegvetes.app.util.RecurringSchedule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

class DateAndRecurringTest {

    private val originalZone = TimeZone.getDefault()

    @Before
    fun useBudapestTime() = TimeZone.setDefault(TimeZone.getTimeZone("Europe/Budapest"))

    @After
    fun restoreZone() = TimeZone.setDefault(originalZone)

    private fun day(millis: Long) = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(millis)

    private fun due(last: Int, dayOfMonth: Int, now: Calendar) =
        RecurringSchedule.dueOccurrences(last, dayOfMonth, now).map { day(it.date) }

    @Test
    fun day31StaysInShorterMonth() {
        val now = GregorianCalendar(2026, Calendar.DECEMBER, 31, 12, 0)
        assertEquals("2026-11-30", day(DateUtils.defaultDateFor(2026, Calendar.NOVEMBER, now)))
        assertEquals("2026-02-28", day(DateUtils.defaultDateFor(2026, Calendar.FEBRUARY, now)))
        assertEquals("2028-02-29", day(DateUtils.defaultDateFor(2028, Calendar.FEBRUARY, now)))
    }

    @Test
    fun datePickerConversionKeepsLocalDay() {
        // Helyi idő szerint már 16-a, UTC szerint még 15-e
        val local = GregorianCalendar(2026, Calendar.DECEMBER, 16, 0, 30).timeInMillis
        val picked = DateUtils.localDateToUtcMidnight(local)
        assertEquals(0L, picked % 86_400_000L)
        assertEquals(local, DateUtils.utcMidnightToLocalDate(picked, timeSource = local))
    }

    @Test
    fun catchesUpMissedMonthsAcrossYearEnd() {
        val now = GregorianCalendar(2027, Calendar.FEBRUARY, 10)
        val last = DateUtils.monthIndex(2026, Calendar.OCTOBER)
        assertEquals(
            listOf("2026-11-05", "2026-12-05", "2027-01-05", "2027-02-05"),
            due(last, 5, now)
        )
        assertEquals(listOf("2026-11-20", "2026-12-20", "2027-01-20"), due(last, 20, now))
    }

    @Test
    fun day31IsDueOnLastDayOfShortMonth() {
        val last = DateUtils.monthIndex(2027, Calendar.JANUARY)
        assertTrue(due(last, 31, GregorianCalendar(2027, Calendar.FEBRUARY, 27)).isEmpty())
        assertEquals(listOf("2027-02-28"), due(last, 31, GregorianCalendar(2027, Calendar.FEBRUARY, 28)))
    }

    @Test
    fun newRuleDoesNotBackfillUnlessAsked() {
        val now = GregorianCalendar(2026, Calendar.DECEMBER, 16)
        assertTrue(due(RecurringSchedule.startingPoint(5, false, now), 5, now).isEmpty())
        assertEquals(
            listOf("2026-12-05"),
            due(RecurringSchedule.startingPoint(5, true, now), 5, now)
        )
        val upcoming = RecurringSchedule.startingPoint(20, false, now)
        assertEquals("2026-12-20", day(RecurringSchedule.nextDate(upcoming, 20)))
    }
}
