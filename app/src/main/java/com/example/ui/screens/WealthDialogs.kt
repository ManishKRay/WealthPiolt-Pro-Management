package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.network.LiveMarketApi
import com.example.domain.FinanceCalculators
import com.example.domain.IndianBanks
import com.example.ui.components.BankLogoBadge
import com.example.ui.components.CleanTabStrip
import com.example.ui.components.FullBoxThemedDialog
import com.example.ui.theme.GainGreen

@Composable
fun AddEditBankDialog(
    existing: BankAccountEntity?,
    initialAccountType: String = "SAVINGS",
    defaultProfile: String,
    defaultMember: String,
    onSave: (BankAccountEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val accountTypes = listOf("SAVINGS", "CURRENT", "APP_WALLET", "CREDIT_CARD", "CASH")
    var accountType by remember { mutableStateOf(existing?.accountType ?: initialAccountType) }
    var bankCode by remember {
        mutableStateOf(
            existing?.bankCode ?: if (initialAccountType == "APP_WALLET") "PAYTM" else if (initialAccountType == "CASH") "CASH" else "SBI"
        )
    }
    var bankName by remember {
        mutableStateOf(existing?.bankName ?: IndianBanks.findByCode(bankCode).name)
    }
    var label by remember {
        mutableStateOf(
            existing?.accountLabel ?: if (initialAccountType == "APP_WALLET") "Paytm Wallet" else "Primary Savings"
        )
    }
    var last4 by remember { mutableStateOf(existing?.last4Digits ?: "") }
    var balanceText by remember { mutableStateOf(existing?.balance?.toString() ?: "") }
    var creditLimitText by remember { mutableStateOf(existing?.creditLimit?.toString() ?: "") }
    var slabsSpec by remember { mutableStateOf(existing?.interestSlabsSpec ?: IndianBanks.findByCode(bankCode).defaultSlabsSpec) }
    var nomineeName by remember { mutableStateOf(existing?.nomineeName ?: "") }
    var nomineeRelation by remember { mutableStateOf(existing?.nomineeRelation ?: "") }
    var familyMember by remember { mutableStateOf(existing?.familyMember ?: defaultMember) }

    val orderedPresets = remember(accountType) {
        if (accountType == "APP_WALLET") {
            IndianBanks.presets.filter { it.code in IndianBanks.walletCodes } +
                IndianBanks.presets.filterNot { it.code in IndianBanks.walletCodes }
        } else {
            IndianBanks.presets
        }
    }

    FullBoxThemedDialog(
        title = if (existing == null) "Add Bank / App Wallet / Card" else "Edit Account / Wallet",
        subtitle = "Track bank balances, App Wallets (Paytm, Amazon Pay, UPI Lite) & progressive interest slabs",
        onDismiss = onDismiss,
        confirmLabel = "Save Account",
        confirmTestTag = "save_bank_btn",
        onConfirm = {
            onSave(
                BankAccountEntity(
                    id = existing?.id ?: 0,
                    bankCode = bankCode,
                    bankName = bankName.ifBlank { "Account" },
                    accountLabel = label.ifBlank { bankName.ifBlank { "Account" } },
                    last4Digits = last4,
                    accountType = accountType,
                    balance = balanceText.toDoubleOrNull() ?: 0.0,
                    creditLimit = creditLimitText.toDoubleOrNull() ?: 0.0,
                    interestSlabsSpec = if (accountType == "SAVINGS") slabsSpec.ifBlank { "MAX:3.0" } else "MAX:0.0",
                    profileTag = existing?.profileTag ?: defaultProfile,
                    familyMember = familyMember,
                    nomineeName = nomineeName,
                    nomineeRelation = nomineeRelation
                )
            )
        },
        deleteLabel = if (existing != null) "Delete" else null,
        onDelete = if (existing != null) { { onDelete(existing.id) } } else null
    ) {
        Text("Account / Wallet Type", style = MaterialTheme.typography.labelLarge)
        CleanTabStrip(
            tabs = listOf("Savings", "Current", "App Wallet", "Card", "Cash"),
            selectedIndex = accountTypes.indexOf(accountType).coerceAtLeast(0),
            onSelect = { idx ->
                val newType = accountTypes[idx]
                accountType = newType
                if (existing == null) {
                    if (newType == "APP_WALLET" && bankCode !in IndianBanks.walletCodes) {
                        val p = IndianBanks.findByCode("PAYTM")
                        bankCode = p.code
                        bankName = p.name
                        label = p.name
                        slabsSpec = p.defaultSlabsSpec
                    } else if (newType == "CASH") {
                        val p = IndianBanks.findByCode("CASH")
                        bankCode = p.code
                        bankName = p.name
                        label = "Cash in Hand"
                    }
                }
            },
            scrollable = true
        )

        Text(
            if (accountType == "APP_WALLET") "Select App Wallet" else "Select Bank / Provider (Logo shown above card)",
            style = MaterialTheme.typography.labelLarge
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(orderedPresets) { preset ->
                FilterChip(
                    selected = bankCode == preset.code,
                    onClick = {
                        bankCode = preset.code
                        bankName = preset.name
                        if (existing == null) {
                            slabsSpec = preset.defaultSlabsSpec
                            if (preset.code in IndianBanks.walletCodes) {
                                accountType = "APP_WALLET"
                                label = preset.name
                            }
                        }
                    },
                    leadingIcon = { BankLogoBadge(preset.code, size = 22.dp) },
                    label = { Text(preset.shortLabel) }
                )
            }
        }

        if (bankCode == "CUSTOM" || bankCode == "APP_WALLET") {
            OutlinedTextField(
                bankName,
                { bankName = it },
                label = { Text(if (bankCode == "APP_WALLET") "App Wallet Name (e.g. GPay / Mobikwik)" else "Custom Bank Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        OutlinedTextField(label, { label = it }, label = { Text("Account / Wallet Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = balanceText,
                onValueChange = { balanceText = it.filter { c -> c.isDigit() || c == '.' || c == '-' } },
                label = { Text(if (accountType == "CREDIT_CARD") "Unbilled Due (₹)" else "Balance (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1.4f).testTag("bank_balance_input")
            )
            OutlinedTextField(
                value = last4,
                onValueChange = { last4 = it.filter(Char::isDigit).take(4) },
                label = { Text("Last 4") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.8f)
            )
        }

        if (accountType == "CREDIT_CARD") {
            OutlinedTextField(
                value = creditLimitText,
                onValueChange = { creditLimitText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Credit Limit (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (accountType == "SAVINGS") {
            OutlinedTextField(
                value = slabsSpec,
                onValueChange = { slabsSpec = it },
                label = { Text("Progressive Slabs (upto:rate%;...;MAX:rate%)") },
                supportingText = { Text("Example: 100000:2.5;500000:3.5;MAX:5.0") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(nomineeName, { nomineeName = it }, label = { Text("Nominee") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(nomineeRelation, { nomineeRelation = it }, label = { Text("Relation") }, singleLine = true, modifier = Modifier.weight(1f))
        }

        Text("Family Member Tag", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("Self", "Spouse", "Parents", "Children")) { m ->
                FilterChip(selected = familyMember == m, onClick = { familyMember = m }, label = { Text(m) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditInvestmentDialog(
    initialClass: String,
    existing: InvestmentEntity?,
    bankAccounts: List<BankAccountEntity>,
    defaultProfile: String,
    defaultMember: String,
    onSave: (InvestmentEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val classes = listOf("FD", "BOND", "MUTUAL_FUND", "STOCK", "GOLD_SILVER", "REAL_ESTATE")
    val classLabels = listOf("FD", "Bond", "Mutual Fund", "Stock", "Gold", "Real Estate")
    var assetClass by remember { mutableStateOf(existing?.assetClass ?: initialClass) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var bankCode by remember { mutableStateOf(existing?.bankOrInstitutionCode ?: "SBI") }
    var bankName by remember { mutableStateOf(existing?.bankOrInstitutionName ?: "State Bank of India") }
    var linkedAccId by remember { mutableLongStateOf(existing?.linkedBankAccountId ?: 0L) }
    var tickerOrScheme by remember { mutableStateOf(existing?.tickerOrSchemeCode ?: "") }
    var investedText by remember { mutableStateOf(existing?.investedAmount?.toString() ?: "") }
    var currentValText by remember { mutableStateOf(existing?.currentValue?.toString() ?: "") }
    var unitsText by remember { mutableStateOf(existing?.units?.toString() ?: "") }
    var rateText by remember { mutableStateOf(existing?.interestRate?.toString() ?: "7.25") }

    val initialStartMillis = existing?.startDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
    val initialMonths = remember(existing) {
        if (existing != null && existing.maturityDateMillis > existing.startDateMillis) {
            val days = ((existing.maturityDateMillis - existing.startDateMillis) / (24L * 3600L * 1000L)).coerceAtLeast(30L)
            ((days + 15L) / 30L).toInt().coerceAtLeast(1).toString()
        } else "12"
    }
    var startDateMillis by remember { mutableLongStateOf(initialStartMillis) }
    var startDateText by remember { mutableStateOf(FinanceCalculators.formatDateDdMmYyyy(initialStartMillis)) }
    var showStartDatePicker by remember { mutableStateOf(false) }

    var tenureMonthsText by remember { mutableStateOf(initialMonths) }
    var compounding by remember { mutableStateOf(existing?.compoundingFrequency ?: "QUARTERLY") }
    var sipText by remember { mutableStateOf(existing?.monthlySipAmount?.toString() ?: "") }
    var rentalText by remember { mutableStateOf(existing?.monthlyRentalIncome?.toString() ?: "") }
    var nomineeName by remember { mutableStateOf(existing?.nomineeName ?: "") }
    var familyMember by remember { mutableStateOf(existing?.familyMember ?: defaultMember) }

    val resolvedStartMillis = FinanceCalculators.parseDateDdMmYyyy(startDateText) ?: startDateMillis
    val resolvedTenureMonths = (tenureMonthsText.toIntOrNull() ?: 12).coerceAtLeast(1)
    val computedMaturityMillis = FinanceCalculators.addCalendarMonths(resolvedStartMillis, resolvedTenureMonths)

    FullBoxThemedDialog(
        title = if (existing == null) "Add Investment" else "Edit Investment",
        subtitle = "Track FDs with Start Date, Bonds, Mutual Funds, Stocks, Gold & Real Estate",
        onDismiss = onDismiss,
        confirmLabel = "Save Investment",
        onConfirm = {
            val start = FinanceCalculators.parseDateDdMmYyyy(startDateText) ?: startDateMillis
            val tenureMonths = (tenureMonthsText.toIntOrNull() ?: 12).coerceAtLeast(1)
            val maturity = if (assetClass == "FD" || assetClass == "BOND") {
                FinanceCalculators.addCalendarMonths(start, tenureMonths)
            } else 0L
            val invAmt = investedText.toDoubleOrNull() ?: 0.0
            onSave(
                InvestmentEntity(
                    id = existing?.id ?: 0,
                    assetClass = assetClass,
                    name = name.ifBlank { "$bankName $assetClass" },
                    bankOrInstitutionCode = bankCode,
                    bankOrInstitutionName = bankName,
                    linkedBankAccountId = linkedAccId,
                    tickerOrSchemeCode = tickerOrScheme.trim(),
                    investedAmount = invAmt,
                    currentValue = currentValText.toDoubleOrNull() ?: invAmt,
                    units = unitsText.toDoubleOrNull() ?: 0.0,
                    interestRate = rateText.toDoubleOrNull() ?: 7.0,
                    compoundingFrequency = compounding,
                    startDateMillis = start,
                    maturityDateMillis = maturity,
                    monthlySipAmount = sipText.toDoubleOrNull() ?: 0.0,
                    monthlyRentalIncome = rentalText.toDoubleOrNull() ?: 0.0,
                    profileTag = existing?.profileTag ?: defaultProfile,
                    familyMember = familyMember,
                    nomineeName = nomineeName
                )
            )
        },
        deleteLabel = if (existing != null) "Delete" else null,
        onDelete = if (existing != null) { { onDelete(existing.id) } } else null
    ) {
        Text("Investment Type", style = MaterialTheme.typography.labelLarge)
        CleanTabStrip(
            tabs = classLabels,
            selectedIndex = classes.indexOf(assetClass).coerceAtLeast(0),
            onSelect = { assetClass = classes[it] },
            scrollable = true
        )

        OutlinedTextField(name, { name = it }, label = { Text("Investment / Scheme / Bond Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Text("Where Held (Bank / Institution)", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(IndianBanks.presets) { preset ->
                FilterChip(
                    selected = bankCode == preset.code,
                    onClick = { bankCode = preset.code; bankName = preset.name },
                    leadingIcon = { BankLogoBadge(preset.code, size = 20.dp) },
                    label = { Text(preset.shortLabel) }
                )
            }
        }

        if (bankAccounts.isNotEmpty() && (assetClass == "FD" || assetClass == "BOND")) {
            Text("Linked Bank Account", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(bankAccounts) { acc ->
                    FilterChip(
                        selected = linkedAccId == acc.id,
                        onClick = { linkedAccId = if (linkedAccId == acc.id) 0L else acc.id },
                        label = { Text("${acc.bankCode} • ${acc.accountLabel}") }
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = investedText,
                onValueChange = { investedText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text(if (assetClass == "FD" || assetClass == "BOND") "Principal (₹)" else "Invested (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            if (assetClass != "FD" && assetClass != "BOND") {
                OutlinedTextField(
                    value = currentValText,
                    onValueChange = { currentValText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Current Value (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (assetClass == "FD" || assetClass == "BOND") {
            // Explicit FD / Bond Start Date field + Calendar DatePicker button
            OutlinedTextField(
                value = startDateText,
                onValueChange = { raw ->
                    startDateText = raw
                    FinanceCalculators.parseDateDdMmYyyy(raw)?.let { startDateMillis = it }
                },
                label = { Text("FD / Bond Start Date (dd-MM-yyyy)") },
                supportingText = {
                    Text("Matures on ${FinanceCalculators.formatDateDdMmYyyy(computedMaturityMillis)}")
                },
                trailingIcon = {
                    IconButton(onClick = { showStartDatePicker = true }) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pick FD start date")
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("fd_start_date_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Interest % p.a.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tenureMonthsText,
                    onValueChange = { tenureMonthsText = it.filter(Char::isDigit) },
                    label = { Text("Tenure (Months)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            val freqs = listOf("QUARTERLY", "HALF_YEARLY", "YEARLY", "MONTHLY")
            CleanTabStrip(
                tabs = listOf("Quarterly", "Half-Yr", "Yearly", "Monthly"),
                selectedIndex = freqs.indexOf(compounding).coerceAtLeast(0),
                onSelect = { compounding = freqs[it] },
                scrollable = false
            )

            // Live Accrued Interest & Maturity Preview
            val principalVal = investedText.toDoubleOrNull() ?: 0.0
            val rateVal = rateText.toDoubleOrNull() ?: 0.0
            if (principalVal > 0.0) {
                val (matVal, curVal) = FinanceCalculators.calculateMaturityValue(
                    principal = principalVal,
                    annualRatePercent = rateVal,
                    compoundingFrequency = compounding,
                    startMillis = resolvedStartMillis,
                    maturityMillis = computedMaturityMillis
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Interest Earned Till Date: ${FinanceCalculators.formatInr((curVal - principalVal).coerceAtLeast(0.0), showDecimals = true)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = GainGreen
                        )
                        Text(
                            "Maturity Value (${FinanceCalculators.formatDateDdMmYyyy(computedMaturityMillis)}): ${FinanceCalculators.formatInr(matVal)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        } else if (assetClass == "MUTUAL_FUND" || assetClass == "STOCK") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tickerOrScheme,
                    onValueChange = { tickerOrScheme = it },
                    label = { Text(if (assetClass == "MUTUAL_FUND") "AMFI Code (e.g. 122639)" else "NSE Ticker") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unitsText,
                    onValueChange = { unitsText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Units / Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }
            if (assetClass == "MUTUAL_FUND") {
                OutlinedTextField(
                    value = sipText,
                    onValueChange = { sipText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Monthly SIP Amount (Optional ₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else if (assetClass == "REAL_ESTATE") {
            OutlinedTextField(
                value = rentalText,
                onValueChange = { rentalText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Monthly Rental Income (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        OutlinedTextField(nomineeName, { nomineeName = it }, label = { Text("Registered Nominee") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Text("Family Member Tag", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("Self", "Spouse", "Parents", "Children")) { m ->
                FilterChip(selected = familyMember == m, onClick = { familyMember = m }, label = { Text(m) })
            }
        }
    }

    if (showStartDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = resolvedStartMillis)
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { picked ->
                            startDateMillis = picked
                            startDateText = FinanceCalculators.formatDateDdMmYyyy(picked)
                        }
                        showStartDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun AddEditCryptoDialog(
    existing: CryptoHoldingEntity?,
    defaultProfile: String,
    defaultMember: String,
    onSave: (CryptoHoldingEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCoin by remember {
        mutableStateOf(
            LiveMarketApi.supportedCoins.find { it.first == existing?.coinId } ?: LiveMarketApi.supportedCoins.first()
        )
    }
    var walletName by remember { mutableStateOf(existing?.walletName ?: "MetaMask") }
    var publicAddress by remember { mutableStateOf(existing?.publicAddress ?: "") }
    var qtyText by remember { mutableStateOf(existing?.quantity?.toString() ?: "") }
    var avgBuyText by remember { mutableStateOf(existing?.avgBuyPriceInr?.toString() ?: "") }
    var stakingText by remember { mutableStateOf(existing?.stakingApy?.toString() ?: "") }
    var nominee by remember { mutableStateOf(existing?.nomineeName ?: "") }

    FullBoxThemedDialog(
        title = if (existing == null) "Add Crypto Holding" else "Edit Crypto Holding",
        subtitle = "Real-time INR & USD price tracking via CoinGecko",
        onDismiss = onDismiss,
        confirmLabel = "Save & Sync",
        onConfirm = {
            onSave(
                CryptoHoldingEntity(
                    id = existing?.id ?: 0,
                    coinId = selectedCoin.first,
                    symbol = selectedCoin.second,
                    coinName = selectedCoin.third,
                    walletName = walletName,
                    publicAddress = publicAddress.trim(),
                    quantity = qtyText.toDoubleOrNull() ?: 0.0,
                    avgBuyPriceInr = avgBuyText.toDoubleOrNull() ?: 0.0,
                    currentPriceInr = existing?.currentPriceInr ?: 0.0,
                    currentPriceUsd = existing?.currentPriceUsd ?: 0.0,
                    change24hPercent = existing?.change24hPercent ?: 0.0,
                    stakingApy = stakingText.toDoubleOrNull() ?: 0.0,
                    profileTag = existing?.profileTag ?: defaultProfile,
                    familyMember = existing?.familyMember ?: defaultMember,
                    nomineeName = nominee
                )
            )
        },
        deleteLabel = if (existing != null) "Delete" else null,
        onDelete = if (existing != null) { { onDelete(existing.id) } } else null
    ) {
        Text("Select Coin", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(LiveMarketApi.supportedCoins) { coin ->
                FilterChip(
                    selected = selectedCoin.first == coin.first,
                    onClick = { selectedCoin = coin },
                    label = { Text("${coin.second} • ${coin.third}") }
                )
            }
        }

        Text("Wallet / Exchange", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("MetaMask", "Trust Wallet", "Ledger", "Binance", "CoinDCX", "Phantom")) { w ->
                FilterChip(selected = walletName == w, onClick = { walletName = w }, label = { Text(w) })
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Quantity (${selectedCoin.second})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = avgBuyText,
                onValueChange = { avgBuyText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Avg Buy (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = publicAddress,
            onValueChange = { publicAddress = it },
            label = { Text("Watch-Only Public Address (Optional 0x.../bc1...)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = stakingText,
                onValueChange = { stakingText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Staking APY %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(nominee, { nominee = it }, label = { Text("Nominee") }, singleLine = true, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun AddLendingDialog(
    onSave: (LendingEntryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var person by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("LENT") }
    var principalText by remember { mutableStateOf("") }
    var repaidText by remember { mutableStateOf("0") }
    var rateText by remember { mutableStateOf("0") }
    var rupeesMode by remember { mutableStateOf(true) }

    FullBoxThemedDialog(
        title = "Personal Lending / Udhaar",
        subtitle = "Track money lent or borrowed with ₹ or % interest",
        onDismiss = onDismiss,
        confirmLabel = "Save Record",
        onConfirm = {
            onSave(
                LendingEntryEntity(
                    personName = person.ifBlank { "Contact" },
                    type = type,
                    principalAmount = principalText.toDoubleOrNull() ?: 0.0,
                    repaidAmount = repaidText.toDoubleOrNull() ?: 0.0,
                    interestRate = rateText.toDoubleOrNull() ?: 0.0,
                    isRupeesPer100Mode = rupeesMode
                )
            )
        }
    ) {
        CleanTabStrip(
            tabs = listOf("Money Lent", "Money Borrowed"),
            selectedIndex = if (type == "LENT") 0 else 1,
            onSelect = { type = if (it == 0) "LENT" else "BORROWED" },
            scrollable = false
        )
        OutlinedTextField(person, { person = it }, label = { Text("Person Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(principalText, { principalText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Principal (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(repaidText, { repaidText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Repaid (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(rateText, { rateText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(if (rupeesMode) "₹ / ₹100 / mo" else "% Annual") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            FilterChip(selected = rupeesMode, onClick = { rupeesMode = !rupeesMode }, label = { Text(if (rupeesMode) "₹ Mode" else "% Mode") })
        }
    }
}
