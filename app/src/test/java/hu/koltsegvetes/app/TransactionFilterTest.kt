package hu.koltsegvetes.app

import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.util.TransactionFilter
import hu.koltsegvetes.app.util.TransactionOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream

class TransactionFilterTest {

    private val categories = listOf(
        CategoryEntity(1, "Kaja", 0, TransactionType.EXPENSE),
        CategoryEntity(2, "Kávé", 0, TransactionType.EXPENSE),
        CategoryEntity(3, "Fizetés", 0, TransactionType.INCOME)
    )
    private val items = listOf(
        item(1, 5_000.0), item(1, 500.0), item(2, 1_000.0),
        item(3, 400_000.0, TransactionType.INCOME)
    )

    private fun item(category: Long, amount: Double, type: TransactionType = TransactionType.EXPENSE) =
        TransactionEntity(title = "x", amount = amount, type = type, categoryId = category)

    private fun TransactionFilter.amounts() = items.filter(::matches).map { it.amount }

    @Test
    fun emptyFilterKeepsEverything() {
        assertFalse(TransactionFilter().isActive)
        assertEquals(4, TransactionFilter().amounts().size)
    }

    @Test
    fun conditionsNarrowTogether() {
        assertEquals(listOf(400_000.0), TransactionFilter(type = TransactionType.INCOME).amounts())
        assertEquals(listOf(5_000.0, 500.0, 1_000.0), TransactionFilter(categoryIds = setOf(1, 2)).amounts())
        assertEquals(
            listOf(5_000.0, 1_000.0),
            TransactionFilter(categoryIds = setOf(1, 2), minAmount = 1_000.0).amounts()
        )
    }

    @Test
    fun amountLimitsAreInclusiveInAnyOrder() {
        assertEquals(listOf(5_000.0, 1_000.0), TransactionFilter(minAmount = 1_000.0, maxAmount = 5_000.0).amounts())
        assertEquals(listOf(5_000.0, 1_000.0), TransactionFilter(minAmount = 5_000.0, maxAmount = 1_000.0).amounts())
    }

    @Test
    fun typeChangeAndDeletionDropCategories() {
        val filter = TransactionFilter(categoryIds = setOf(1, 3))
        assertEquals(setOf(3L), filter.withType(TransactionType.INCOME, categories).categoryIds)
        assertEquals(setOf(1L, 3L), filter.withType(null, categories).categoryIds)
        assertEquals(setOf(1L), filter.withoutMissing(categories.take(2)).categoryIds)
        assertFalse(TransactionFilter(categoryIds = setOf(9)).withoutMissing(categories).isActive)
    }

    @Test
    fun togglingTwiceRestoresTheFilter() {
        assertEquals(TransactionFilter(), TransactionFilter().toggled(1).toggled(1))
    }

    @Test
    fun descriptionNamesEveryCondition() {
        assertEquals("Kaja, Kávé", TransactionFilter(categoryIds = setOf(1, 2)).describe(categories))
        assertEquals(
            "Kiadás, legnagyobb elöl",
            TransactionFilter(type = TransactionType.EXPENSE, order = TransactionOrder.LARGEST).describe(categories)
        )
        assertTrue(TransactionFilter(maxAmount = 500.0).describe(categories).startsWith("Legfeljebb 500"))
    }

    @Test
    fun survivesSavingTheScreenState() {
        val filter = TransactionFilter(TransactionType.EXPENSE, setOf(1, 2), 100.0, null, TransactionOrder.LARGEST)
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(filter.toggled(2)) }
        val restored = ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).readObject()
        assertEquals(filter.toggled(2), restored)
    }
}
