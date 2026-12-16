package hu.koltsegvetes.app.data.repository

import hu.koltsegvetes.app.data.backup.ImportedTransactionRow
import hu.koltsegvetes.app.data.local.CategoryDao
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionDao
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class BudgetRepository(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao
) {
    val allTransactions: Flow<List<TransactionWithCategory>> =
        transactionDao.getAllTransactionsWithCategory()

    val allCategories: Flow<List<CategoryEntity>> =
        categoryDao.getAllCategories()

    suspend fun addTransaction(transaction: TransactionEntity) {
        transactionDao.insert(transaction)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.delete(transaction)
    }

    suspend fun createCustomCategory(
        name: String,
        colorHex: Long,
        type: TransactionType,
        monthlyLimit: Double?
    ): Boolean {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return false

        val existing = categoryDao.getAllCategories().first()
        val alreadyExists = existing.any {
            it.name.equals(trimmedName, ignoreCase = true) && it.type == type
        }
        if (alreadyExists) return false

        categoryDao.insert(
            CategoryEntity(
                name = trimmedName,
                colorHex = colorHex,
                type = type,
                monthlyLimit = if (type == TransactionType.EXPENSE) monthlyLimit else null
            )
        )
        return true
    }

    suspend fun updateCategoryLimit(categoryId: Long, monthlyLimit: Double?) {
        categoryDao.updateMonthlyLimit(categoryId, monthlyLimit)
    }

    suspend fun importTransactions(rows: List<ImportedTransactionRow>): Int {
        if (rows.isEmpty()) return 0

        val existingCategories = categoryDao.getAllCategories().first().toMutableList()
        val palette = listOf(
            0xFF4CAF50L, 0xFF2196F3L, 0xFFFF9800L, 0xFF9C27B0L,
            0xFFF44336L, 0xFF607D8BL, 0xFF009688L, 0xFF8BC34AL
        )
        var colorIndex = existingCategories.size

        var insertedCount = 0
        for (row in rows) {
            val matchedCategory = existingCategories.firstOrNull {
                it.name.equals(row.categoryName, ignoreCase = true) && it.type == row.type
            }

            val categoryId = if (matchedCategory != null) {
                matchedCategory.id
            } else {
                val newCategory = CategoryEntity(
                    name = row.categoryName,
                    colorHex = palette[colorIndex % palette.size],
                    type = row.type,
                    monthlyLimit = null
                )
                colorIndex++
                val newId = categoryDao.insert(newCategory)
                existingCategories.add(newCategory.copy(id = newId))
                newId
            }

            transactionDao.insert(
                TransactionEntity(
                    title = row.title,
                    amount = row.amount,
                    type = row.type,
                    categoryId = categoryId,
                    date = row.date,
                    note = row.note
                )
            )
            insertedCount++
        }
        return insertedCount
    }
}
