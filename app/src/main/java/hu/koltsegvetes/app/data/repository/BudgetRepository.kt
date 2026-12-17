package hu.koltsegvetes.app.data.repository

import androidx.room.withTransaction
import hu.koltsegvetes.app.data.backup.BudgetCsv
import hu.koltsegvetes.app.data.backup.ParsedBackup
import hu.koltsegvetes.app.data.local.BudgetDatabase
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.RecurringTransactionEntity
import hu.koltsegvetes.app.data.local.RecurringWithCategory
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import hu.koltsegvetes.app.util.DateUtils
import hu.koltsegvetes.app.util.RecurringSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.Calendar

data class ImportSummary(
    val inserted: Int,
    val duplicates: Int,
    val recurringInserted: Int
)

enum class CategoryDeleteResult { DELETED, NEEDS_TARGET }

class BudgetRepository(private val database: BudgetDatabase) {
    private val transactionDao = database.transactionDao()
    private val categoryDao = database.categoryDao()
    private val recurringDao = database.recurringTransactionDao()

    val allTransactions: Flow<List<TransactionWithCategory>> =
        transactionDao.getAllTransactionsWithCategory()

    val allCategories: Flow<List<CategoryEntity>> =
        categoryDao.getAllCategories()

    val allRecurring: Flow<List<RecurringWithCategory>> =
        recurringDao.getAllWithCategory()

    /** A mentett tételt adja vissza, már a végleges azonosítójával. */
    suspend fun addTransaction(transaction: TransactionEntity): TransactionEntity =
        transaction.copy(id = transactionDao.insert(transaction))

    /**
     * Új tétel (id = 0) vagy meglévő módosítása. A [repeatMonthly] egy havi szabályt is
     * létrehoz, amely a tétel hónapja utáni hónaptól rögzít.
     */
    suspend fun saveTransaction(transaction: TransactionEntity, repeatMonthly: Boolean) {
        database.withTransaction {
            if (transaction.id == 0L) {
                transactionDao.insert(transaction)
            } else {
                transactionDao.update(transaction)
            }
            if (repeatMonthly) {
                val date = Calendar.getInstance().apply { timeInMillis = transaction.date }
                saveRecurring(
                    RecurringTransactionEntity(
                        title = transaction.title,
                        amount = transaction.amount,
                        type = transaction.type,
                        categoryId = transaction.categoryId,
                        dayOfMonth = date.get(Calendar.DAY_OF_MONTH),
                        note = transaction.note,
                        lastGeneratedMonth = DateUtils.monthIndex(date)
                    ),
                    includeCurrentMonth = false
                )
            }
        }
    }

    /** Egy szétosztott vásárlás részei: vagy mind elmentődik, vagy egyik sem. */
    suspend fun saveTransactions(transactions: List<TransactionEntity>, repeatMonthly: Boolean) {
        database.withTransaction {
            transactions.forEach { saveTransaction(it, repeatMonthly) }
        }
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.delete(transaction)
    }

    /**
     * Új kategória (id = 0) vagy meglévő módosítása. Hamis, ha üres a név, vagy már van
     * ilyen nevű és típusú kategória. A típus később nem módosítható, mert a tételek is
     * ahhoz igazodnak.
     */
    suspend fun saveCategory(category: CategoryEntity): Boolean = database.withTransaction {
        val cleaned = category.copy(
            name = category.name.trim(),
            monthlyLimit = category.monthlyLimit.takeIf { category.type == TransactionType.EXPENSE }
        )
        if (!isNameAvailable(cleaned.name, cleaned.type, exceptId = cleaned.id)) {
            false
        } else {
            if (cleaned.id == 0L) {
                categoryDao.insert(cleaned.copy(sortOrder = nextSortOrder(cleaned.type)))
            } else {
                categoryDao.update(cleaned)
            }
            true
        }
    }

    suspend fun saveCategoryOrder(categoryIds: List<Long>) {
        database.withTransaction {
            categoryIds.forEachIndexed { index, id -> categoryDao.updateSortOrder(id, index + 1) }
        }
    }

    /** Átrendezés után az új kategória a végére kerül, előtte marad a névsor. */
    private suspend fun nextSortOrder(type: TransactionType): Int {
        val last = categoryDao.getAll().filter { it.type == type }.maxOfOrNull { it.sortOrder } ?: 0
        return if (last == 0) 0 else last + 1
    }

