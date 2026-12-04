package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.network.LiveMarketApi
import com.example.data.preferences.AppFontOption
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.security.ImageCompressionUtil
import com.example.data.security.LocalSnapshotInfo
import com.example.data.security.VaultCryptoManager
import com.example.domain.FinanceCalculators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class DhanVaultViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val prefsRepo = AppPreferencesRepository(application)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _isDecoyMode = MutableStateFlow(false)
    val isDecoyMode: StateFlow<Boolean> = _isDecoyMode.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSyncingLivePrices = MutableStateFlow(false)
    val isSyncingLivePrices: StateFlow<Boolean> = _isSyncingLivePrices.asStateFlow()

    private val _localSnapshots = MutableStateFlow<List<LocalSnapshotInfo>>(emptyList())
    val localSnapshots: StateFlow<List<LocalSnapshotInfo>> = _localSnapshots.asStateFlow()

    val rawBankAccounts: StateFlow<List<BankAccountEntity>> = db.bankAccountDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawTransactions: StateFlow<List<TransactionEntity>> = db.transactionDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = db.budgetDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawInvestments: StateFlow<List<InvestmentEntity>> = db.investmentDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawCryptoHoldings: StateFlow<List<CryptoHoldingEntity>> = db.cryptoDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salaryEntries: StateFlow<List<SalaryEntryEntity>> = db.salaryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val daArrears: StateFlow<List<DaArrearEntity>> = db.daArrearDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawInsurancePolicies: StateFlow<List<InsurancePolicyEntity>> = db.insuranceDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lendingEntries: StateFlow<List<LendingEntryEntity>> = db.lendingDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Profile & Family-filtered views (and Decoy clean profile isolation)
    val bankAccounts: StateFlow<List<BankAccountEntity>> = combine(
        rawBankAccounts, preferences, isDecoyMode
    ) { list, prefs, decoy ->
        if (decoy) emptyList() else list.filter { matchesFilters(it.profileTag, it.familyMember, prefs) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = combine(
        rawTransactions, preferences, isDecoyMode
    ) { list, prefs, decoy ->
        if (decoy) emptyList() else list.filter { matchesFilters(it.profileTag, it.familyMember, prefs) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val investments: StateFlow<List<InvestmentEntity>> = combine(
        rawInvestments, preferences, isDecoyMode
    ) { list, prefs, decoy ->
        if (decoy) emptyList() else list.filter { matchesFilters(it.profileTag, it.familyMember, prefs) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cryptoHoldings: StateFlow<List<CryptoHoldingEntity>> = combine(
        rawCryptoHoldings, preferences, isDecoyMode
    ) { list, prefs, decoy ->
        if (decoy) emptyList() else list.filter { matchesFilters(it.profileTag, it.familyMember, prefs) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val insurancePolicies: StateFlow<List<InsurancePolicyEntity>> = combine(
        rawInsurancePolicies, preferences, isDecoyMode
    ) { list, prefs, decoy ->
        if (decoy) emptyList() else list.filter { matchesFilters(it.profileTag, it.coveredMember, prefs) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshLocalSnapshots()
    }

    private fun matchesFilters(profile: String, member: String, prefs: UserPreferences): Boolean {
        val profileOk = prefs.activeProfile == "All" || profile.equals(prefs.activeProfile, ignoreCase = true)
        val memberOk = prefs.activeFamilyMember == "All" || member.equals(prefs.activeFamilyMember, ignoreCase = true)
        return profileOk && memberOk
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    // --- PIN Lock & Decoy ---
    fun verifyPin(pin: String): Boolean {
        val prefs = preferences.value
        val hash = VaultCryptoManager.hashPin(pin)
        return when {
            prefs.pinHash.isNotEmpty() && hash == prefs.pinHash -> {
                _isDecoyMode.value = false
                _isUnlocked.value = true
                true
            }
            prefs.decoyPinHash.isNotEmpty() && hash == prefs.decoyPinHash -> {
                _isDecoyMode.value = true
                _isUnlocked.value = true
                true
            }
            else -> false
        }
    }

    fun lockNow() {
        if (preferences.value.isAppLockEnabled) {
            _isUnlocked.value = false
        }
    }

    fun saveAppLockConfig(enabled: Boolean, primaryPin: String, decoyPin: String) {
        viewModelScope.launch {
            if (enabled && primaryPin.length < 4) {
                showMessage("Primary PIN must be at least 4 digits.")
                return@launch
            }
            val pHash = if (enabled) VaultCryptoManager.hashPin(primaryPin) else ""
            val dHash = if (enabled && decoyPin.length >= 4) VaultCryptoManager.hashPin(decoyPin) else ""
            prefsRepo.saveAppLock(enabled, pHash, dHash)
            _isUnlocked.value = true
            _isDecoyMode.value = false
            showMessage(if (enabled) "App PIN Lock enabled." else "App PIN Lock disabled.")
        }
    }

    // --- Preferences & Theme Studio ---
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setFontOption(font: AppFontOption) = viewModelScope.launch { prefsRepo.setFontOption(font) }
    fun setAccentColor(argb: Int) = viewModelScope.launch { prefsRepo.setAccentColor(argb) }
    fun togglePrivacyMode() = viewModelScope.launch {
        prefsRepo.togglePrivacyMasked(!preferences.value.isPrivacyMasked)
    }
    fun setActiveProfile(profile: String) = viewModelScope.launch { prefsRepo.setActiveProfile(profile) }
    fun setActiveFamilyMember(member: String) = viewModelScope.launch { prefsRepo.setActiveFamilyMember(member) }
    fun setFiscalYearMode(isAprMar: Boolean) = viewModelScope.launch { prefsRepo.setFiscalYearMode(isAprMar) }
    fun setModuleToggle(key: String, enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setModuleToggle(key, enabled)
    }
    fun clearSuggestionHistory() = viewModelScope.launch {
        prefsRepo.clearSuggestionHistory()
        showMessage("Auto-suggestion history cleared.")
    }

    // --- Attachments ---
    suspend fun compressAttachment(uri: Uri, prefix: String): String? {
        return ImageCompressionUtil.compressAndSaveUri(getApplication(), uri, prefix)
    }

    // --- Bank Accounts ---
    fun saveBankAccount(account: BankAccountEntity) = viewModelScope.launch {
        db.bankAccountDao().upsert(account)
        showMessage("${account.bankName} account saved.")
    }

    fun deleteBankAccount(id: Long) = viewModelScope.launch {
        db.bankAccountDao().deleteById(id)
        showMessage("Account deleted.")
    }

    // --- Transactions ---
    fun saveTransaction(tx: TransactionEntity, isEdit: Boolean = false) = viewModelScope.launch {
        db.transactionDao().upsert(tx)
        if (!isEdit) {
            when (tx.type) {
                "EXPENSE" -> if (tx.accountId > 0) db.bankAccountDao().adjustBalance(tx.accountId, -tx.amount)
                "INCOME" -> if (tx.accountId > 0) db.bankAccountDao().adjustBalance(tx.accountId, tx.amount)
                "TRANSFER" -> {
                    if (tx.accountId > 0) db.bankAccountDao().adjustBalance(tx.accountId, -tx.amount)
                    if (tx.toAccountId > 0) db.bankAccountDao().adjustBalance(tx.toAccountId, tx.amount)
                }
            }
        }
        showMessage("${tx.type.lowercase().replaceFirstChar { it.uppercase() }} saved.")
    }

    fun deleteTransaction(tx: TransactionEntity) = viewModelScope.launch {
        db.transactionDao().deleteById(tx.id)
        when (tx.type) {
            "EXPENSE" -> if (tx.accountId > 0) db.bankAccountDao().adjustBalance(tx.accountId, tx.amount)
            "INCOME" -> if (tx.accountId > 0) db.bankAccountDao().adjustBalance(tx.accountId, -tx.amount)
            "TRANSFER" -> {
                if (tx.accountId > 0) db.bankAccountDao().adjustBalance(tx.accountId, tx.amount)
                if (tx.toAccountId > 0) db.bankAccountDao().adjustBalance(tx.toAccountId, -tx.amount)
            }
        }
        showMessage("Transaction deleted and account balance adjusted.")
    }

    fun saveBudget(category: String, limit: Double) = viewModelScope.launch {
        val existing = budgets.value.find { it.category.equals(category, ignoreCase = true) }
        db.budgetDao().upsert(
            BudgetEntity(
                id = existing?.id ?: 0,
                category = category,
                monthlyLimit = limit,
                profileTag = preferences.value.activeProfile.takeIf { it != "All" } ?: "Personal"
            )
        )
        showMessage("Budget set for $category.")
    }

    fun deleteBudget(id: Long) = viewModelScope.launch {
        db.budgetDao().deleteById(id)
    }

    // --- CSV & PDF Import / Export ---
    fun exportCsvToUri(uri: Uri, onlyExpenses: Boolean = false) = viewModelScope.launch {
        runCatching {
            val list = if (onlyExpenses) {
                transactions.value.filter { it.type == "EXPENSE" }
            } else {
                transactions.value
            }
            val accMap = rawBankAccounts.value.associateBy { it.id }
            com.example.data.export.ExportImportManager.exportTransactionsToCsv(
                context = getApplication(),
                uri = uri,
                transactions = list,
                accountsById = accMap
            )
        }.onSuccess { count ->
            showMessage("Exported $count ${if (onlyExpenses) "expense" else "ledger"} entries to CSV.")
        }.onFailure {
            showMessage("CSV export failed: ${it.message}")
        }
    }

    fun exportPdfToUri(uri: Uri, onlyExpenses: Boolean = false) = viewModelScope.launch {
        runCatching {
            val list = if (onlyExpenses) {
                transactions.value.filter { it.type == "EXPENSE" }
            } else {
                transactions.value
            }
            val accMap = rawBankAccounts.value.associateBy { it.id }
            com.example.data.export.ExportImportManager.exportTransactionsToPdf(
                context = getApplication(),
                uri = uri,
                reportTitle = if (onlyExpenses) "Expense Statement" else "Full Ledger Statement",
                transactions = list,
                accountsById = accMap
            )
        }.onSuccess { count ->
            showMessage("Exported $count entries to PDF report.")
        }.onFailure {
            showMessage("PDF export failed: ${it.message}")
        }
    }

    // --- CSV Importer ---
    fun importCsvFromUri(
        uri: Uri,
        targetAccountId: Long,
        dateCol: Int,
        descCol: Int,
        debitCol: Int,
        creditCol: Int
    ) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val text = getApplication<Application>().contentResolver
                    .openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("Could not read CSV file.")
                val existing = db.transactionDao().getAllOnce()
                val (newTxs, skipped) = FinanceCalculators.parseCsvTransactions(
                    csvText = text,
                    existing = existing,
                    targetAccountId = targetAccountId,
                    dateCol = dateCol,
                    descCol = descCol,
                    debitCol = debitCol,
                    creditCol = creditCol
                )
                if (newTxs.isNotEmpty()) {
                    db.transactionDao().upsertAll(newTxs)
                }
                newTxs.size to skipped
            }
        }
        result.onSuccess { (added, skipped) ->
            showMessage("Imported $added entries ($skipped duplicates skipped).")
        }.onFailure {
            showMessage("CSV import failed: ${it.message}")
        }
    }

    // --- Investments (FD, Bonds, Stocks, Mutual Funds, Gold, Real Estate) ---
    fun saveInvestment(investment: InvestmentEntity) = viewModelScope.launch {
        db.investmentDao().upsert(investment)
        showMessage("${investment.name} saved.")
    }

    fun deleteInvestment(id: Long) = viewModelScope.launch {
        db.investmentDao().deleteById(id)
        showMessage("Investment removed.")
    }

    fun syncMutualFundNavs() = viewModelScope.launch {
        if (!preferences.value.enableLiveApiSync) {
            showMessage("Live API Sync is disabled in Settings.")
            return@launch
        }
        val mfs = db.investmentDao().getAllOnce().filter {
            it.assetClass == "MUTUAL_FUND" && it.tickerOrSchemeCode.isNotBlank()
        }
        if (mfs.isEmpty()) {
            showMessage("Add a Mutual Fund with an AMFI scheme code (e.g. 122639) to sync NAV.")
            return@launch
        }
        _isSyncingLivePrices.value = true
        var updatedCount = 0
        for (mf in mfs) {
            LiveMarketApi.fetchMutualFundNav(mf.tickerOrSchemeCode).onSuccess { quote ->
                if (quote.nav > 0.0) {
                    val newVal = if (mf.units > 0.0) mf.units * quote.nav else mf.currentValue
                    db.investmentDao().update(
                        mf.copy(
                            currentUnitPrice = quote.nav,
                            currentValue = newVal
                        )
                    )
                    updatedCount++
                }
            }
        }
        _isSyncingLivePrices.value = false
        showMessage(if (updatedCount > 0) "Synced live AMFI NAV for $updatedCount fund(s)." else "Could not reach MFapi.in. Check internet.")
    }

    // --- Crypto Wallets & Real-Time Price Sync ---
    fun saveCryptoHolding(holding: CryptoHoldingEntity) = viewModelScope.launch {
        db.cryptoDao().upsert(holding)
        showMessage("${holding.symbol} holding saved.")
        if (preferences.value.enableLiveApiSync) {
            syncLiveCryptoPrices(silentIfEmpty = true)
        }
    }

    fun deleteCryptoHolding(id: Long) = viewModelScope.launch {
        db.cryptoDao().deleteById(id)
        showMessage("Crypto holding removed.")
    }

    fun syncLiveCryptoPrices(silentIfEmpty: Boolean = false) = viewModelScope.launch {
        if (!preferences.value.enableLiveApiSync) {
            if (!silentIfEmpty) showMessage("Live Crypto API Sync is OFF in Settings.")
            return@launch
        }
        val holdings = db.cryptoDao().getAllOnce()
        if (holdings.isEmpty()) {
            if (!silentIfEmpty) showMessage("Add a crypto holding first to track live prices.")
            return@launch
        }
        _isSyncingLivePrices.value = true
        val ids = holdings.map { it.coinId }.distinct()
        LiveMarketApi.fetchCryptoPrices(ids).onSuccess { quotes ->
            val now = System.currentTimeMillis()
            var updated = 0
            for (h in holdings) {
                val q = quotes[h.coinId.lowercase()] ?: continue
                db.cryptoDao().update(
                    h.copy(
                        currentPriceInr = q.priceInr,
                        currentPriceUsd = q.priceUsd,
                        change24hPercent = q.change24hPercent,
                        lastSyncedMillis = now
                    )
                )
                updated++
            }
            showMessage("Live crypto prices updated for $updated holding(s).")
        }.onFailure { err ->
            showMessage("Live price sync failed: ${err.message}")
        }
        _isSyncingLivePrices.value = false
    }

    // --- Salary, Editable Period Generator, Bulk DA/HRA & DA Arrears ---
    fun generateSalaryPeriod(
        startYear: Int,
        startMonth: Int,
        endYear: Int,
        endMonth: Int,
        startingBasic: Double,
        daPercent: Double,
        hraPercent: Double,
        taAmount: Double,
        medicalAllowance: Double,
        incrementMonth: Int, // 1..12 (e.g. 7 for July)
        incrementPercent: Double
    ) = viewModelScope.launch {
        val existingMap = db.salaryDao().getAllOnce().associateBy { it.year to it.month }
        var curYear = startYear
        var curMonth = startMonth
        var runningBasic = startingBasic
        val toInsert = mutableListOf<SalaryEntryEntity>()
        var safetyCounter = 0

        while ((curYear < endYear || (curYear == endYear && curMonth <= endMonth)) && safetyCounter < 480) {
            val isStart = (curYear == startYear && curMonth == startMonth)
            if (!isStart && curMonth == incrementMonth && incrementPercent > 0.0) {
                // Standard govt pay matrix rounds nearest ₹100
                runningBasic = (kotlin.math.round((runningBasic * (1.0 + incrementPercent / 100.0)) / 100.0) * 100.0)
            }
            val existing = existingMap[curYear to curMonth]
            if (existing == null) {
                toInsert.add(
                    SalaryEntryEntity(
                        year = curYear,
                        month = curMonth,
                        basicPay = runningBasic,
                        daPercent = daPercent,
                        hraPercent = hraPercent,
                        taAmount = taAmount,
                        medicalAllowance = medicalAllowance
                    )
                )
            } else {
                runningBasic = existing.basicPay
            }

            curMonth++
            if (curMonth > 12) {
                curMonth = 1
                curYear++
            }
            safetyCounter++
        }
        if (toInsert.isNotEmpty()) {
            db.salaryDao().upsertAll(toInsert)
        }
        showMessage("Generated ${toInsert.size} new salary month(s) while preserving existing slips.")
    }

    fun saveSalaryEntry(entry: SalaryEntryEntity) = viewModelScope.launch {
        db.salaryDao().upsert(entry)
        showMessage("Salary row for ${FinanceCalculators.formatMonthYear(entry.year, entry.month)} saved.")
    }

    fun deleteSalaryEntry(id: Long) = viewModelScope.launch {
        db.salaryDao().deleteById(id)
    }

    fun bulkUpdateSalaryRates(fromYear: Int, fromMonth: Int, newDa: Double?, newHra: Double?) = viewModelScope.launch {
        if (newDa != null) db.salaryDao().bulkUpdateDaFrom(fromYear, fromMonth, newDa)
        if (newHra != null) db.salaryDao().bulkUpdateHraFrom(fromYear, fromMonth, newHra)
        showMessage("Bulk updated salary ledger from ${FinanceCalculators.formatMonthYear(fromYear, fromMonth)} onward.")
    }

    fun saveDaArrear(arrear: DaArrearEntity) = viewModelScope.launch {
        db.daArrearDao().upsert(arrear)
        showMessage("DA Arrear record saved.")
    }

    fun deleteDaArrear(id: Long) = viewModelScope.launch {
        db.daArrearDao().deleteById(id)
    }

    // --- Insurance Policies & Lending ---
    fun saveInsurancePolicy(policy: InsurancePolicyEntity) = viewModelScope.launch {
        db.insuranceDao().upsert(policy)
        showMessage("${policy.insurerName} policy saved to Insurance Vault.")
    }

    fun deleteInsurancePolicy(id: Long) = viewModelScope.launch {
        db.insuranceDao().deleteById(id)
        showMessage("Policy removed.")
    }

    fun saveLendingEntry(entry: LendingEntryEntity) = viewModelScope.launch {
        db.lendingDao().upsert(entry)
        showMessage("Lending record updated.")
    }

    fun deleteLendingEntry(id: Long) = viewModelScope.launch {
        db.lendingDao().deleteById(id)
    }

    // --- AES-256 Encrypted Backup & Restore ---
    fun refreshLocalSnapshots() {
        _localSnapshots.value = VaultCryptoManager.listLocalSnapshots(getApplication())
    }

    fun createLocalEncryptedSnapshot(password: String) = viewModelScope.launch {
        runCatching {
            VaultCryptoManager.saveLocalEncryptedSnapshot(getApplication(), db, password)
        }.onSuccess { info ->
            prefsRepo.recordBackupMetadata(info.sizeBytes, "Local Encrypted Snapshot")
            refreshLocalSnapshots()
            showMessage("AES-256 encrypted snapshot saved (${info.sizeBytes / 1024} KB).")
        }.onFailure {
            showMessage("Encryption failed: ${it.message}")
        }
    }

    fun exportEncryptedBackupToUri(uri: Uri, password: String) = viewModelScope.launch {
        runCatching {
            VaultCryptoManager.exportEncryptedToUri(getApplication(), db, uri, password)
        }.onSuccess { bytes ->
            prefsRepo.recordBackupMetadata(bytes, "Google Drive / External Vault")
            showMessage("AES-256 encrypted backup exported (${bytes / 1024} KB).")
        }.onFailure {
            showMessage("Backup export failed: ${it.message}")
        }
    }

    fun restoreEncryptedFromUri(uri: Uri, password: String) = viewModelScope.launch {
        runCatching {
            VaultCryptoManager.restoreFromUri(getApplication(), db, uri, password)
        }.onSuccess { count ->
            showMessage("Decrypted & restored $count records successfully.")
        }.onFailure {
            showMessage("Restore failed — verify backup password/PIN.")
        }
    }

    fun restoreFromLocalSnapshot(filePath: String, password: String) = viewModelScope.launch {
        runCatching {
            val bytes = withContext(Dispatchers.IO) { File(filePath).readBytes() }
            VaultCryptoManager.restoreFromEncryptedBytes(getApplication(), db, bytes, password)
        }.onSuccess { count ->
            showMessage("Snapshot decrypted & restored ($count records).")
        }.onFailure {
            showMessage("Decryption failed — wrong backup password/PIN.")
        }
    }

    fun deleteLocalSnapshot(filePath: String) {
        File(filePath).delete()
        refreshLocalSnapshots()
        showMessage("Snapshot deleted.")
    }
}
