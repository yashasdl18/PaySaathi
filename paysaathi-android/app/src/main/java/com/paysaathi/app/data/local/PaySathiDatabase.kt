package com.paysaathi.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        SimulatedTransactionEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class PaySathiDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun simulatedTransactionDao(): SimulatedTransactionDao

    companion object {
        private const val DATABASE_NAME = "paysathi_local.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `simulated_transactions` (
                        `id` TEXT NOT NULL,
                        `recipientName` TEXT,
                        `recipientUpiId` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `currency` TEXT NOT NULL,
                        `transactionNote` TEXT,
                        `merchantCode` TEXT,
                        `qrTransactionRef` TEXT,
                        `paySathiDemoRef` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `transactionType` TEXT NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `isDemo` INTEGER NOT NULL,
                        `failureReason` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_simulated_transactions_status` ON `simulated_transactions` (`status`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_simulated_transactions_timestampMillis` ON `simulated_transactions` (`timestampMillis`)"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `simulated_transactions` ADD COLUMN `safetyRiskLevel` TEXT"
                )
                db.execSQL(
                    "ALTER TABLE `simulated_transactions` ADD COLUMN `safetyRiskScore` INTEGER"
                )
                db.execSQL(
                    "ALTER TABLE `simulated_transactions` ADD COLUMN `safetyWarningSummary` TEXT"
                )
            }
        }

        @Volatile
        private var instance: PaySathiDatabase? = null

        fun getInstance(context: Context): PaySathiDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PaySathiDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
