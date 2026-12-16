package hu.koltsegvetes.app.util

import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import java.io.Serializable

enum class TransactionOrder { NEWEST, LARGEST }

/** A Tételek lap szűrője. Ami null vagy üres, az nem szűkít. */
data class TransactionFilter(
    val type: TransactionType? = null,
    val categoryIds: Set<Long> = emptySet(),
    val minAmount: Double? = null,
    val maxAmount: Double? = null,
    val order: TransactionOrder = TransactionOrder.NEWEST
) : Serializable {

    val isActive: Boolean
        get() = this != TransactionFilter()

    // Fordítva beírt határok is működnek
    private val lowest: Double? =
        if (minAmount != null && maxAmount != null) minOf(minAmount, maxAmount) else minAmount
    private val highest: Double? =
        if (minAmount != null && maxAmount != null) maxOf(minAmount, maxAmount) else maxAmount

    fun matches(transaction: TransactionEntity): Boolean =
        (type == null || transaction.type == type) &&
            (categoryIds.isEmpty() || transaction.categoryId in categoryIds) &&
            (lowest == null || transaction.amount >= lowest) &&
            (highest == null || transaction.amount <= highest)

    /** Típusváltáskor a másik típushoz tartozó kategóriák kiesnek. */
    fun withType(newType: TransactionType?, categories: List<CategoryEntity>): TransactionFilter =
        copy(
            type = newType,
            categoryIds = categoryIds.filter { id ->
                newType == null || categories.any { it.id == id && it.type == newType }
            }.toSet()
        )

    /** Az időközben törölt kategóriák nélkül, hogy ne szűrjön láthatatlanul. */
    fun withoutMissing(categories: List<CategoryEntity>): TransactionFilter {
        val existing = categories.map { it.id }.toSet()
        return if (existing.containsAll(categoryIds)) this else copy(categoryIds = categoryIds intersect existing)
    }

    fun toggled(categoryId: Long): TransactionFilter =
        copy(categoryIds = if (categoryId in categoryIds) categoryIds - categoryId else categoryIds + categoryId)

    /** Rövid leírás, például: "Kaja, Kávé, legalább 1 000 Ft". */
    fun describe(categories: List<CategoryEntity>): String {
        val names = categories.filter { it.id in categoryIds }.map { it.name }
        val parts = buildList {
            when {
                names.size > MAX_NAMES -> add("${names.size} kategória")
                names.isNotEmpty() -> addAll(names)
                type == TransactionType.EXPENSE -> add("Kiadás")
                type == TransactionType.INCOME -> add("Bevétel")
            }
            when {
                lowest != null && highest != null ->
                    add("${formatCurrency(lowest)} és ${formatCurrency(highest)} között")
                lowest != null -> add("legalább ${formatCurrency(lowest)}")
                highest != null -> add("legfeljebb ${formatCurrency(highest)}")
            }
            if (order == TransactionOrder.LARGEST) add("legnagyobb elöl")
        }
        return parts.joinToString(", ").replaceFirstChar { it.uppercase() }
    }

    private companion object {
        const val MAX_NAMES = 3
        const val serialVersionUID = 1L
    }
}
