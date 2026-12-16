package hu.koltsegvetes.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class PeriodType { MONTH, WEEK, DAY, YEAR, ALL, RANGE }

/** Helyi idő szerinti időszak; a [start] beletartozik, az [end] már nem. */
data class Period(val type: PeriodType, val start: Long, val end: Long) {

    operator fun contains(millis: Long): Boolean = millis in start until end

    /** Az előző (-1) vagy következő (+1) ugyanilyen időszak. */
    fun shifted(delta: Int): Period {
        val calendar = Calendar.getInstance()
        return when (type) {
            PeriodType.ALL -> this
            PeriodType.RANGE -> {
                // Kerekítve, mert óraátállításkor egy nap 23 vagy 25 órás
                val days = ((end - start) / DAY_MILLIS.toDouble()).roundToInt()
                Period(type, calendar.plusDays(start, delta * days), calendar.plusDays(end, delta * days))
            }
            else -> {
                calendar.timeInMillis = start
                calendar.add(calendarField(type), delta)
                of(type, calendar.timeInMillis)
            }
        }
    }

    /**
     * Másik hosszúságú időszak ugyanott: a mai napot tartja meg, ha benne van, különben az
     * időszak elejét. Az épp kiválasztott típusra váltva a mostani időszakra ugrik.
     */
    fun switchedTo(newType: PeriodType, now: Long = System.currentTimeMillis()): Period =
        of(newType, if (newType == type || now in this) now else start)

    /** Új tétel alapdátuma: most, ha az időszakba esik, különben az időszak megfelelő napja. */
    fun defaultDate(now: Calendar = Calendar.getInstance()): Long {
        if (now.timeInMillis in this) return now.timeInMillis
        val first = Calendar.getInstance().apply { timeInMillis = start }
        val year = first.get(Calendar.YEAR)
        val month = first.get(Calendar.MONTH)
        return if (type == PeriodType.MONTH) {
            DateUtils.defaultDateFor(year, month, now)
        } else {
            DateUtils.dateInMonth(year, month, first.get(Calendar.DAY_OF_MONTH))
        }
    }

    /** A havi keretekhez tartozó hónap: a mostani, ha az időszakba esik, különben az első. */
    fun budgetMonth(now: Long = System.currentTimeMillis()): Period = when {
        type == PeriodType.MONTH -> this
        now in this -> of(PeriodType.MONTH, now)
        else -> of(PeriodType.MONTH, start)
    }

    fun label(): String {
        val lastDay = end - 1
        return when (type) {
            PeriodType.MONTH -> format("yyyy. MMMM", start)
            PeriodType.WEEK -> "${format("MMM d.", start)} – ${format("MMM d.", lastDay)}"
            PeriodType.DAY -> format("yyyy. MMMM d.", start)
            PeriodType.YEAR -> format("yyyy", start)
            PeriodType.ALL -> "Mindig"
            PeriodType.RANGE -> "${format("yyyy.MM.dd.", start)} – ${format("yyyy.MM.dd.", lastDay)}"
        }
    }

    companion object {
        private const val DAY_MILLIS = 86_400_000L

        /** A [millis] időpontot tartalmazó időszak. A hét hétfőn kezdődik. */
        fun of(type: PeriodType, millis: Long): Period {
            require(type != PeriodType.RANGE) { "Egyedi időszakhoz a range() való." }
            if (type == PeriodType.ALL) return Period(type, Long.MIN_VALUE, Long.MAX_VALUE)
            val calendar = Calendar.getInstance().apply {
                timeInMillis = millis
                toMidnight()
                when (type) {
                    PeriodType.YEAR -> set(Calendar.DAY_OF_YEAR, 1)
                    PeriodType.MONTH -> set(Calendar.DAY_OF_MONTH, 1)
                    PeriodType.WEEK -> {
                        val daysSinceMonday = (get(Calendar.DAY_OF_WEEK) + 5) % 7
                        add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
                    }
                    else -> Unit
                }
            }
            val start = calendar.timeInMillis
            calendar.add(calendarField(type), 1)
            return Period(type, start, calendar.timeInMillis)
        }

        /** Egyedi időszak; mindkét megadott nap beletartozik. */
        fun range(firstDay: Long, lastDay: Long): Period = Period(
            PeriodType.RANGE,
            of(PeriodType.DAY, minOf(firstDay, lastDay)).start,
            of(PeriodType.DAY, maxOf(firstDay, lastDay)).end
        )

        private fun calendarField(type: PeriodType): Int = when (type) {
            PeriodType.YEAR -> Calendar.YEAR
            PeriodType.MONTH -> Calendar.MONTH
            PeriodType.WEEK -> Calendar.WEEK_OF_YEAR
            else -> Calendar.DAY_OF_MONTH
        }

        private fun Calendar.toMidnight() {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        private fun Calendar.plusDays(millis: Long, days: Int): Long {
            timeInMillis = millis
            add(Calendar.DAY_OF_MONTH, days)
            return timeInMillis
        }

        private fun format(pattern: String, millis: Long): String =
            SimpleDateFormat(pattern, Locale("hu", "HU")).format(Date(millis))
    }
}
