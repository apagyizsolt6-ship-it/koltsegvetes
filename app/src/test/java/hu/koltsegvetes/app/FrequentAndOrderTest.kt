package hu.koltsegvetes.app

import hu.koltsegvetes.app.data.backup.BackupFiles
import hu.koltsegvetes.app.data.local.RecurringTransactionEntity
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.util.draggedSteps
import hu.koltsegvetes.app.util.frequentItems
import hu.koltsegvetes.app.util.moved
import org.junit.Assert.assertEquals
import org.junit.Test

class FrequentAndOrderTest {

    private val day = 86_400_000L
    private val now = 1_000 * day

    private fun item(title: String, amount: Double, daysAgo: Int, note: String? = null) =
        TransactionEntity(
            title = title,
            amount = amount,
            type = TransactionType.EXPENSE,
            categoryId = 1,
            date = now - daysAgo * day,
            note = note
        )

    @Test
    fun repeatedItemsComeMostFrequentFirst() {
        val items = frequentItems(
            listOf(
                item("Kenyér", 900.0, 1), item("Kenyér", 900.0, 4), item("kenyér", 900.0, 9),
                item("Kaja", 450.0, 2, "tej"), item("Kaja", 450.0, 3, "Tej"),
                item("Kaja", 450.0, 2, "sajt"),
                item("Kávé", 700.0, 5),
                item("Üdítő", 500.0, 120), item("Üdítő", 500.0, 130)
            ),
            emptyList(),
            now
        )
        assertEquals(listOf("Kenyér", "tej"), items.map { it.label })
        assertEquals(listOf(3, 2), items.map { it.count })
        assertEquals(now - day, items.first().template.date)
    }

    @Test
    fun automaticItemsAreNotOffered() {
        val rule = RecurringTransactionEntity(
            title = "Villany",
            amount = 15000.0,
            type = TransactionType.EXPENSE,
            categoryId = 1,
            dayOfMonth = 5,
            lastGeneratedMonth = 0
        )
        val items = listOf(item("Villany", 15000.0, 1), item("Villany", 15000.0, 31))
        assertEquals(0, frequentItems(items, listOf(rule), now).size)
    }

    @Test
    fun movingKeepsTheOthersInOrder() {
        val list = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), list.moved(0, 2))
        assertEquals(listOf("d", "a", "b", "c"), list.moved(3, 0))
        assertEquals(list, list.moved(0, 4))
        assertEquals(listOf(0, 1, -2), listOf(20f, 60f, -190f).map { draggedSteps(it, 100f) })
    }

    @Test
    fun onlyOwnOldBackupsAreRemoved() {
        val own = (10..19).map { "koltsegvetes_auto_2026-12-$it.csv" }
        val other = listOf("koltsegvetes_2026-01-01.csv", "koltsegvetes_auto_2020-01-01.csv.txt", "fotó.jpg")
        assertEquals(setOf(own[0], own[1]), BackupFiles.outdated((own + other).shuffled()))
    }
}
