package hu.koltsegvetes.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import hu.koltsegvetes.app.data.local.BudgetDatabase
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import hu.koltsegvetes.app.data.repository.BudgetRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class CategoryBudgetProgress(
    val category: CategoryEntity,
    val spentThisMonth: Double,
    val monthlyLimit: Double?
) {
    val progressFraction: Float
        get() {
            val limit = monthlyLimit ?: return 0f
            if (limit <= 0.0) return 0f
            return (spentThisMonth / limit).toFloat().coerceAtLeast(0f)
        }

    val isOverLimit: Boolean
        get() {
            val limit = monthlyLimit ?: return false
            return spentThisMonth > limit
        }
}

data class BudgetUiState(
    val totalBalance: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val categoryBudgets: List<CategoryBudgetProgress> = emptyList(),
    val transactions: List<TransactionWithCategory> = emptyList(),
    val categories: List<CategoryEntity> = emptyList()
)

class BudgetViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: BudgetRepository

    init {
        val db = BudgetDatabase.getDatabase(application)
        repository = BudgetRepository(db.transactionDao(), db.categoryDao())
    }

    val uiState: StateFlow<BudgetUiState> = combine(
        repository.allTransactions,
        repository.allCategories
    ) { transactions, categories ->
        val allIncome = transactions
            .filter { it.transaction.type == TransactionType.INCOME }
            .sumOf { it.transaction.amount }
        val allExpense = transactions
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amount }

        val (monthStart, monthEnd) = currentMonthRangeMillis()
        val monthlyTransactions = transactions.filter {
            it.transaction.date in monthStart until monthEnd
        }

        val monthlyIncome = monthlyTransactions
            .filter { it.transaction.type == TransactionType.INCOME }
            .sumOf { it.transaction.amount }
        val monthlyExpense = monthlyTransactions
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amount }

        val expenseByCategoryId = monthlyTransactions
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .groupBy { it.transaction.categoryId }
            .mapValues { (_, items) -> items.sumOf { it.transaction.amount } }

        val categoryBudgets = categories
            .filter { it.type == TransactionType.EXPENSE }
            .map { category ->
                CategoryBudgetProgress(
                    category = category,
                    spentThisMonth = expenseByCategoryId[category.id] ?: 0.0,
                    monthlyLimit = category.monthlyLimit
                )
            }
            .sortedByDescending { it.spentThisMonth }

        BudgetUiState(
            totalBalance = allIncome - allExpense,
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            categoryBudgets = categoryBudgets,
            transactions = transactions,
            categories = categories
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BudgetUiState()
    )

    fun addTransaction(
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: Long,
        note: String?
    ) {
        viewModelScope.launch {
            repository.addTransaction(
                TransactionEntity(
                    title = title,
                    amount = amount,
                    type = type,
                    categoryId = categoryId,
                    note = note?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun updateCategoryLimit(categoryId: Long, monthlyLimit: Double?) {
        viewModelScope.launch {
            repository.updateCategoryLimit(categoryId, monthlyLimit)
        }
    }

    private fun currentMonthRangeMillis(): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }
}
