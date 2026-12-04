package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bank_accounts")
data class BankAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bankCode: String, // SBI, ICICI, HDFC, AXIS, KOTAK, SURYODAY, PNB, CANARA, IDFC, FEDERAL, CASH, CUSTOM
    val bankName: String,
    val accountLabel: String,
    val last4Digits: String = "",
    val accountType: String = "SAVINGS", // SAVINGS, CURRENT, CASH, CREDIT_CARD
    val balance: Double = 0.0,
    val creditLimit: Double = 0.0,
    val statementDay: Int = 1,
    val dueDay: Int = 15,
    // Encoded as "upto:rate;upto:rate;MAX:rate" e.g. "100000:2.5;500000:3.5;MAX:5.0"
    val interestSlabsSpec: String = "100000:2.5;500000:3.5;MAX:5.0",
    val profileTag: String = "Personal",
    val familyMember: String = "Self",
    val nomineeName: String = "",
    val nomineeRelation: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // EXPENSE, INCOME, TRANSFER
    val amount: Double,
    val category: String,
    val merchantOrNote: String,
    val dateMillis: Long,
    val accountId: Long = 0,
    val toAccountId: Long = 0,
    val receiptPath: String? = null,
    val referenceId: String = "",
    val profileTag: String = "Personal",
    val familyMember: String = "Self",
    val tripName: String = ""
)

@Entity(tableName = "category_budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val monthlyLimit: Double,
    val profileTag: String = "Personal"
)

@Entity(tableName = "investments")
data class InvestmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetClass: String, // FD, BOND, STOCK, MUTUAL_FUND, GOLD_SILVER, REAL_ESTATE
    val name: String,
    val bankOrInstitutionCode: String = "SBI",
    val bankOrInstitutionName: String = "State Bank of India",
    val linkedBankAccountId: Long = 0,
    val tickerOrSchemeCode: String = "",
    val investedAmount: Double = 0.0,
    val currentValue: Double = 0.0,
    val units: Double = 0.0,
    val avgBuyPrice: Double = 0.0,
    val currentUnitPrice: Double = 0.0,
    val interestRate: Double = 7.0,
    val compoundingFrequency: String = "QUARTERLY", // MONTHLY, QUARTERLY, HALF_YEARLY, YEARLY
    val startDateMillis: Long = System.currentTimeMillis(),
    val maturityDateMillis: Long = 0L,
    val monthlySipAmount: Double = 0.0,
    val monthlyRentalIncome: Double = 0.0,
    val profileTag: String = "Personal",
    val familyMember: String = "Self",
    val nomineeName: String = "",
    val nomineeRelation: String = "",
    val notes: String = ""
)

@Entity(tableName = "crypto_holdings")
data class CryptoHoldingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val coinId: String, // CoinGecko ID: bitcoin, ethereum, solana, tether, binancecoin, etc.
    val symbol: String, // BTC, ETH, SOL, USDT
    val coinName: String,
    val walletName: String, // MetaMask, Trust Wallet, Ledger, Binance, CoinDCX, Custom
    val publicAddress: String = "",
    val quantity: Double,
    val avgBuyPriceInr: Double,
    val currentPriceInr: Double = 0.0,
    val currentPriceUsd: Double = 0.0,
    val change24hPercent: Double = 0.0,
    val stakingApy: Double = 0.0,
    val lastSyncedMillis: Long = 0L,
    val profileTag: String = "Personal",
    val familyMember: String = "Self",
    val nomineeName: String = ""
)

@Entity(tableName = "salary_entries")
data class SalaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val year: Int,
    val month: Int, // 1..12
    val basicPay: Double,
    val daPercent: Double,
    val hraPercent: Double,
    val taAmount: Double = 3600.0,
    val medicalAllowance: Double = 1000.0,
    val employeeNpsPercent: Double = 10.0,
    val employerNpsPercent: Double = 14.0,
    val taxAndOtherDeductions: Double = 0.0,
    val slipImagePath: String? = null,
    val notes: String = "",
    val profileTag: String = "Personal"
)

@Entity(tableName = "da_arrears")
data class DaArrearEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventTitle: String,
    val monthsCovered: Int,
    val basicPayBasis: Double,
    val receivedDaPercent: Double,
    val announcedDaPercent: Double,
    val status: String = "PENDING", // PENDING, CREDITED
    val creditDateMillis: Long = System.currentTimeMillis(),
    val employeeNpsPercent: Double = 10.0,
    val employerNpsPercent: Double = 14.0
)

@Entity(tableName = "insurance_policies")
data class InsurancePolicyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val policyType: String, // HEALTH, TERM_LIFE, VEHICLE, GENERAL
    val insurerName: String,
    val planName: String,
    val policyNumber: String,
    val sumAssured: Double,
    val premiumAmount: Double,
    val premiumFrequency: String = "ANNUAL", // ANNUAL, HALF_YEARLY, QUARTERLY, MONTHLY
    val nextRenewalMillis: Long,
    val coveredMember: String = "Self",
    val nomineeName: String = "",
    val nomineeRelation: String = "",
    val nomineeSharePercent: Int = 100,
    val policyImagePath: String? = null,
    val notes: String = "",
    val profileTag: String = "Personal"
)

@Entity(tableName = "lending_entries")
data class LendingEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val type: String, // LENT, BORROWED
    val principalAmount: Double,
    val repaidAmount: Double = 0.0,
    val interestRate: Double = 0.0,
    val isRupeesPer100Mode: Boolean = false,
    val startDateMillis: Long = System.currentTimeMillis(),
    val dueDateMillis: Long = 0L,
    val notes: String = ""
)
