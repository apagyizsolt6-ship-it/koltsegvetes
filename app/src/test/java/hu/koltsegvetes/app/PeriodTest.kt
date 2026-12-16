package hu.koltsegvetes.app

import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.util.Period
import hu.koltsegvetes.app.util.PeriodType
import hu.koltsegvetes.app.util.balanceOf
import hu.koltsegvetes.app.util.elapsedDays
import hu.koltsegvetes.app.util.formatCompact
import hu.koltsegvetes.app.util.matchesSearch
import hu.koltsegvetes.app.util.monthlyTotals
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

class PeriodTest {

    private val originalZone = TimeZone.getDefault()

    @Before
    fun useBudapestTime() = TimeZone.setDefault(TimeZone.getTimeZone("Europe/Budapest"))

    @After
    fun restoreZone() = TimeZone.setDefault(originalZone)

    private fun at(year: Int, month: Int, day: Int, hour: Int = 12) =
        GregorianCalendar(year, month - 1, day, hour, 0).timeInMillis

    private fun days(period: Period): String {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        return "${format.format(period.start)}..${format.format(period.end - 1)}"
    }

    private fun item(type: TransactionType, amount: Double, date: Long) =
        TransactionEntity(title = "x", amount = amount, type = type, categoryId = 1, date = date)

    @Test
    fun periodsCoverTheExpectedDays() {
        val date = at(2026, 12, 16)
        assertEquals("2026-12-01..2026-12-31", days(Period.of(PeriodType.MONTH, date)))
        assertEquals("2026-12-14..2026-12-20", days(Period.of(PeriodType.WEEK, date)))
        assertEquals("2026-12-16..2026-12-16", days(Period.of(PeriodType.DAY, date)))
        assertEquals("2026-01-01..2026-12-31", days(Period.of(PeriodType.YEAR, date)))
        // A vasárnap még az előző hétfővel kezdődő héthez tartozik
        assertEquals("2026-12-14..2026-12-20", days(Period.of(PeriodType.WEEK, at(2026, 12, 20, 23))))
    }

    @Test
    fun shiftingCrossesYearsAndClockChanges() {
        assertEquals(
            "2027-01-01..2027-01-31",
            days(Period.of(PeriodType.MONTH, at(2026, 12, 31)).shifted(1))
        )
        assertEquals(
            "2026-12-28..2027-01-03",
            days(Period.of(PeriodType.WEEK, at(2026, 12, 21)).shifted(1))
        )
        // Október 25-én 25 órás a nap
        val range = Period.range(at(2026, 10, 27), at(2026, 10, 20))
        assertEquals("2026-10-20..2026-10-27", days(range))
        assertEquals("2026-10-12..2026-10-19", days(range.shifted(-1)))
        assertEquals("2026-10-28..2026-11-04", days(range.shifted(1)))
        val always = Period.of(PeriodType.ALL, 0)
        assertEquals(always, always.shifted(1))
    }

    @Test
    fun switchingLengthStaysNearTheSamePlace() {
        val now = at(2026, 12, 16)
        val december = Period.of(PeriodType.MONTH, now)
        assertEquals("2026-12-16..2026-12-16", days(december.switchedTo(PeriodType.DAY, now)))
        val november = december.shifted(-1)
        assertEquals("2026-11-01..2026-11-01", days(november.switchedTo(PeriodType.DAY, now)))
        assertEquals("2026-01-01..2026-12-31", days(november.switchedTo(PeriodType.YEAR, now)))
        assertEquals(december, november.switchedTo(PeriodType.MONTH, now))
        assertEquals(december, Period.of(PeriodType.ALL, 0).switchedTo(PeriodType.MONTH, now))
    }

    @Test
    fun budgetMonthAndDefaultDateFollowThePeriod() {
        val now = GregorianCalendar(2026, Calendar.DECEMBER, 31, 9, 0)
        val year = Period.of(PeriodType.YEAR, now.timeInMillis)
        assertEquals("2026-12-01..2026-12-31", days(year.budgetMonth(now.timeInMillis)))
        assertEquals("2025-01-01..2025-01-31", days(year.shifted(-1).budgetMonth(now.timeInMillis)))
        assertEquals(now.timeInMillis, year.defaultDate(now))
        val november = Period.of(PeriodType.MONTH, at(2026, 11, 5))
        assertEquals(at(2026, 11, 30, 9), november.defaultDate(now))
    }

    @Test
    fun statistics() {
        val december = Period.of(PeriodType.MONTH, at(2026, 12, 16))
        val items = listOf(
            item(TransactionType.EXPENSE, 100.0, december.start),
            item(TransactionType.EXPENSE, 50.0, december.start - 1),
            item(TransactionType.INCOME, 500.0, december.start)
        )
        assertEquals(350.0, balanceOf(items), 0.0)
        val totals = monthlyTotals(items, TransactionType.EXPENSE, december, count = 3)
        assertEquals(listOf(0.0, 50.0, 100.0), totals.map { it.amount })
        assertEquals(16, elapsedDays(december, null, at(2026, 12, 16)))
        assertEquals(30, elapsedDays(december.shifted(-1), null, at(2026, 12, 16)))
        val always = Period.of(PeriodType.ALL, 0)
        assertEquals(3, elapsedDays(always, at(2026, 12, 14), at(2026, 12, 16)))
        assertEquals(listOf("950", "56 e", "1,0 M"), listOf(950.0, 56_000.0, 999_900.0).map(::formatCompact))
    }

    @Test
    fun searchIgnoresCaseAndAccents() {
        assertTrue(matchesSearch(" udito", "Üdítő", null))
        assertTrue(matchesSearch("", null))
        assertFalse(matchesSearch("kenyér", "Üdítő", null))
    }
}
