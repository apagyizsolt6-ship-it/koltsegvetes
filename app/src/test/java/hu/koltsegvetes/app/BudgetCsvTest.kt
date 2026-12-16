package hu.koltsegvetes.app

import hu.koltsegvetes.app.data.backup.BudgetCsv
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.RecurringTransactionEntity
import hu.koltsegvetes.app.data.local.RecurringWithCategory
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BudgetCsvTest {

    private val food = CategoryEntity(1, "Élelmiszer, ital", 0xFF4CAF50, TransactionType.EXPENSE, 120000.0, "cart")
    private val salary = CategoryEntity(2, "Fizetés", 0xFF009688, TransactionType.INCOME)

    @Test
    fun roundTripKeepsEverything() {
        val transaction = TransactionEntity(
            id = 1,
            title = "Nagy \"akciós\" bevásárlás",
            amount = 12500000.5,
            type = TransactionType.EXPENSE,
            categoryId = 1,
            date = 1_781_000_000_000,
            note = "első sor\nmásodik, sor"
        )
        val rule = RecurringTransactionEntity(
            id = 1,
            title = "Havi bér",
            amount = 450000.0,
            type = TransactionType.INCOME,
            categoryId = 2,
            dayOfMonth = 10,
            isActive = false,
            lastGeneratedMonth = 24323
        )
        val csv = BudgetCsv.encode(
            listOf(TransactionWithCategory(transaction, food)),
            listOf(food, salary),
            listOf(RecurringWithCategory(rule, salary))
        )

        val parsed = BudgetCsv.decode("\uFEFF$csv")

        assertEquals(0, parsed.skippedCount)
        with(parsed.transactions.single()) {
            assertEquals(transaction.title, title)
            assertEquals(transaction.amount, amount, 0.0)
            assertEquals(transaction.date, date)
            assertEquals(transaction.note, note)
            assertEquals(food.name, categoryName)
        }
        assertEquals(listOf(120000.0, null), parsed.categories.map { it.monthlyLimit })
        assertEquals(listOf(food.colorHex, salary.colorHex), parsed.categories.map { it.colorHex })
        assertEquals(listOf("cart", null), parsed.categories.map { it.iconKey })
        with(parsed.recurring.single()) {
            assertEquals(10, dayOfMonth)
            assertEquals(false, isActive)
            assertEquals(24323, lastGeneratedMonth)
        }
    }

    @Test
    fun readsVersion1BackupAndCountsBadRows() {
        val parsed = BudgetCsv.decode(
            "\uFEFFid,date,type,category,title,amount,note\r\n" +
                "1,1781000000000,EXPENSE,Élelmiszer,Tej,450.0,\r\n" +
                "\r\n" +
                "2,nem dátum,EXPENSE,Élelmiszer,Kenyér,900.0,\r\n" +
                "3,1781000000000,EXPENSE,Élelmiszer,Vaj,-5,\r\n" +
                "4,1781000000000\r\n"
        )
        assertEquals("Tej", parsed.transactions.single().title)
        assertNull(parsed.transactions.single().note)
        assertEquals(3, parsed.skippedCount)
    }
}
