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
import hu.koltsegvetes.app.util.CategoryShare
import hu.koltsegvetes.app.util.FrequentItem
import hu.koltsegvetes.app.util.MonthTotal
import hu.koltsegvetes.app.util.Period
import hu.koltsegvetes.app.util.PeriodType
import hu.koltsegvetes.app.util.balanceOf
import hu.koltsegvetes.app.util.categoryShares
import hu.koltsegvetes.app.util.elapsedDays
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.frequentItems
import hu.koltsegvetes.app.util.monthlyTotals
import hu.koltsegvetes.app.util.remainingDays
import hu.koltsegvetes.app.util.simplified
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale

sealed interface UndoAction {
    val transaction: TransactionEntity

    data class RestoreDeleted(override val transaction: TransactionEntity) : UndoAction
    data class RemoveAdded(override val transaction: TransactionEntity) : UndoAction
}

data class StatusMessage(
    val id: Long,
    val text: String,
    /** Ha nem null, az üzenet mellett visszavonás gomb is van. */
    val undo: UndoAction? = null
)

data class BudgetUiState(
    val period: Period,
    val totalBalance: Double = 0.0,
    /** Bevétel mínusz kiadás a kiválasztott időszakban, illetve annak hónapjában. */
    val periodBalance: Double = 0.0,
    val monthBalance: Double = 0.0,
    val periodIncome: Double = 0.0,
    val periodExpense: Double = 0.0,
    val elapsedDays: Int = 1,
    /** A keret hónapjából hátralévő napok a maival együtt; nem az aktuális hónapnál null. */
    val remainingDays: Int? = null,
    val expenseShares: List<CategoryShare> = emptyList(),
    val incomeShares: List<CategoryShare> = emptyList(),
    /** A keretek mindig egy teljes hónapra szólnak, bármilyen időszak van kiválasztva. */
    val budgetMonth: Period = period,
    val budgetShares: List<CategoryShare> = emptyList(),
    val expenseTrend: List<MonthTotal> = emptyList(),
    val incomeTrend: List<MonthTotal> = emptyList(),
    val transactions: List<TransactionWithCategory> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val recurring: List<RecurringWithCategory> = emptyList(),
    val frequent: List<FrequentItem> = emptyList(),
    /** Korábbi megjegyzések egyszerűsített alakja és a legutóbbi kategóriájuk. */
    val noteCategories: Map<String, Long> = emptyMap(),
    /** Kategóriánként a hozzá tartozó tételek és ismétlődő szabályok száma. */
    val categoryUsage: Map<Long, Int> = emptyMap(),
    val statusMessage: StatusMessage? = null
)

class BudgetViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BudgetRepository(BudgetDatabase.getDatabase(application))
    private val csvBackupManager = CsvBackupManager(application)

    /** Magyar ábécérend: az SQLite az ékezetes betűket a lista végére tenné. */
    private val collator = Collator.getInstance(Locale("hu", "HU"))

    private val initialPeriod = Period.of(PeriodType.MONTH, System.currentTimeMillis())
    private val selectedPeriod = MutableStateFlow(initialPeriod)
    private val statusMessageFlow = MutableStateFlow<StatusMessage?>(null)
    private var nextMessageId = 0L

    val uiState: StateFlow<BudgetUiState> = combine(
        repository.allTransactions,
        repository.allCategories,
        repository.allRecurring,
        selectedPeriod,
        statusMessageFlow
    ) { transactions, categories, recurring, period, statusMessage ->
        val now = System.currentTimeMillis()
        val sortedCategories = categories.sortedWith(
            compareBy<CategoryEntity> { it.sortOrder }.thenBy(collator) { it.name }
        )
        val all = transactions.map { it.transaction }
        val inPeriod = all.filter { it.date in period }
        val budgetMonth = period.budgetMonth(now)
        val inMonth = all.filter { it.date in budgetMonth }

        val categoryUsage = (
            transactions.map { it.transaction.categoryId } +
                recurring.map { it.recurring.categoryId }
            ).groupingBy { it }.eachCount()

        BudgetUiState(
            period = period,
            totalBalance = balanceOf(all),
            periodBalance = balanceOf(inPeriod),
            monthBalance = balanceOf(inMonth),
            periodIncome = inPeriod.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
            periodExpense = inPeriod.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
            elapsedDays = elapsedDays(period, all.minOfOrNull { it.date }, now),
            remainingDays = remainingDays(budgetMonth, now),
            expenseShares = categoryShares(sortedCategories, inPeriod, TransactionType.EXPENSE),
            incomeShares = categoryShares(sortedCategories, inPeriod, TransactionType.INCOME),
            budgetMonth = budgetMonth,
            budgetShares = categoryShares(sortedCategories, inMonth, TransactionType.EXPENSE),
            expenseTrend = monthlyTotals(all, TransactionType.EXPENSE, budgetMonth),
            incomeTrend = monthlyTotals(all, TransactionType.INCOME, budgetMonth),
            transactions = transactions.filter { it.transaction.date in period },
            categories = sortedCategories,
            recurring = recurring,
            frequent = frequentItems(all, recurring.map { it.recurring }, now),
            noteCategories = all.sortedBy { it.date }
                .filter { !it.note.isNullOrBlank() }
                .associate { it.note.orEmpty().trim().simplified() to it.categoryId },
            categoryUsage = categoryUsage,
            statusMessage = statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BudgetUiState(period = initialPeriod)
    )

    fun clearStatusMessage(id: Long) {
        if (statusMessageFlow.value?.id == id) statusMessageFlow.value = null
    }

    private fun showMessage(text: String, undo: UndoAction? = null) {
        statusMessageFlow.value = StatusMessage(nextMessageId++, text, undo)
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

    fun saveCategory(category: CategoryEntity) =
        launchSafely("A kategória mentése nem sikerült") {
            showMessage(
                when {
                    !repository.saveCategory(category) -> "Már létezik ilyen nevű és típusú kategória."
                    category.id == 0L -> "Új kategória létrehozva: ${category.name}"
                    else -> "Kategória módosítva: ${category.name}"
                }
            )
        }

    fun deleteUnusedCategories() = launchSafely("A törlés nem sikerült") {
        showMessage("${repository.deleteUnusedCategories()} kategória törölve.")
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
            if (backup.categories.isNotEmpty()) add("${backup.categories.size} kategória frissítve")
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

    fun selectPeriod(period: Period) {
        selectedPeriod.value = period
    }

    /**
     * Új tétel (id = 0) vagy meglévő módosítása, szétosztásnál több is egyszerre. Ha az
     * időszakon kívülre esik, a hónapjára vált.
     */
    fun saveTransactions(transactions: List<TransactionEntity>, repeatMonthly: Boolean) =
        launchSafely("A tétel mentése nem sikerült") {
            repository.saveTransactions(transactions, repeatMonthly)
            when {
                repeatMonthly -> showMessage("Elmentve, minden hónapban ismétlődik.")
                transactions.size > 1 -> showMessage("Szétosztva, ${transactions.size} tétel elmentve.")
            }
            val date = transactions.first().date
            if (date !in selectedPeriod.value) {
                selectedPeriod.value = Period.of(PeriodType.MONTH, date)
            }
        }

    fun deleteTransaction(transaction: TransactionEntity) =
        launchSafely("A törlés nem sikerült") {
            repository.deleteTransaction(transaction)
            showMessage("Tétel törölve: ${transaction.title}", undo = UndoAction.RestoreDeleted(transaction))
        }

    /** Gyakori tétel felvétele egy koppintással; visszavonható. */
    fun addFrequent(item: FrequentItem, date: Long) =
        launchSafely("A tétel mentése nem sikerült") {
            val added = repository.addTransaction(item.template.copy(id = 0, date = date))
            showMessage(
                "Felvéve: ${item.label}, ${formatCurrency(added.amount)}",
                undo = UndoAction.RemoveAdded(added)
            )
        }

    fun undo(action: UndoAction) = launchSafely("A visszavonás nem sikerült") {
        when (action) {
            is UndoAction.RestoreDeleted -> repository.addTransaction(action.transaction)
            is UndoAction.RemoveAdded -> repository.deleteTransaction(action.transaction)
        }
    }

    fun saveCategoryOrder(categoryIds: List<Long>) =
        launchSafely("A sorrend mentése nem sikerült") {
            repository.saveCategoryOrder(categoryIds)
        }
}
