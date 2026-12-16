package hu.koltsegvetes.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long,
    val type: TransactionType,
    val monthlyLimit: Double? = null,
    /** A CategoryIcons egyik kulcsa; null esetén az általános ikon látszik. */
    val iconKey: String? = null
)
