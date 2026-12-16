package hu.koltsegvetes.app.data.backup

import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.RecurringWithCategory
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import hu.koltsegvetes.app.util.AmountParser
import java.math.BigDecimal
import java.util.Locale

data class ImportedTransactionRow(
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val categoryName: String,
    val date: Long,
    val note: String?
)

data class ImportedCategoryRow(
    val name: String,
    val type: TransactionType,
    val colorHex: Long,
    val monthlyLimit: Double?,
    val iconKey: String?,
    /** Null a sorrend előtti mentésekben. */
    val sortOrder: Int?
)

data class ImportedRecurringRow(
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val categoryName: String,
    val dayOfMonth: Int,
    val note: String?,
    val isActive: Boolean,
    val lastGeneratedMonth: Int
)

data class ParsedBackup(
    val transactions: List<ImportedTransactionRow>,
    val categories: List<ImportedCategoryRow>,
    val recurring: List<ImportedRecurringRow>,
    val skippedCount: Int
)

/**
 * A mentés CSV formátuma. A tételek sorai megegyeznek az 1.0-s formátummal, így a régi
 * mentések is betölthetők. A `type` oszlop különbözteti meg a többi sort:
 * - `CATEGORY`: title = INCOME/EXPENSE, amount = havi keret,
 *   extra = szín, ikon és sorrend, pontosvesszővel elválasztva (a színen kívül elhagyható)
 * - `RECURRING_INCOME`, `RECURRING_EXPENSE`: date = a hónap napja,
 *   extra = aktív (1/0) és az utolsó rögzített hónap, pontosvesszővel elválasztva
 */
object BudgetCsv {

    private const val HEADER = "id,date,type,category,title,amount,note,extra"
    private const val CATEGORY = "CATEGORY"
    private const val RECURRING_PREFIX = "RECURRING_"

    fun encode(
        transactions: List<TransactionWithCategory>,
        categories: List<CategoryEntity>,
        recurring: List<RecurringWithCategory>
    ): String = buildString {
        append(HEADER).append('\n')
        categories.forEach { category ->
            appendRow(
                category.id.toString(),
                "",
                CATEGORY,
                category.name,
                category.type.name,
                category.monthlyLimit?.let(::formatNumber).orEmpty(),
                "",
                listOf(
                    category.colorHex.toString(16).uppercase(Locale.ROOT),
                    category.iconKey.orEmpty(),
                    category.sortOrder.toString()
                ).joinToString(";")
            )
        }
        recurring.forEach { item ->
            val rule = item.recurring
            appendRow(
                rule.id.toString(),
                rule.dayOfMonth.toString(),
                RECURRING_PREFIX + rule.type.name,
                item.category.name,
                rule.title,
                formatNumber(rule.amount),
                rule.note.orEmpty(),
                "${if (rule.isActive) 1 else 0};${rule.lastGeneratedMonth}"
            )
        }
        transactions.forEach { item ->
            val transaction = item.transaction
            appendRow(
                transaction.id.toString(),
                transaction.date.toString(),
                transaction.type.name,
                item.category.name,
                transaction.title,
                formatNumber(transaction.amount),
                transaction.note.orEmpty(),
                ""
            )
        }
    }

    fun decode(text: String): ParsedBackup {
        val transactions = mutableListOf<ImportedTransactionRow>()
        val categories = mutableListOf<ImportedCategoryRow>()
        val recurring = mutableListOf<ImportedRecurringRow>()
        var skipped = 0

        splitRecords(text.removePrefix("\uFEFF"))
            .filterNot { record -> record.all { it.isBlank() } }
            .forEachIndexed { index, record ->
                val columns = record.map { it.trim() }
                if (index == 0 && columns.first().equals("id", ignoreCase = true)) {
                    return@forEachIndexed
                }
                val kind = columns.getOrNull(2).orEmpty().uppercase(Locale.ROOT)
                val added = when {
                    columns.size < 6 -> false
                    kind == CATEGORY -> parseCategory(columns)?.let(categories::add)
                    kind.startsWith(RECURRING_PREFIX) -> parseRecurring(columns, kind)?.let(recurring::add)
                    else -> parseTransaction(columns, kind)?.let(transactions::add)
                }
                if (added != true) skipped++
            }

        return ParsedBackup(transactions, categories, recurring, skipped)
    }

    private fun parseTransaction(columns: List<String>, kind: String): ImportedTransactionRow? {
        return ImportedTransactionRow(
            title = columns[4].ifEmpty { return null },
            amount = parseNumber(columns[5]) ?: return null,
            type = parseType(kind) ?: return null,
            categoryName = columns[3].ifEmpty { return null },
            date = columns[1].toLongOrNull() ?: return null,
            note = columns.getOrNull(6)?.ifEmpty { null }
        )
    }

    private fun parseCategory(columns: List<String>): ImportedCategoryRow? {
        val extra = columns.getOrNull(7).orEmpty().split(';')
        return ImportedCategoryRow(
            name = columns[3].ifEmpty { return null },
            type = parseType(columns[4].uppercase(Locale.ROOT)) ?: return null,
            colorHex = extra[0].toLongOrNull(16) ?: return null,
            monthlyLimit = parseNumber(columns[5]),
            iconKey = extra.getOrNull(1)?.ifEmpty { null },
            sortOrder = extra.getOrNull(2)?.toIntOrNull()
        )
    }

    private fun parseRecurring(columns: List<String>, kind: String): ImportedRecurringRow? {
        val extra = columns.getOrNull(7).orEmpty().split(';')
        return ImportedRecurringRow(
            title = columns[4].ifEmpty { return null },
            amount = parseNumber(columns[5]) ?: return null,
            type = parseType(kind.removePrefix(RECURRING_PREFIX)) ?: return null,
            categoryName = columns[3].ifEmpty { return null },
            dayOfMonth = columns[1].toIntOrNull()?.takeIf { it in 1..31 } ?: return null,
            note = columns.getOrNull(6)?.ifEmpty { null },
            isActive = extra[0] != "0",
            lastGeneratedMonth = extra.getOrNull(1)?.toIntOrNull() ?: return null
        )
    }

    private fun parseType(value: String): TransactionType? =
        TransactionType.entries.firstOrNull { it.name == value }

    /** A saját mentésünk tizedespontot ír; a kézzel átírt magyar alakot is elfogadjuk. */
    private fun parseNumber(value: String): Double? =
        value.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: AmountParser.parse(value)

    private fun formatNumber(value: Double): String = BigDecimal.valueOf(value).toPlainString()

    private fun StringBuilder.appendRow(vararg values: String) {
        values.joinTo(this, ",") { escape(it) }
        append('\n')
    }

    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    /** Idézőjelen belüli sortörést is kezel, ezért nem soronként olvas. */
    private fun splitRecords(text: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0

        fun endField() {
            fields.add(current.toString())
            current.setLength(0)
        }

        fun endRecord() {
            endField()
            records.add(fields)
            fields = mutableListOf()
        }

        while (i < text.length) {
            val c = text[i]
            when {
                c == '"' && inQuotes && text.getOrNull(i + 1) == '"' -> {
                    current.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                inQuotes -> current.append(c)
                c == ',' -> endField()
                c == '\n' -> endRecord()
                c != '\r' -> current.append(c)
            }
            i++
        }
        if (current.isNotEmpty() || fields.isNotEmpty()) endRecord()
        return records
    }
}
