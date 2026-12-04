package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DaArrearEntity
import com.example.data.local.SalaryEntryEntity
import com.example.domain.FinanceCalculators
import com.example.ui.components.AttachmentViewerDialog
import com.example.ui.components.CleanTabStrip
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.FullBoxThemedDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.ui.viewmodel.DhanVaultViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.round

private enum class SalaryTab(val label: String) {
    LEDGER("Monthly Ledger"),
    EIGHTH_CPC("8th CPC Sim"),
    DA_ARREARS("DA Arrears"),
    TAX_LEAVE("Tax & Leave")
}

@Composable
fun SalaryScreen(viewModel: DhanVaultViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val salaryEntries by viewModel.salaryEntries.collectAsStateWithLifecycle()
    val daArrears by viewModel.daArrears.collectAsStateWithLifecycle()
    val masked = prefs.isPrivacyMasked

    var activeTab by remember { mutableStateOf(SalaryTab.LEDGER) }
    var filterFyOnly by remember { mutableStateOf(false) }
    var showPeriodDialog by remember { mutableStateOf(false) }
    var showBulkUpdateDialog by remember { mutableStateOf(false) }
    var editingSalary by remember { mutableStateOf<SalaryEntryEntity?>(null) }
    var showAddArrear by remember { mutableStateOf(false) }
    var viewingSlip by remember { mutableStateOf<Pair<String, String>?>(null) }

    val availableTabs = remember(prefs.enableEighthCpc) {
        SalaryTab.entries.filter { it != SalaryTab.EIGHTH_CPC || prefs.enableEighthCpc }
    }
    LaunchedEffect(availableTabs) {
        if (activeTab !in availableTabs) activeTab = SalaryTab.LEDGER
    }

    val nowCal = remember { Calendar.getInstance() }
    val currentFyStartYear = if (nowCal.get(Calendar.MONTH) >= Calendar.APRIL) nowCal.get(Calendar.YEAR) else nowCal.get(Calendar.YEAR) - 1

    val filteredSalaries = remember(salaryEntries, filterFyOnly) {
        if (!filterFyOnly) salaryEntries else salaryEntries.filter {
            (it.year == currentFyStartYear && it.month >= 4) || (it.year == currentFyStartYear + 1 && it.month <= 3)
        }
    }

    // Cumulative net map in chronological order
    val cumulativeNetById = remember(filteredSalaries) {
        var cum = 0.0
        val map = mutableMapOf<Long, Double>()
        filteredSalaries.sortedWith(compareBy<SalaryEntryEntity> { it.year }.thenBy { it.month }).forEach {
            cum += FinanceCalculators.computeSalary(it).netInHand
            map[it.id] = cum
        }
        map
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp)
    ) {
        item {
            CleanTabStrip(
                tabs = availableTabs.map { it.label },
                selectedIndex = availableTabs.indexOf(activeTab).coerceAtLeast(0),
                onSelect = { activeTab = availableTabs[it] },
                scrollable = true
            )
        }

        when (activeTab) {
            SalaryTab.LEDGER -> {
                val totalNet = filteredSalaries.sumOf { FinanceCalculators.computeSalary(it).netInHand }
                val totalGross = filteredSalaries.sumOf { FinanceCalculators.computeSalary(it).grossPay }
                val totalGovtNps = filteredSalaries.sumOf { FinanceCalculators.computeSalary(it).employerNps }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        if (filterFyOnly) "FY $currentFyStartYear–${(currentFyStartYear + 1) % 100} Net In-Hand"
                                        else "Entire Period Net In-Hand (${filteredSalaries.size} mo)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        FinanceCalculators.formatInr(totalNet, masked),
                                        style = MaterialTheme.typography.headlineMedium.merge(TabularNumberStyle),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                FilterChip(
                                    selected = filterFyOnly,
                                    onClick = { filterFyOnly = !filterFyOnly },
                                    label = { Text(if (filterFyOnly) "FY Only" else "All Years") }
                                )
                            }
                            Text(
                                "Gross: ${FinanceCalculators.compactInr(totalGross, masked)} • Employer NPS (14%): ${FinanceCalculators.compactInr(totalGovtNps, masked)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showPeriodDialog = true },
                                    modifier = Modifier.weight(1f).testTag("generate_salary_period_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Generate Period")
                                }
                                OutlinedButton(
                                    onClick = { showBulkUpdateDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Bulk DA / HRA")
                                }
                            }
                        }
                    }
                }

                if (filteredSalaries.isEmpty()) {
                    item {
                        EmptyVaultState(
                            icon = Icons.Rounded.WorkHistory,
                            title = "Build Your Editable Salary Ledger",
                            subtitle = "Choose any Start–End Month/Year with automatic 3% annual July/Jan increments, DA/HRA revisions, NPS tracking, and compressed Salary Slip screenshot attachments.",
                            actionLabel = "Generate Salary Period",
                            onAction = { showPeriodDialog = true }
                        )
                    }
                } else {
                    items(filteredSalaries, key = { it.id }) { row ->
                        SalaryMonthCard(
                            entry = row,
                            cumulativeNet = cumulativeNetById[row.id] ?: 0.0,
                            masked = masked,
                            onEdit = { editingSalary = row },
                            onViewSlip = { path -> viewingSlip = path to "Salary Slip ${FinanceCalculators.formatMonthYear(row.year, row.month)}" }
                        )
                    }
                }
            }

            SalaryTab.EIGHTH_CPC -> {
                item {
                    val latestBasic = salaryEntries.firstOrNull()?.basicPay ?: 56100.0
                    EighthCpcSimulatorCard(initialBasic = latestBasic, masked = masked)
                }
            }

            SalaryTab.DA_ARREARS -> {
                item {
                    Button(
                        onClick = { showAddArrear = true },
                        modifier = Modifier.fillMaxWidth().testTag("add_da_arrear_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Log DA Arrear Event")
                    }
                }
                if (daArrears.isEmpty()) {
                    item {
                        EmptyVaultState(
                            icon = Icons.Rounded.FactCheck,
                            title = "DA Arrear Audit Ledger",
                            subtitle = "Track DA hikes (e.g., 50% → 53%), months covered, gross arrear, 10% employee NPS deduction, net cash in-hand, and 14% employer NPS.",
                            actionLabel = "Add DA Arrear",
                            onAction = { showAddArrear = true }
                        )
                    }
                } else {
                    items(daArrears, key = { it.id }) { arrear ->
                        val comp = FinanceCalculators.computeDaArrear(arrear)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(arrear.eventTitle, style = MaterialTheme.typography.titleMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(
                                            text = arrear.status,
                                            color = if (arrear.status == "CREDITED") GainGreen else WarningAmber
                                        )
                                        IconButton(onClick = { viewModel.deleteDaArrear(arrear.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete arrear", tint = LossRed, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Text(
                                    "${arrear.monthsCovered} months • DA ${arrear.receivedDaPercent}% → ${arrear.announcedDaPercent}% (+${"%.1f".format(comp.daDiffPercent)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Gross: ${FinanceCalculators.formatInr(comp.grossArrear, masked)}", style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle))
                                    Text("10% NPS: -${FinanceCalculators.formatInr(comp.employeeNps, masked)}", style = MaterialTheme.typography.labelSmall, color = LossRed)
                                    Text("Net: ${FinanceCalculators.formatInr(comp.netCashInHand, masked)}", style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle), color = GainGreen)
                                }
                                Text(
                                    "14% Employer NPS Contribution: ${FinanceCalculators.formatInr(comp.employerNps, masked)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            SalaryTab.TAX_LEAVE -> {
                item {
                    val latestEntry = salaryEntries.firstOrNull()
                    val annualGross = latestEntry?.let { FinanceCalculators.computeSalary(it).grossPay * 12.0 } ?: 1_200_000.0
                    TaxAndLeaveCalculatorCard(
                        defaultAnnualGross = annualGross,
                        defaultBasic = latestEntry?.basicPay ?: 56100.0,
                        defaultDaPct = latestEntry?.daPercent ?: 53.0,
                        masked = masked
                    )
                }
            }
        }
    }

    if (showPeriodDialog) {
        GenerateSalaryPeriodDialog(
            onGenerate = { sy, sm, ey, em, basic, da, hra, ta, med, incM, incPct ->
                viewModel.generateSalaryPeriod(sy, sm, ey, em, basic, da, hra, ta, med, incM, incPct)
                showPeriodDialog = false
            },
            onDismiss = { showPeriodDialog = false }
        )
    }

    if (showBulkUpdateDialog) {
        BulkSalaryUpdateDialog(
            onApply = { y, m, da, hra ->
                viewModel.bulkUpdateSalaryRates(y, m, da, hra)
                showBulkUpdateDialog = false
            },
            onDismiss = { showBulkUpdateDialog = false }
        )
    }

    editingSalary?.let { row ->
        EditSalaryRowDialog(
            entry = row,
            viewModel = viewModel,
            onDismiss = { editingSalary = null }
        )
    }

    if (showAddArrear) {
        AddDaArrearDialog(
            defaultBasic = salaryEntries.firstOrNull()?.basicPay ?: 56100.0,
            onSave = { viewModel.saveDaArrear(it); showAddArrear = false },
            onDismiss = { showAddArrear = false }
        )
    }

    viewingSlip?.let { (path, title) ->
        AttachmentViewerDialog(imagePath = path, title = title, onDismiss = { viewingSlip = null })
    }
}

