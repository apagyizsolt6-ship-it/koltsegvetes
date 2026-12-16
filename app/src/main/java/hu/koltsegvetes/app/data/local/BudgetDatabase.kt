package hu.koltsegvetes.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        RecurringTransactionEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class BudgetDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun recurringTransactionDao(): RecurringTransactionDao

    companion object {
        private val defaultCategories = listOf(
            CategoryEntity(name = "Élelmiszer", colorHex = 0xFF4CAF50, type = TransactionType.EXPENSE, monthlyLimit = 120000.0, iconKey = "cart"),
            CategoryEntity(name = "Rezsi és Lakhatás", colorHex = 0xFF2196F3, type = TransactionType.EXPENSE, monthlyLimit = 150000.0, iconKey = "home"),
            CategoryEntity(name = "Közlekedés / Üzemanyag", colorHex = 0xFFFF9800, type = TransactionType.EXPENSE, monthlyLimit = 40000.0, iconKey = "car"),
            CategoryEntity(name = "Szórakozás", colorHex = 0xFF9C27B0, type = TransactionType.EXPENSE, monthlyLimit = 30000.0, iconKey = "movie"),
            CategoryEntity(name = "Egészség", colorHex = 0xFFF44336, type = TransactionType.EXPENSE, iconKey = "hospital"),
            CategoryEntity(name = "Egyéb kiadás", colorHex = 0xFF607D8B, type = TransactionType.EXPENSE, iconKey = "category"),
            CategoryEntity(name = "Fizetés", colorHex = 0xFF009688, type = TransactionType.INCOME, iconKey = "salary"),
            CategoryEntity(name = "Egyéb bevétel", colorHex = 0xFF8BC34A, type = TransactionType.INCOME, iconKey = "savings")
        )

        @Volatile
        private var INSTANCE: BudgetDatabase? = null

        fun getDatabase(context: Context): BudgetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE?.let { return it }
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BudgetDatabase::class.java,
                    "home_budget_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /** Az 1-es verzió adatai megmaradnak, csak az új tábla jön létre. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recurring_transactions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`amount` REAL NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`categoryId` INTEGER NOT NULL, " +
                        "`dayOfMonth` INTEGER NOT NULL, " +
                        "`note` TEXT, " +
                        "`isActive` INTEGER NOT NULL, " +
                        "`lastGeneratedMonth` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recurring_transactions_categoryId` " +
                        "ON `recurring_transactions` (`categoryId`)"
                )
            }
        }

        /** Kategóriaikonok; az alapkategóriák a nevük alapján kapnak egyet. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `iconKey` TEXT")
                defaultCategories.forEach { category ->
                    db.execSQL(
                        "UPDATE `categories` SET `iconKey` = ? WHERE `name` = ?",
                        arrayOf<Any?>(category.iconKey, category.name)
                    )
                }
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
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
                categoryDao.insertAll(defaultCategories)
            }
        }
    }
}
