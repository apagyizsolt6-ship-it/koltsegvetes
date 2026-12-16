package hu.koltsegvetes.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import hu.koltsegvetes.app.data.backup.CsvBackupManager
import hu.koltsegvetes.app.data.local.BudgetDatabase
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import hu.koltsegvetes.app.data.repository.BudgetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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

data class YearMonthKey(
    val year: Int,
    val month: Int // 0..11 (Calendar.MONTH)
)

data class BudgetUiState(
    val selectedYear: Int = 0,
    val selectedMonth: Int = 0,
    val monthLabel: String = "",
    val totalBalance: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val categoryBudgets: List<CategoryBudgetProgress> = emptyList(),
    val transactions: List<TransactionWithCategory> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val statusMessage: String? = null
)

class BudgetViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: BudgetRepository
    private val csvBackupManager = CsvBackupManager(application)

    private val initialCalendar = Calendar.getInstance()
    private val selectedYearMonth = MutableStateFlow(
        YearMonthKey(
            year = initialCalendar.get(Calendar.YEAR),
            month = initialCalendar.get(Calendar.MONTH)
        )
    )
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    init {
        val db = BudgetDatabase.getDatabase(application)
        repository = BudgetRepository(db.transactionDao(), db.categoryDao())
    }

    val uiState: StateFlow<BudgetUiState> = combine(
        repository.allTransactions,
        repository.allCategories,
        selectedYearMonth,
        statusMessageFlow
    ) { transactions, categories, yearMonth, statusMessage ->
        val allIncome = transactions
            .filter { it.transaction.type == TransactionType.INCOME }
            .sumOf { it.transaction.amount }
        val allExpense = transactions
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amount }

        val (monthStart, monthEnd) = monthRangeMillis(yearMonth.year, yearMonth.month)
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
            selectedYear = yearMonth.year,
            selectedMonth = yearMonth.month,
            monthLabel = formatYearMonthLabel(yearMonth.year, yearMonth.month),
            totalBalance = allIncome - allExpense,
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            categoryBudgets = categoryBudgets,
            transactions = monthlyTransactions,
            categories = categories,
            statusMessage = statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BudgetUiState(
            selectedYear = initialCalendar.get(Calendar.YEAR),
            selectedMonth = initialCalendar.get(Calendar.MONTH),
            monthLabel = formatYearMonthLabel(
                initialCalendar.get(Calendar.YEAR),
                initialCalendar.get(Calendar.MONTH)
            )
        )
    )

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    fun addCustomCategory(
        name: String,
        colorHex: Long,
        type: TransactionType,
        monthlyLimit: Double?
    ) {
        viewModelScope.launch {
            val created = repository.createCustomCategory(
                name = name,
                colorHex = colorHex,
                type = type,
                monthlyLimit = monthlyLimit
            )
            statusMessageFlow.value = if (created) {
                "Új kategória létrehozva: ${name.trim()}"
            } else {
                "Már létezik ilyen nevű és típusú kategória."
            }
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val allStored = repository.allTransactions.first()
            csvBackupManager.exportTransactionsToUri(uri, allStored)
                .onSuccess { count ->
                    statusMessageFlow.value = "CSV export sikeres ($count tétel mentve)."
                }
                .onFailure { error ->
                    statusMessageFlow.value = "Export hiba: ${error.message ?: "ismeretlen hiba"}"
                }
        }
    }

    fun importCsv(uri: Uri) {
        viewModelScope.launch {
            csvBackupManager.parseTransactionsFromUri(uri)
                .onSuccess { parseResult ->
                    val inserted = repository.importTransactions(parseResult.rows)
                    statusMessageFlow.value = if (parseResult.skippedCount > 0) {
                        "CSV import kész: $inserted tétel betöltve, ${parseResult.skippedCount} sor kihagyva."
                    } else {
                        "CSV import sikeres: $inserted tétel betöltve."
                    }
                }
                .onFailure { error ->
                    statusMessageFlow.value = "Import hiba: ${error.message ?: "ismeretlen hiba"}"
                }
        }
    }

    fun previousMonth() {
        val current = selectedYearMonth.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, current.year)
            set(Calendar.MONTH, current.month)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        selectedYearMonth.value = YearMonthKey(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH)
        )
    }

    fun nextMonth() {
        val current = selectedYearMonth.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, current.year)
            set(Calendar.MONTH, current.month)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
        }
        selectedYearMonth.value = YearMonthKey(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH)
        )
    }

    fun jumpToCurrentMonth() {
        val now = Calendar.getInstance()
        selectedYearMonth.value = YearMonthKey(
            year = now.get(Calendar.YEAR),
            month = now.get(Calendar.MONTH)
        )
    }

    fun addTransaction(
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: Long,
        note: String?
    ) {
        val selected = selectedYearMonth.value
        val now = Calendar.getInstance()
        val isCurrentMonth = selected.year == now.get(Calendar.YEAR) &&
            selected.month == now.get(Calendar.MONTH)

        val timestamp = if (isCurrentMonth) {
            System.currentTimeMillis()
        } else {
            Calendar.getInstance().apply {
                set(Calendar.YEAR, selected.year)
                set(Calendar.MONTH, selected.month)
                val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                set(Calendar.DAY_OF_MONTH, now.get(Calendar.DAY_OF_MONTH).coerceAtMost(maxDay))
                set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
                set(Calendar.MINUTE, now.get(Calendar.MINUTE))
                set(Calendar.SECOND, now.get(Calendar.SECOND))
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        viewModelScope.launch {
            repository.addTransaction(
                TransactionEntity(
                    title = title,
                    amount = amount,
                    type = type,
                    categoryId = categoryId,
                    date = timestamp,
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

    private fun monthRangeMillis(year: Int, month: Int): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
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

    private fun formatYearMonthLabel(year: Int, month: Int): String {
        val monthNamesHu = arrayOf(
            "január", "február", "március", "április", "május", "június",
            "július", "augusztus", "szeptember", "október", "november", "december"
        )
        val safeName = monthNamesHu.getOrElse(month) { "${month + 1}." }
        return "$year. $safeName"
    }
}