@Composable
private fun SalaryMonthCard(
    entry: SalaryEntryEntity,
    cumulativeNet: Double,
    masked: Boolean,
    onEdit: () -> Unit,
    onViewSlip: (String) -> Unit
) {
    val c = remember(entry) { FinanceCalculators.computeSalary(entry) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onEdit() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(FinanceCalculators.formatMonthYear(entry.year, entry.month), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Basic ${FinanceCalculators.formatInr(c.basicPay, masked)} • DA ${entry.daPercent}% • HRA ${entry.hraPercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        FinanceCalculators.formatInr(c.netInHand, masked),
                        style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                        color = GainGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Net In-Hand", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Gross: ${FinanceCalculators.compactInr(c.grossPay, masked)}", style = MaterialTheme.typography.labelSmall)
                Text("NPS(10%): -${FinanceCalculators.compactInr(c.employeeNps, masked)}", style = MaterialTheme.typography.labelSmall, color = LossRed)
                Text("CTC: ${FinanceCalculators.compactInr(c.totalCtc, masked)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Cum. Net: ${FinanceCalculators.compactInr(cumulativeNet, masked)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!entry.slipImagePath.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { onViewSlip(entry.slipImagePath) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Receipt, contentDescription = "View salary slip", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Salary Slip", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    Text("Tap to edit / attach slip", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun EighthCpcSimulatorCard(initialBasic: Double, masked: Boolean) {
    var basicText by remember { mutableStateOf(initialBasic.toLong().toString()) }
    var fitment by remember { mutableFloatStateOf(2.28f) }
    var revisedDa by remember { mutableStateOf("0") }
    var hraPct by remember { mutableStateOf("24") }

    val basic = basicText.toDoubleOrNull() ?: 0.0
    val newBasic = round((basic * fitment) / 100.0) * 100.0
    val daAmt = newBasic * ((revisedDa.toDoubleOrNull() ?: 0.0) / 100.0)
    val hraAmt = newBasic * ((hraPct.toDoubleOrNull() ?: 24.0) / 100.0)
    val newGross = newBasic + daAmt + hraAmt + 3600.0
    val empNps = (newBasic + daAmt) * 0.10
    val newNet = newGross - empNps

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Science, contentDescription = null, tint = GoldAccent)
                Text("8th Pay Commission What-If Simulator", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Sandbox projection — does not modify your real salary ledger.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = basicText,
                onValueChange = { basicText = it.filter(Char::isDigit) },
                label = { Text("Current 7th CPC Basic Pay (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Fitment Factor", style = MaterialTheme.typography.labelMedium)
                    Text("${"%.2f".format(fitment)}x", style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle), color = MaterialTheme.colorScheme.primary)
                }
                Slider(value = fitment, onValueChange = { fitment = it }, valueRange = 1.80f..3.00f)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1.92f, 2.28f, 2.57f, 2.86f).forEach { preset ->
                        FilterChip(selected = kotlin.math.abs(fitment - preset) < 0.02f, onClick = { fitment = preset }, label = { Text("${preset}x") })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(revisedDa, { revisedDa = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Revised DA %") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(hraPct, { hraPct = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("HRA % (X/Y/Z)") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Projected Basic Pay", style = MaterialTheme.typography.bodySmall)
                        Text(FinanceCalculators.formatInr(newBasic, masked), style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle), fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Projected Monthly Gross", style = MaterialTheme.typography.bodySmall)
                        Text(FinanceCalculators.formatInr(newGross, masked), style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Projected Net In-Hand (after 10% NPS)", style = MaterialTheme.typography.labelLarge)
                        Text(FinanceCalculators.formatInr(newNet, masked), style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle), color = GainGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TaxAndLeaveCalculatorCard(
    defaultAnnualGross: Double,
    defaultBasic: Double,
    defaultDaPct: Double,
    masked: Boolean
) {
    var annualGrossText by remember { mutableStateOf(defaultAnnualGross.toLong().toString()) }
    var oldDedText by remember { mutableStateOf("200000") }
    var elDaysText by remember { mutableStateOf("180") }
    var hplDaysText by remember { mutableStateOf("60") }

    val (oldTax, newTax) = FinanceCalculators.computeIndianIncomeTax(
        annualGrossText.toDoubleOrNull() ?: 0.0,
        oldDedText.toDoubleOrNull() ?: 0.0
    )
    val elDays = (elDaysText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 300.0)
    val hplDays = (hplDaysText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, (300.0 - elDays).coerceAtLeast(0.0))
    val emolument = defaultBasic * (1.0 + defaultDaPct / 100.0)
    val leaveEncashment = (emolument / 30.0) * elDays + (emolument / 60.0) * hplDays

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Old vs New Tax Regime (FY 25-26)", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(annualGrossText, { annualGrossText = it.filter(Char::isDigit) }, label = { Text("Annual Gross (₹)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(oldDedText, { oldDedText = it.filter(Char::isDigit) }, label = { Text("80C/80D/HRA (₹)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Old Regime Tax", style = MaterialTheme.typography.labelSmall)
                            Text(FinanceCalculators.formatInr(oldTax, masked), style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle), fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("New Regime Tax", style = MaterialTheme.typography.labelSmall)
                            Text(FinanceCalculators.formatInr(newTax, masked), style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                val winner = if (newTax <= oldTax) "New Regime saves ${FinanceCalculators.formatInr(oldTax - newTax, masked)}"
                else "Old Regime saves ${FinanceCalculators.formatInr(newTax - oldTax, masked)}"
                Text(winner, style = MaterialTheme.typography.labelLarge, color = GainGreen)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Retirement Leave Encashment (Max 300 Days)", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(elDaysText, { elDaysText = it.filter(Char::isDigit) }, label = { Text("EL Balance (Days)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(hplDaysText, { hplDaysText = it.filter(Char::isDigit) }, label = { Text("HPL Balance (Days)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Text(
                    "Estimated Encashment: ${FinanceCalculators.formatInr(leaveEncashment, masked)}",
                    style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                    color = GainGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun GenerateSalaryPeriodDialog(
    onGenerate: (Int, Int, Int, Int, Double, Double, Double, Double, Double, Int, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val curYear = Calendar.getInstance().get(Calendar.YEAR)
    var startYear by remember { mutableStateOf(curYear.toString()) }
    var startMonth by remember { mutableStateOf("1") }
    var endYear by remember { mutableStateOf(curYear.toString()) }
    var endMonth by remember { mutableStateOf("12") }
    var basic by remember { mutableStateOf("56100") }
    var da by remember { mutableStateOf("53") }
    var hra by remember { mutableStateOf("20") }
    var ta by remember { mutableStateOf("3600") }
    var med by remember { mutableStateOf("1000") }
    var incMonth by remember { mutableStateOf("7") }
    var incPct by remember { mutableStateOf("3") }

    FullBoxThemedDialog(
        title = "Generate / Extend Salary Period",
        subtitle = "Auto-applies annual increment while keeping existing slips intact",
        onDismiss = onDismiss,
        confirmLabel = "Generate Months",
        onConfirm = {
            onGenerate(
                startYear.toIntOrNull() ?: curYear,
                (startMonth.toIntOrNull() ?: 1).coerceIn(1, 12),
                endYear.toIntOrNull() ?: curYear,
                (endMonth.toIntOrNull() ?: 12).coerceIn(1, 12),
                basic.toDoubleOrNull() ?: 56100.0,
                da.toDoubleOrNull() ?: 53.0,
                hra.toDoubleOrNull() ?: 20.0,
                ta.toDoubleOrNull() ?: 3600.0,
                med.toDoubleOrNull() ?: 1000.0,
                (incMonth.toIntOrNull() ?: 7).coerceIn(1, 12),
                incPct.toDoubleOrNull() ?: 3.0
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(startYear, { startYear = it.filter(Char::isDigit).take(4) }, label = { Text("Start Year") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(startMonth, { startMonth = it.filter(Char::isDigit).take(2) }, label = { Text("Start Month") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(endYear, { endYear = it.filter(Char::isDigit).take(4) }, label = { Text("End Year") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(endMonth, { endMonth = it.filter(Char::isDigit).take(2) }, label = { Text("End Month") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        OutlinedTextField(basic, { basic = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Starting Basic Pay (₹)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(da, { da = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("DA %") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(hra, { hra = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("HRA %") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(ta, { ta = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("TA (₹)") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(med, { med = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Medical (₹)") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(incMonth, { incMonth = it.filter(Char::isDigit).take(2) }, label = { Text("Increment Mo (7=Jul)") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(incPct, { incPct = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Annual Inc %") }, modifier = Modifier.weight(1f), singleLine = true)
        }
    }
}

@Composable
private fun BulkSalaryUpdateDialog(
    onApply: (Int, Int, Double?, Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val curYear = Calendar.getInstance().get(Calendar.YEAR)
    var year by remember { mutableStateOf(curYear.toString()) }
    var month by remember { mutableStateOf("7") }
    var da by remember { mutableStateOf("55") }
    var hra by remember { mutableStateOf("") }

    FullBoxThemedDialog(
        title = "Bulk Update DA% / HRA%",
        subtitle = "Apply rate change from any effective month onward",
        onDismiss = onDismiss,
        confirmLabel = "Apply Forward",
        onConfirm = {
            onApply(
                year.toIntOrNull() ?: curYear,
                (month.toIntOrNull() ?: 1).coerceIn(1, 12),
                da.toDoubleOrNull(),
                hra.toDoubleOrNull()
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(year, { year = it.filter(Char::isDigit).take(4) }, label = { Text("From Year") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(month, { month = it.filter(Char::isDigit).take(2) }, label = { Text("From Month") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        OutlinedTextField(da, { da = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("New DA % (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(hra, { hra = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("New HRA % (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    }
}

@Composable
private fun EditSalaryRowDialog(
    entry: SalaryEntryEntity,
    viewModel: DhanVaultViewModel,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var basic by remember { mutableStateOf(entry.basicPay.toString()) }
    var da by remember { mutableStateOf(entry.daPercent.toString()) }
    var hra by remember { mutableStateOf(entry.hraPercent.toString()) }
    var taxDed by remember { mutableStateOf(entry.taxAndOtherDeductions.toString()) }
    var slipPath by remember { mutableStateOf(entry.slipImagePath) }

    val slipPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = viewModel.compressAttachment(uri, "salary_${entry.year}_${entry.month}")
                if (saved != null) {
                    slipPath = saved
                    viewModel.showMessage("Salary slip screenshot compressed & attached.")
                }
            }
        }
    }

    FullBoxThemedDialog(
        title = "Edit ${FinanceCalculators.formatMonthYear(entry.year, entry.month)}",
        subtitle = "Update pay components or attach compressed salary slip screenshot",
        onDismiss = onDismiss,
        confirmLabel = "Save Month",
        onConfirm = {
            viewModel.saveSalaryEntry(
                entry.copy(
                    basicPay = basic.toDoubleOrNull() ?: entry.basicPay,
                    daPercent = da.toDoubleOrNull() ?: entry.daPercent,
                    hraPercent = hra.toDoubleOrNull() ?: entry.hraPercent,
                    taxAndOtherDeductions = taxDed.toDoubleOrNull() ?: entry.taxAndOtherDeductions,
                    slipImagePath = slipPath
                )
            )
            onDismiss()
        },
        deleteLabel = "Delete",
        onDelete = {
            viewModel.deleteSalaryEntry(entry.id)
            onDismiss()
        }
    ) {
        OutlinedTextField(basic, { basic = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Basic Pay (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(da, { da = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("DA %") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(hra, { hra = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("HRA %") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(taxDed, { taxDed = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Income Tax / Other Deductions (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedButton(
            onClick = {
                runCatching {
                    slipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }.onFailure { viewModel.showMessage("Image picker unavailable on this device.") }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("attach_salary_slip_btn"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (slipPath == null) "Attach Salary Slip Screenshot" else "Slip Attached ✓ (Replace)")
        }
    }
}

@Composable
private fun AddDaArrearDialog(
    defaultBasic: Double,
    onSave: (DaArrearEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("DA Hike Arrear") }
    var months by remember { mutableStateOf("3") }
    var basic by remember { mutableStateOf(defaultBasic.toLong().toString()) }
    var recDa by remember { mutableStateOf("50") }
    var annDa by remember { mutableStateOf("53") }
    var status by remember { mutableStateOf("PENDING") }

    FullBoxThemedDialog(
        title = "Add DA Arrear Record",
        subtitle = "Auto-computes gross arrear, 10% employee NPS, net cash & 14% employer NPS",
        onDismiss = onDismiss,
        confirmLabel = "Save Arrear",
        onConfirm = {
            onSave(
                DaArrearEntity(
                    eventTitle = title.ifBlank { "DA Arrear" },
                    monthsCovered = (months.toIntOrNull() ?: 3).coerceAtLeast(1),
                    basicPayBasis = basic.toDoubleOrNull() ?: defaultBasic,
                    receivedDaPercent = recDa.toDoubleOrNull() ?: 50.0,
                    announcedDaPercent = annDa.toDoubleOrNull() ?: 53.0,
                    status = status
                )
            )
        }
    ) {
        CleanTabStrip(
            tabs = listOf("Pending", "Credited"),
            selectedIndex = if (status == "PENDING") 0 else 1,
            onSelect = { status = if (it == 0) "PENDING" else "CREDITED" },
            scrollable = false
        )
        OutlinedTextField(title, { title = it }, label = { Text("Arrear Event Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(months, { months = it.filter(Char::isDigit) }, label = { Text("Months") }, singleLine = true, modifier = Modifier.weight(0.8f))
            OutlinedTextField(basic, { basic = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Basic Pay (₹)") }, singleLine = true, modifier = Modifier.weight(1.2f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(recDa, { recDa = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Received DA %") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(annDa, { annDa = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Announced DA %") }, singleLine = true, modifier = Modifier.weight(1f))
        }
    }
}