    private suspend fun isNameAvailable(name: String, type: TransactionType, exceptId: Long): Boolean =
        name.isNotEmpty() && categoryDao.getAll().none {
            it.id != exceptId && it.type == type && it.name.equals(name, ignoreCase = true)
        }

    /**
     * Törli a kategóriát. Ha tartozik hozzá tétel vagy ismétlődő szabály, azokat előbb
     * átteszi a [moveToId] kategóriába; cél nélkül ilyenkor nem töröl semmit.
     */
    suspend fun deleteCategory(category: CategoryEntity, moveToId: Long?): CategoryDeleteResult =
        database.withTransaction {
            val inUse = transactionDao.countByCategory(category.id) > 0 ||
                recurringDao.countByCategory(category.id) > 0
            val target = categoryDao.getAll().firstOrNull {
                it.id == moveToId && it.id != category.id && it.type == category.type
            }
            if (inUse && target == null) {
                CategoryDeleteResult.NEEDS_TARGET
            } else {
                if (target != null) {
                    transactionDao.moveToCategory(category.id, target.id)
                    recurringDao.moveToCategory(category.id, target.id)
                }
                categoryDao.deleteById(category.id)
                CategoryDeleteResult.DELETED
            }
        }

    /** Törli azokat a kategóriákat, amelyekhez semmi sem tartozik; visszaadja a számukat. */
    suspend fun deleteUnusedCategories(): Int = database.withTransaction {
        val unused = categoryDao.getAll().filter {
            transactionDao.countByCategory(it.id) == 0 && recurringDao.countByCategory(it.id) == 0
        }
        unused.forEach { categoryDao.deleteById(it.id) }
        unused.size
    }

    /** Új szabály (id = 0) vagy meglévő módosítása. */
    suspend fun saveRecurring(rule: RecurringTransactionEntity, includeCurrentMonth: Boolean) {
        database.withTransaction {
            val start = RecurringSchedule.startingPoint(rule.dayOfMonth, includeCurrentMonth)
            val existing = recurringDao.getById(rule.id)
            if (existing == null) {
                recurringDao.insert(
                    rule.copy(id = 0, lastGeneratedMonth = maxOf(rule.lastGeneratedMonth, start))
                )
            } else {
                // A már rögzített hónap akkor sem jön létre újra, ha a nap megváltozik.
                recurringDao.update(
                    rule.copy(
                        isActive = existing.isActive,
                        lastGeneratedMonth = maxOf(existing.lastGeneratedMonth, start)
                    )
                )
            }
        }
    }

    /** Visszakapcsoláskor a szünet alatt kimaradt hónapokat nem pótolja. */
    suspend fun setRecurringActive(id: Long, isActive: Boolean) {
        database.withTransaction {
            val rule = recurringDao.getById(id) ?: return@withTransaction
            val lastMonth = if (isActive && !rule.isActive) {
                maxOf(
                    rule.lastGeneratedMonth,
                    RecurringSchedule.startingPoint(rule.dayOfMonth, includeCurrentMonth = false)
                )
            } else {
                rule.lastGeneratedMonth
            }
            recurringDao.update(rule.copy(isActive = isActive, lastGeneratedMonth = lastMonth))
        }
    }

    suspend fun deleteRecurring(rule: RecurringTransactionEntity) {
        recurringDao.delete(rule)
    }

    /** Rögzíti az esedékes ismétlődő tételeket; visszaadja, hány új tétel született. */
    suspend fun processDueRecurring(): Int = database.withTransaction {
        var created = 0
        recurringDao.getAll().filter { it.isActive }.forEach { rule ->
            val due = RecurringSchedule.dueOccurrences(rule.lastGeneratedMonth, rule.dayOfMonth)
            due.forEach { occurrence ->
                transactionDao.insert(
                    TransactionEntity(
                        title = rule.title,
                        amount = rule.amount,
                        type = rule.type,
                        categoryId = rule.categoryId,
                        date = occurrence.date,
                        note = rule.note
                    )
                )
            }
            if (due.isNotEmpty()) {
                recurringDao.update(rule.copy(lastGeneratedMonth = due.last().monthIndex))
                created += due.size
            }
        }
        created
    }

    /** A mentés tartalma és a benne lévő tételek száma. */
    suspend fun exportCsv(): Pair<String, Int> {
        val transactions = allTransactions.first()
        val csv = BudgetCsv.encode(transactions, allCategories.first(), allRecurring.first())
        return csv to transactions.size
    }

