package hu.koltsegvetes.app.util

import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import kotlin.math.roundToInt

/** Egy kategória összege és aránya a hónap azonos típusú tételeiből. */
data class CategoryShare(
    val category: CategoryEntity,
    val amount: Double,
    /** 0..1 */
    val fraction: Float
) {
    val isOverLimit: Boolean
        get() = category.monthlyLimit != null && amount > category.monthlyLimit
}

/** Összeg szerint csökkenő sorrend; az azonos összegűek megtartják a [categories] sorrendjét. */
fun categoryShares(
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity>,
    type: TransactionType
): List<CategoryShare> {
    val amounts = transactions
        .filter { it.type == type }
        .groupBy { it.categoryId }
        .mapValues { (_, items) -> items.sumOf { it.amount } }
    val total = amounts.values.sum()
    return categories
        .filter { it.type == type }
        .map { category ->
            val amount = amounts[category.id] ?: 0.0
            CategoryShare(category, amount, if (total > 0) (amount / total).toFloat() else 0f)
        }
        .sortedByDescending { it.amount }
}

fun formatPercent(fraction: Float): String = when {
    fraction <= 0f -> "0%"
    fraction < 0.01f -> "<1%"
    else -> "${(fraction * 100).roundToInt()}%"
}
