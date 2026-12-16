package hu.koltsegvetes.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/** Havonta automatikusan rögzítendő tétel szabálya. */
@Entity(
    tableName = "recurring_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("categoryId")]
)
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val categoryId: Long,
    /** 1..31; rövidebb hónapban a hónap utolsó napja számít. */
    val dayOfMonth: Int,
    val note: String? = null,
    val isActive: Boolean = true,
    /** Az utolsó rögzített hónap sorszáma (év * 12 + hónap). */
    val lastGeneratedMonth: Int
)

data class RecurringWithCategory(
    @Embedded val recurring: RecurringTransactionEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity
)
