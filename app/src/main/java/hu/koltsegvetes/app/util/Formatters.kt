package hu.koltsegvetes.app.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val hungarian = Locale("hu", "HU")

fun formatCurrency(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(hungarian)
    format.maximumFractionDigits = 0
    return format.format(amount)
}

/** Pozitív összegnél is kiírja az előjelet. */
fun formatSigned(amount: Double): String =
    if (amount > 0) "+${formatCurrency(amount)}" else formatCurrency(amount)

fun formatDate(timestamp: Long): String = format("yyyy.MM.dd.", timestamp)

fun formatShortDate(timestamp: Long): String = format("MMM d.", timestamp)

fun formatDayNumber(timestamp: Long): String = format("d", timestamp)

fun formatMonth(timestamp: Long): String = format("yyyy. MMMM", timestamp)

fun formatWeekday(timestamp: Long): String =
    format("EEEE", timestamp).replaceFirstChar { it.titlecase(hungarian) }

/** Ma, tegnap vagy holnap; más napnál null. */
fun relativeDay(timestamp: Long, now: Long = System.currentTimeMillis()): String? {
    val today = Period.of(PeriodType.DAY, now)
    return when (timestamp) {
        in today -> "ma"
        in today.shifted(-1) -> "tegnap"
        in today.shifted(1) -> "holnap"
        else -> null
    }
}

private fun format(pattern: String, timestamp: Long): String =
    SimpleDateFormat(pattern, hungarian).format(Date(timestamp))
