package hu.koltsegvetes.app

import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.util.categoryShares
import hu.koltsegvetes.app.util.formatPercent
import org.junit.Assert.assertEquals
import org.junit.Test

class CategorySharesTest {

    private fun category(id: Long, type: TransactionType, limit: Double? = null) =
        CategoryEntity(id, "K$id", 0xFF000000, type, limit)

    private fun expense(categoryId: Long, amount: Double) =
        TransactionEntity(title = "x", amount = amount, type = TransactionType.EXPENSE, categoryId = categoryId)

    @Test
    fun sumsSortsAndKeepsEmptyCategories() {
        val categories = listOf(
            category(1, TransactionType.EXPENSE),
            category(2, TransactionType.EXPENSE, limit = 250.0),
            category(3, TransactionType.EXPENSE),
            category(4, TransactionType.INCOME)
        )
        val shares = categoryShares(
            categories,
            listOf(expense(1, 100.0), expense(2, 200.0), expense(2, 100.0)),
            TransactionType.EXPENSE
        )
        assertEquals(listOf(2L, 1L, 3L), shares.map { it.category.id })
        assertEquals(listOf(0.75f, 0.25f, 0f), shares.map { it.fraction })
        assertEquals(listOf(true, false, false), shares.map { it.isOverLimit })
    }

    @Test
    fun emptyMonthHasZeroShares() {
        val shares = categoryShares(listOf(category(1, TransactionType.EXPENSE)), emptyList(), TransactionType.EXPENSE)
        assertEquals(0f, shares.single().fraction)
    }

    @Test
    fun percentLabels() {
        assertEquals("0%", formatPercent(0f))
        assertEquals("<1%", formatPercent(0.004f))
        assertEquals("33%", formatPercent(0.325f))
    }
}
