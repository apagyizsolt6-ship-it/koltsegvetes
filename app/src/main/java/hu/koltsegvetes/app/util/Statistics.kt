package hu.koltsegvetes.app.util

import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class MonthTotal(val month: Period, val amount: Double)

/** Az [lastMonth] hónappal végződő [count] hónap összegei, időrendben. */
fun monthlyTotals(
    transactions: List<TransactionEntity>,
    type: TransactionType,
    lastMonth: Period,
    count: Int = 6
): List<MonthTotal> =
    (count - 1 downTo 0).map { monthsBack ->
        val month = lastMonth.shifted(-monthsBack)
        MonthTotal(month, transactions.filter { it.type == type && it.date in month }.sumOf { it.amount })
    }

/** A kiadás negatív, a bevétel pozitív. */
fun balanceOf(transactions: List<TransactionEntity>): Double =
    transactions.sumOf { if (it.type == TransactionType.INCOME) it.amount else -it.amount }

/** Hány napra osszuk el az időszak összegét: a még el nem telt napok nem számítanak. */
fun elapsedDays(period: Period, firstTransaction: Long?, now: Long): Int {
    val today = Period.of(PeriodType.DAY, now)
    val start = if (period.type == PeriodType.ALL) {
        Period.of(PeriodType.DAY, firstTransaction ?: now).start
    } else {
        period.start
    }
    val end = if (now in period) today.end else period.end
    return ((end - start) / 86_400_000.0).roundToInt().coerceAtLeast(1)
}

/** Hány nap van még a hónapból a maival együtt; lezárt vagy jövőbeli hónapnál null. */
fun remainingDays(month: Period, now: Long): Int? {
    if (now !in month) return null
    val today = Period.of(PeriodType.DAY, now)
    return ((month.end - today.start) / 86_400_000.0).roundToInt().coerceAtLeast(1)
}

/** Szűk helyre: 950, 56 e, 461 e, 1,2 M. */
fun formatCompact(amount: Double): String = when {
    amount < 1_000 -> amount.roundToLong().toString()
    amount < 999_500 -> "${(amount / 1_000).roundToLong()} e"
    else -> String.format(Locale("hu", "HU"), "%.1f M", amount / 1_000_000)
}

fun monthNumber(period: Period): Int =
    Calendar.getInstance().apply { timeInMillis = period.start }.get(Calendar.MONTH)

/** Kis- és nagybetűtől, valamint ékezettől független keresés. */
fun matchesSearch(query: String, vararg fields: String?): Boolean {
    val needle = query.trim().simplified()
    return needle.isEmpty() || fields.any { it != null && needle in it.simplified() }
}

private val accents = Regex("\\p{Mn}+")

/** Kisbetűs, ékezet nélküli alak az összehasonlításhoz. */
internal fun String.simplified(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(accents, "").lowercase(Locale.ROOT)