    /**
     * Egyetlen adatbázis-tranzakcióban fut: hiba esetén semmi nem marad félig betöltve.
     * A már meglévő tételeket kihagyja; a kategóriák színét és keretét a mentés felülírja.
     */
    suspend fun importBackup(backup: ParsedBackup): ImportSummary = database.withTransaction {
        val categories = categoryDao.getAll().toMutableList()

        backup.categories.forEach { row ->
            val index = categories.indexOfFirst { it.matches(row.name, row.type) }
            if (index >= 0) {
                val updated = categories[index].copy(
                    colorHex = row.colorHex,
                    monthlyLimit = row.monthlyLimit,
                    iconKey = row.iconKey ?: categories[index].iconKey,
                    sortOrder = row.sortOrder ?: categories[index].sortOrder
                )
                categoryDao.update(updated)
                categories[index] = updated
            } else {
                insertCategory(
                    categories,
                    CategoryEntity(
                        name = row.name,
                        colorHex = row.colorHex,
                        type = row.type,
                        monthlyLimit = row.monthlyLimit,
                        iconKey = row.iconKey,
                        sortOrder = row.sortOrder ?: nextSortOrder(row.type)
                    )
                )
            }
        }

        suspend fun categoryIdFor(name: String, type: TransactionType): Long =
            categories.firstOrNull { it.matches(name, type) }?.id
                ?: insertCategory(
                    categories,
                    CategoryEntity(
                        name = name,
                        colorHex = palette[categories.size % palette.size],
                        type = type,
                        sortOrder = nextSortOrder(type)
                    )
                )

        // Darabszámot vezetünk, így két valóban azonos tétel sem vész el a mentésből.
        val remaining = transactionDao.getAll()
            .groupingBy { transactionKey(it.date, it.type, it.title, it.amount, it.note) }
            .eachCount()
            .toMutableMap()
        var inserted = 0
        var duplicates = 0
        backup.transactions.forEach { row ->
            val key = transactionKey(row.date, row.type, row.title, row.amount, row.note)
            val count = remaining[key] ?: 0
            if (count > 0) {
                remaining[key] = count - 1
                duplicates++
            } else {
                transactionDao.insert(
                    TransactionEntity(
                        title = row.title,
                        amount = row.amount,
                        type = row.type,
                        categoryId = categoryIdFor(row.categoryName, row.type),
                        date = row.date,
                        note = row.note
                    )
                )
                inserted++
            }
        }

        val existingRules = recurringDao.getAll()
        var recurringInserted = 0
        backup.recurring.forEach { row ->
            val exists = existingRules.any {
                it.title == row.title && it.amount == row.amount &&
                    it.type == row.type && it.dayOfMonth == row.dayOfMonth
            }
            if (!exists) {
                recurringDao.insert(
                    RecurringTransactionEntity(
                        title = row.title,
                        amount = row.amount,
                        type = row.type,
                        categoryId = categoryIdFor(row.categoryName, row.type),
                        dayOfMonth = row.dayOfMonth,
                        note = row.note,
                        isActive = row.isActive,
                        lastGeneratedMonth = row.lastGeneratedMonth
                    )
                )
                recurringInserted++
            }
        }

        ImportSummary(inserted, duplicates, recurringInserted)
    }

    private suspend fun insertCategory(
        categories: MutableList<CategoryEntity>,
        category: CategoryEntity
    ): Long {
        val id = categoryDao.insert(category)
        categories.add(category.copy(id = id))
        return id
    }

    private fun CategoryEntity.matches(name: String, type: TransactionType): Boolean =
        this.type == type && this.name.equals(name, ignoreCase = true)

    /**
     * A tétel azonosítója a duplikátumkereséshez. A kategória szándékosan kimarad: ha a
     * mentés óta átnevezték vagy áthelyezték, a tétel akkor is ugyanaz.
     */
    private fun transactionKey(
        date: Long,
        type: TransactionType,
        title: String,
        amount: Double,
        note: String?
    ): List<Any?> = listOf(date, type, title.trim(), amount, note?.trim()?.ifEmpty { null })

    private companion object {
        val palette = listOf(
            0xFF4CAF50L, 0xFF2196F3L, 0xFFFF9800L, 0xFF9C27B0L,
            0xFFF44336L, 0xFF607D8BL, 0xFF009688L, 0xFF8BC34AL
        )
    }
}
