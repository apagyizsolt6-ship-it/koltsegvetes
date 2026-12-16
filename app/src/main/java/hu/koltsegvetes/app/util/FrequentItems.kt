package hu.koltsegvetes.app.util

import hu.koltsegvetes.app.data.local.RecurringTransactionEntity
import hu.koltsegvetes.app.data.local.TransactionEntity

/** Többször előfordult, azonos tétel. A [template] a legutóbbi példánya. */
data class FrequentItem(val template: TransactionEntity, val count: Int) {
    /** A megjegyzés a beszédesebb, mert a tétel neve általában csak a kategóriáé. */
    val label: String
        get() = template.note ?: template.title
}

private const val WINDOW_MILLIS = 90L * 86_400_000

/**
 * Az elmúlt 90 napban legalább kétszer felvett tételek, a leggyakoribbal kezdve. Az
 * ismétlődő szabályok tételei kimaradnak, mert azokat az app magától rögzíti.
 */
fun frequentItems(
    transactions: List<TransactionEntity>,
    recurring: List<RecurringTransactionEntity>,
    now: Long
): List<FrequentItem> {
    val automatic = recurring.map { Triple(it.categoryId, it.title, it.amount) }.toSet()
    return transactions
        .filter { it.date in now - WINDOW_MILLIS..now + WINDOW_MILLIS }
        .filterNot { Triple(it.categoryId, it.title, it.amount) in automatic }
        .groupBy { listOf(it.categoryId, it.title.lowercase(), it.note?.lowercase(), it.amount) }
        .values
        .filter { it.size >= 2 }
        .map { same -> FrequentItem(same.maxBy { it.date }, same.size) }
        .sortedWith(compareByDescending<FrequentItem> { it.count }.thenByDescending { it.template.date })
}
