package hu.koltsegvetes.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [TransactionEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class BudgetDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: BudgetDatabase? = null

        fun getDatabase(context: Context): BudgetDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BudgetDatabase::class.java,
                    "home_budget_db"
                )
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateDefaultCategories(database.categoryDao())
                    }
                }
            }
        }

        suspend fun populateDefaultCategories(categoryDao: CategoryDao) {
            if (categoryDao.getCount() == 0) {
                val defaults = listOf(
                    CategoryEntity(name = "Élelmiszer", colorHex = 0xFF4CAF50, type = TransactionType.EXPENSE, monthlyLimit = 120000.0),
                    CategoryEntity(name = "Rezsi és Lakhatás", colorHex = 0xFF2196F3, type = TransactionType.EXPENSE, monthlyLimit = 150000.0),
                    CategoryEntity(name = "Közlekedés / Üzemanyag", colorHex = 0xFFFF9800, type = TransactionType.EXPENSE, monthlyLimit = 40000.0),
                    CategoryEntity(name = "Szórakozás", colorHex = 0xFF9C27B0, type = TransactionType.EXPENSE, monthlyLimit = 30000.0),
                    CategoryEntity(name = "Egészség", colorHex = 0xFFF44336, type = TransactionType.EXPENSE),
                    CategoryEntity(name = "Egyéb kiadás", colorHex = 0xFF607D8B, type = TransactionType.EXPENSE),
                    CategoryEntity(name = "Fizetés", colorHex = 0xFF009688, type = TransactionType.INCOME),
                    CategoryEntity(name = "Egyéb bevétel", colorHex = 0xFF8BC34A, type = TransactionType.INCOME)
                )
                categoryDao.insertAll(defaults)
            }
        }
    }
}
