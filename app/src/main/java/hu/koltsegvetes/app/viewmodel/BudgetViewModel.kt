package hu.koltsegvetes.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import hu.koltsegvetes.app.data.backup.CsvBackupManager
import hu.koltsegvetes.app.data.local.BudgetDatabase
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.RecurringTransactionEntity
import hu.koltsegvetes.app.data.local.RecurringWithCategory
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import hu.koltsegvetes.app.data.repository.BudgetRepository
import hu.koltsegvetes.app.data.repository.CategoryDeleteResult
import hu.koltsegvetes.app.util.DateUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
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

data class YearMonthKey(
    val year: Int,
    val month: Int // 0..11 (Calendar.MONTH)
)

data class StatusMessage(
    val id: Long,
    val text: String,
    /** Ha nem null, az üzenet mellett vissza lehet vonni ennek a tételnek a törlését. */
    val undoTransaction: TransactionEntity? = null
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
    val recurring: List<RecurringWithCategory> = emptyList(),
    /** Kategóriánként a hozzá tartozó tételek és ismétlődő szabályok száma. */
    val categoryUsage: Map<Long, Int> = emptyMap(),
    val statusMessage: StatusMessage? = null
)

class BudgetViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BudgetRepository(BudgetDatabase.getDatabase(application))
    private val csvBackupManager = CsvBackupManager(application)

    private val initialCalendar = Calendar.getInstance()
    private val selectedYearMonth = MutableStateFlow(
        YearMonthKey(
            year = initialCalendar.get(Calendar.YEAR),
            month = initialCalendar.get(Calendar.MONTH)
        )
    )
    private val statusMessageFlow = MutableStateFlow<StatusMessage?>(null)
    private var nextMessageId = 0L

    val uiState: StateFlow<BudgetUiState> = combine(
        repository.allTransactions,
        repository.allCategories,
        repository.allRecurring,
        selectedYearMonth,
        statusMessageFlow
    ) { transactions, categories, recurring, yearMonth, statusMessage ->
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

        val categoryUsage = (
            transactions.map { it.transaction.categoryId } +
                recurring.map { it.recurring.categoryId }
            ).groupingBy { it }.eachCount()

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
            recurring = recurring,
            categoryUsage = categoryUsage,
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

    fun clearStatusMessage(id: Long) {
        if (statusMessageFlow.value?.id == id) statusMessageFlow.value = null
    }

    private fun showMessage(text: String, undoTransaction: TransactionEntity? = null) {
        statusMessageFlow.value = StatusMessage(nextMessageId++, text, undoTransaction)
    }

    /** Adatbázis- vagy fájlhiba esetén üzenetet mutat, az app nem áll le. */
    private fun launchSafely(errorPrefix: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage("$errorPrefix: ${e.message ?: "ismeretlen hiba"}")
            }
        }
    }

    fun addCustomCategory(
        name: String,
        colorHex: Long,
        type: TransactionType,
        monthlyLimit: Double?
    ) = launchSafely("A kategória mentése nem sikerült") {
        val created = repository.createCategory(name, colorHex, type, monthlyLimit)
        showMessage(
            if (created) "Új kategória létrehozva: ${name.trim()}" else DUPLICATE_CATEGORY_MESSAGE
        )
    }

    fun updateCategory(
        category: CategoryEntity,
        name: String,
        colorHex: Long,
        monthlyLimit: Double?
    ) = launchSafely("A kategória mentése nem sikerült") {
        val updated = repository.updateCategory(category, name, colorHex, monthlyLimit)
        showMessage(if (updated) "Kategória módosítva: ${name.trim()}" else DUPLICATE_CATEGORY_MESSAGE)
    }

    fun deleteCategory(category: CategoryEntity, moveToId: Long?) =
        launchSafely("A kategória törlése nem sikerült") {
            showMessage(
                when (repository.deleteCategory(category, moveToId)) {
                    CategoryDeleteResult.DELETED -> "Kategória törölve: ${category.name}"
                    CategoryDeleteResult.NEEDS_TARGET ->
                        "A kategóriához tételek tartoznak, válassz hozzájuk másik kategóriát."
                }
            )
        }

    fun exportCsv(uri: Uri) = launchSafely("Export hiba") {
        val (csv, count) = repository.exportCsv()
        csvBackupManager.write(uri, csv)
        showMessage("CSV export sikeres ($count tétel mentve).")
    }

    fun importCsv(uri: Uri) = launchSafely("Import hiba") {
        val backup = csvBackupManager.read(uri)
        val summary = repository.importBackup(backup)
        val generated = repository.processDueRecurring()
        val details = buildList {
            add("${summary.inserted} tétel betöltve")
            if (summary.recurringInserted > 0) add("${summary.recurringInserted} ismétlődő szabály betöltve")
            if (generated > 0) add("$generated esedékes tétel rögzítve")
            if (summary.duplicates > 0) add("${summary.duplicates} már megvolt")
            if (backup.skippedCount > 0) add("${backup.skippedCount} hibás sor kihagyva")
        }
        showMessage("CSV import kész: ${details.joinToString(", ")}.")
    }

    /** Megnyitáskor és visszatéréskor fut; a kimaradt hónapokat is pótolja. */
    fun processRecurring() = launchSafely("Az ismétlődő tételek rögzítése nem sikerült") {
        val created = repository.processDueRecurring()
        if (created > 0) showMessage("$created ismétlődő tétel automatikusan rögzítve.")
    }

    fun saveRecurring(rule: RecurringTransactionEntity, includeCurrentMonth: Boolean) =
        launchSafely("Az ismétlődő tétel mentése nem sikerült") {
            repository.saveRecurring(rule, includeCurrentMonth)
            val created = repository.processDueRecurring()
            showMessage(
                if (created > 0) "Elmentve, az e havi tétel rögzítve." else "Ismétlődő tétel elmentve."
            )
        }

    fun setRecurringActive(id: Long, isActive: Boolean) =
        launchSafely("A módosítás nem sikerült") {
            repository.setRecurringActive(id, isActive)
        }

    fun deleteRecurring(rule: RecurringTransactionEntity) =
        launchSafely("A törlés nem sikerült") {
            repository.deleteRecurring(rule)
            showMessage("Ismétlődő tétel törölve: ${rule.title}")
        }

    fun previousMonth() = shiftMonth(-1)

    fun nextMonth() = shiftMonth(1)

    private fun shiftMonth(delta: Int) {
        val current = selectedYearMonth.value
        val index = DateUtils.monthIndex(current.year, current.month) + delta
        selectedYearMonth.value = YearMonthKey(year = index / 12, month = index % 12)
    }

    fun jumpToCurrentMonth() {
        val now = Calendar.getInstance()
        selectedYearMonth.value = YearMonthKey(
            year = now.get(Calendar.YEAR),
            month = now.get(Calendar.MONTH)
        )
    }

    /** Új tétel (id = 0) vagy meglévő módosítása; utána a tétel hónapjára vált. */
    fun saveTransaction(transaction: TransactionEntity) =
        launchSafely("A tétel mentése nem sikerült") {
            if (transaction.id == 0L) {
                repository.addTransaction(transaction)
            } else {
                repository.updateTransaction(transaction)
            }
            val date = Calendar.getInstance().apply { timeInMillis = transaction.date }
            selectedYearMonth.value = YearMonthKey(
                year = date.get(Calendar.YEAR),
                month = date.get(Calendar.MONTH)
            )
        }

    fun deleteTransaction(transaction: TransactionEntity) =
        launchSafely("A törlés nem sikerült") {
            repository.deleteTransaction(transaction)
            showMessage("Tétel törölve: ${transaction.title}", undoTransaction = transaction)
        }

    fun undoDelete(transaction: TransactionEntity) =
        launchSafely("A visszavonás nem sikerült") {
            repository.addTransaction(transaction)
        }

    fun updateCategoryLimit(categoryId: Long, monthlyLimit: Double?) =
        launchSafely("A keret mentése nem sikerült") {
            repository.updateCategoryLimit(categoryId, monthlyLimit)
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

    private companion object {
        const val DUPLICATE_CATEGORY_MESSAGE = "Már létezik ilyen nevű és típusú kategória."
    }
}
