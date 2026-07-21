package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaxEntry::class,
        InventoryItem::class,
        SalesInvoice::class,
        SalesInvoiceItem::class,
        Customer::class,
        CustomerPayment::class,
        Supplier::class,
        SupplierPurchase::class,
        SupplierPurchaseItem::class,
        Expense::class,
        MoneyTransfer::class,
        QatImportWeight::class
    ],
    version = 16,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taxDao(): TaxDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun salesDao(): SalesDao
    abstract fun customerDao(): CustomerDao
    abstract fun supplierDao(): SupplierDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun transferDao(): TransferDao
    abstract fun qatImportWeightDao(): QatImportWeightDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE supplier_purchases ADD COLUMN transferNumber TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE supplier_purchases ADD COLUMN bankName TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE supplier_purchases ADD COLUMN demarSar REAL NOT NULL DEFAULT 0.0")
                database.execSQL("ALTER TABLE supplier_purchases ADD COLUMN demarYer REAL NOT NULL DEFAULT 0.0")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE inventory_items ADD COLUMN itemNumber TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE inventory_items ADD COLUMN supplierId INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE inventory_items ADD COLUMN supplierName TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE supplier_purchases ADD COLUMN demarTypeYer TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE supplier_purchases ADD COLUMN demarNumberYer TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE supplier_purchases ADD COLUMN demarTypeSar TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE supplier_purchases ADD COLUMN demarNumberSar TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS `qat_import_weights` (`date` TEXT NOT NULL, `weight` REAL NOT NULL, `notes` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`date`))")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE qat_import_weights ADD COLUMN receiverName TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(database: SupportSQLiteDatabase) {
                try {
                    database.execSQL("ALTER TABLE inventory_items ADD COLUMN receiverName TEXT NOT NULL DEFAULT ''")
                } catch (e: Exception) {}
                
                try {
                    database.execSQL("CREATE TABLE IF NOT EXISTS `qat_import_weights_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, `weight` REAL NOT NULL, `notes` TEXT NOT NULL DEFAULT '', `receiverName` TEXT NOT NULL DEFAULT '')")
                    database.execSQL("INSERT INTO qat_import_weights_new (date, weight, notes, receiverName) SELECT date, weight, notes, receiverName FROM qat_import_weights")
                    database.execSQL("DROP TABLE IF EXISTS qat_import_weights")
                    database.execSQL("ALTER TABLE qat_import_weights_new RENAME TO qat_import_weights")
                } catch (e: Exception) {}
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(database: SupportSQLiteDatabase) {
                try {
                    database.execSQL("ALTER TABLE inventory_items ADD COLUMN receiverId INTEGER NOT NULL DEFAULT 0")
                } catch (e: Exception) {}
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tofan_al_aqsa_qat_db"
                )
                .addMigrations(MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16)
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }

        fun closeDatabase() {
            INSTANCE?.close()
            INSTANCE = null
        }

        fun checkpoint() {
            try {
                INSTANCE?.openHelper?.writableDatabase?.execSQL("PRAGMA wal_checkpoint(FULL)")
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
