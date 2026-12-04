package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BankAccountDao {
    @Query("SELECT * FROM bank_accounts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BankAccountEntity>>

    @Query("SELECT * FROM bank_accounts")
    suspend fun getAllOnce(): List<BankAccountEntity>

    @Query("SELECT * FROM bank_accounts WHERE id = :id")
    suspend fun getById(id: Long): BankAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: BankAccountEntity): Long

    @Query("UPDATE bank_accounts SET balance = balance + :delta WHERE id = :id")
    suspend fun adjustBalance(id: Long, delta: Double)

    @Query("DELETE FROM bank_accounts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bank_accounts")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM category_budgets ORDER BY category ASC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM category_budgets")
    suspend fun getAllOnce(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity): Long

    @Query("DELETE FROM category_budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM category_budgets")
    suspend fun deleteAll()
}

@Dao
interface InvestmentDao {
    @Query("SELECT * FROM investments ORDER BY id DESC")
    fun observeAll(): Flow<List<InvestmentEntity>>

    @Query("SELECT * FROM investments")
    suspend fun getAllOnce(): List<InvestmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(investment: InvestmentEntity): Long

    @Update
    suspend fun update(investment: InvestmentEntity)

    @Query("DELETE FROM investments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM investments")
    suspend fun deleteAll()
}

@Dao
interface CryptoDao {
    @Query("SELECT * FROM crypto_holdings ORDER BY id DESC")
    fun observeAll(): Flow<List<CryptoHoldingEntity>>

    @Query("SELECT * FROM crypto_holdings")
    suspend fun getAllOnce(): List<CryptoHoldingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(holding: CryptoHoldingEntity): Long

    @Update
    suspend fun update(holding: CryptoHoldingEntity)

    @Query("DELETE FROM crypto_holdings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM crypto_holdings")
    suspend fun deleteAll()
}

@Dao
interface SalaryDao {
    @Query("SELECT * FROM salary_entries ORDER BY year DESC, month DESC")
    fun observeAll(): Flow<List<SalaryEntryEntity>>

    @Query("SELECT * FROM salary_entries ORDER BY year ASC, month ASC")
    suspend fun getAllOnce(): List<SalaryEntryEntity>

    @Query("SELECT * FROM salary_entries WHERE year = :year AND month = :month LIMIT 1")
    suspend fun getByYearMonth(year: Int, month: Int): SalaryEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SalaryEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<SalaryEntryEntity>)

    @Query("UPDATE salary_entries SET daPercent = :daPercent WHERE (year > :fromYear) OR (year = :fromYear AND month >= :fromMonth)")
    suspend fun bulkUpdateDaFrom(fromYear: Int, fromMonth: Int, daPercent: Double)

    @Query("UPDATE salary_entries SET hraPercent = :hraPercent WHERE (year > :fromYear) OR (year = :fromYear AND month >= :fromMonth)")
    suspend fun bulkUpdateHraFrom(fromYear: Int, fromMonth: Int, hraPercent: Double)

    @Query("DELETE FROM salary_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM salary_entries")
    suspend fun deleteAll()
}

@Dao
interface DaArrearDao {
    @Query("SELECT * FROM da_arrears ORDER BY creditDateMillis DESC")
    fun observeAll(): Flow<List<DaArrearEntity>>

    @Query("SELECT * FROM da_arrears")
    suspend fun getAllOnce(): List<DaArrearEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(arrear: DaArrearEntity): Long

    @Query("DELETE FROM da_arrears WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM da_arrears")
    suspend fun deleteAll()
}

@Dao
interface InsuranceDao {
    @Query("SELECT * FROM insurance_policies ORDER BY nextRenewalMillis ASC")
    fun observeAll(): Flow<List<InsurancePolicyEntity>>

    @Query("SELECT * FROM insurance_policies")
    suspend fun getAllOnce(): List<InsurancePolicyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(policy: InsurancePolicyEntity): Long

    @Query("DELETE FROM insurance_policies WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM insurance_policies")
    suspend fun deleteAll()
}

@Dao
interface LendingDao {
    @Query("SELECT * FROM lending_entries ORDER BY startDateMillis DESC")
    fun observeAll(): Flow<List<LendingEntryEntity>>

    @Query("SELECT * FROM lending_entries")
    suspend fun getAllOnce(): List<LendingEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: LendingEntryEntity): Long

    @Query("DELETE FROM lending_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM lending_entries")
    suspend fun deleteAll()
}
