package hu.koltsegvetes.app.data.repository

import hu.koltsegvetes.app.data.local.CategoryDao
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionDao
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import kotlinx.coroutines.flow.Flow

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

    suspend fun addCategory(category: CategoryEntity) {
        categoryDao.insert(category)
    }

    suspend fun updateCategoryLimit(categoryId: Long, monthlyLimit: Double?) {
        categoryDao.updateMonthlyLimit(categoryId, monthlyLimit)
    }
}
