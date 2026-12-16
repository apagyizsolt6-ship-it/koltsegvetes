package hu.koltsegvetes.app.util

import java.util.Calendar

data class DueOccurrence(val monthIndex: Int, val date: Long)

/** Az ismétlődő tételek esedékességének számítása. */
object RecurringSchedule {

    /**
     * Az utoljára rögzített hónap óta esedékessé vált alkalmak. Ha az appot hónapokig
     * nem nyitották meg, minden kimaradt hónaphoz ad egyet.
     */
    fun dueOccurrences(
        lastGeneratedMonth: Int,
        dayOfMonth: Int,
        now: Calendar = Calendar.getInstance()
    ): List<DueOccurrence> =
        (lastGeneratedMonth + 1..latestDueMonth(dayOfMonth, now)).map { index ->
            DueOccurrence(index, occurrenceDate(index, dayOfMonth))
        }

    /**
     * Új, módosított vagy újra bekapcsolt szabály kiindulópontja: ami ma előtt járt le,
     * azt nem pótoljuk. Az [includeCurrentMonth] kéri az e havi, már esedékes tételt is.
     */
    fun startingPoint(
        dayOfMonth: Int,
        includeCurrentMonth: Boolean,
        now: Calendar = Calendar.getInstance()
    ): Int {
        val latestDue = latestDueMonth(dayOfMonth, now)
        val currentMonth = DateUtils.monthIndex(now)
        return if (includeCurrentMonth && latestDue == currentMonth) latestDue - 1 else latestDue
    }

    fun isDueThisMonth(dayOfMonth: Int, now: Calendar = Calendar.getInstance()): Boolean =
        latestDueMonth(dayOfMonth, now) == DateUtils.monthIndex(now)

    fun nextDate(lastGeneratedMonth: Int, dayOfMonth: Int): Long =
        occurrenceDate(lastGeneratedMonth + 1, dayOfMonth)

    private fun latestDueMonth(dayOfMonth: Int, now: Calendar): Int {
        val currentMonth = DateUtils.monthIndex(now)
        val dueDay = dayOfMonth.coerceAtMost(now.getActualMaximum(Calendar.DAY_OF_MONTH))
        return if (now.get(Calendar.DAY_OF_MONTH) >= dueDay) currentMonth else currentMonth - 1
    }

    private fun occurrenceDate(monthIndex: Int, dayOfMonth: Int): Long =
        DateUtils.dateInMonth(monthIndex / 12, monthIndex % 12, dayOfMonth)
}
