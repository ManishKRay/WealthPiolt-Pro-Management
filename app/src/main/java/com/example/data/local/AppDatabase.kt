package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BankAccountEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        InvestmentEntity::class,
        CryptoHoldingEntity::class,
        SalaryEntryEntity::class,
        DaArrearEntity::class,
        InsurancePolicyEntity::class,
        LendingEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bankAccountDao(): BankAccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun investmentDao(): InvestmentDao
    abstract fun cryptoDao(): CryptoDao
    abstract fun salaryDao(): SalaryDao
    abstract fun daArrearDao(): DaArrearDao
    abstract fun insuranceDao(): InsuranceDao
    abstract fun lendingDao(): LendingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dhanvault.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
