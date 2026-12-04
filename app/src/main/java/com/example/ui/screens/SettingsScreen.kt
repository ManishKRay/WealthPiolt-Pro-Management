package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.AppFontOption
import com.example.data.preferences.ThemeMode
import com.example.domain.FinanceCalculators
import com.example.ui.components.CleanTabStrip
import com.example.ui.components.FullBoxThemedDialog
import com.example.ui.components.HsvColorWheelPicker
import com.example.ui.components.StatusPill
import com.example.ui.theme.GainGreen
import com.example.ui.theme.LossRed
import com.example.ui.theme.fontFamilyFor
import com.example.ui.viewmodel.DhanVaultViewModel
import java.text.SimpleDateFormat
import java.util.*

private enum class SettingsTab(val label: String) {
    APPEARANCE("Theme & Fonts"),
    BACKUP("AES-256 Backup"),
    SECURITY("Profile & Lock"),
    MODULES("Modules")
}

@Composable
fun SettingsScreen(
    viewModel: DhanVaultViewModel,
    initialTabIndex: Int = 0
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val snapshots by viewModel.localSnapshots.collectAsStateWithLifecycle()

    var activeTab by remember {
        mutableStateOf(SettingsTab.entries.getOrElse(initialTabIndex) { SettingsTab.APPEARANCE })
    }
    LaunchedEffect(initialTabIndex) {
        activeTab = SettingsTab.entries.getOrElse(initialTabIndex) { SettingsTab.APPEARANCE }
    }
    var backupPassword by remember { mutableStateOf("") }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var pendingRestoreSnapshotPath by remember { mutableStateOf<String?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            if (backupPassword.length < 4) {
                viewModel.showMessage("Enter a backup password (min 4 chars) first.")
            } else {
                viewModel.exportEncryptedBackupToUri(uri, backupPassword)
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            if (backupPassword.length < 4) {
                viewModel.showMessage("Enter your backup password/PIN first to decrypt.")
            } else {
                viewModel.restoreEncryptedFromUri(uri, backupPassword)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp)
    ) {
        // Clean Tab Bar inside Settings
        item {
            CleanTabStrip(
                tabs = SettingsTab.entries.map { it.label },
                selectedIndex = SettingsTab.entries.indexOf(activeTab).coerceAtLeast(0),
                onSelect = { activeTab = SettingsTab.entries[it] },
                scrollable = true
            )
        }

        when (activeTab) {
            SettingsTab.APPEARANCE -> {
                // Font Family Selector (Inter, Roboto, Open Sans, DM Sans, Lato)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Typography & Font Family", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Choose your preferred clean font with aligned tabular financial numerals.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CleanTabStrip(
                                tabs = AppFontOption.entries.map { it.displayName },
                                selectedIndex = AppFontOption.entries.indexOf(prefs.fontOption).coerceAtLeast(0),
                                onSelect = { viewModel.setFontOption(AppFontOption.entries[it]) },
                                scrollable = true
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${prefs.fontOption.displayName} Preview",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "₹12,45,890.50 • WealthPiolt Pro",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = fontFamilyFor(prefs.fontOption)
                                        ),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Custom Theme & HSV Color Studio
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Custom Theme & HSV Color Studio", style = MaterialTheme.typography.titleMedium)
                            CleanTabStrip(
                                tabs = listOf("Light", "Dark", "AMOLED"),
                                selectedIndex = ThemeMode.entries.indexOf(prefs.themeMode).coerceAtLeast(0),
                                onSelect = { viewModel.setThemeMode(ThemeMode.entries[it]) },
                                scrollable = false
                            )
                            HsvColorWheelPicker(
                                selectedColor = Color(prefs.accentColorArgb),
                                onColorSelected = { viewModel.setAccentColor(it.toArgb()) }
                            )
                        }
                    }
                }
            }

            SettingsTab.BACKUP -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.EnhancedEncryption, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("AES-256 Encrypted Backup & Drive Sync", style = MaterialTheme.typography.titleMedium)
                                    Text("Encrypts database + receipts + salary slips + policies", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            if (prefs.lastBackupMillis > 0L) {
                                val fmt = SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.US)
                                StatusPill(
                                    text = "Last Backup: ${fmt.format(Date(prefs.lastBackupMillis))} (${prefs.lastBackupSizeBytes / 1024} KB)",
                                    color = GainGreen
                                )
                            }

                            OutlinedTextField(
                                value = backupPassword,
                                onValueChange = { backupPassword = it },
                                label = { Text("Backup Encryption Password / PIN (min 4 chars)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("backup_password_input")
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (backupPassword.length < 4) {
                                            viewModel.showMessage("Enter an encryption password (4+ chars) first.")
                                        } else {
                                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                            runCatching {
                                                exportBackupLauncher.launch("WealthPiolt_AES256_$stamp.dhanvault")
                                            }.onFailure { viewModel.showMessage("File export picker unavailable.") }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("drive_backup_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Drive / File", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (backupPassword.length < 4) {
                                            viewModel.showMessage("Enter an encryption password (4+ chars) first.")
                                        } else {
                                            viewModel.createLocalEncryptedSnapshot(backupPassword)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("local_snapshot_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Local Snap", maxLines = 1)
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    if (backupPassword.length < 4) {
                                        viewModel.showMessage("Enter the password used to encrypt the backup first.")
                                    } else {
                                        runCatching {
                                            importBackupLauncher.launch(arrayOf("*/*"))
                                        }.onFailure { viewModel.showMessage("File picker unavailable.") }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("restore_drive_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore Encrypted Backup from Drive / Files")
                            }

                            if (snapshots.isNotEmpty()) {
                                HorizontalDivider()
                                Text("Local Rollback Snapshots (Last 5 Auto-Retained)", style = MaterialTheme.typography.labelMedium)
                                snapshots.forEach { snap ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(snap.fileName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                            Text("${snap.sizeBytes / 1024} KB • AES-256-GCM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row {
                                            TextButton(onClick = { pendingRestoreSnapshotPath = snap.filePath }) { Text("Restore") }
                                            IconButton(onClick = { viewModel.deleteLocalSnapshot(snap.filePath) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete snapshot", tint = LossRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsTab.SECURITY -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Profiles, Family Filter & Security", style = MaterialTheme.typography.titleMedium)
                            Text("Active Profile", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            CleanTabStrip(
                                tabs = FinanceCalculators.profiles,
                                selectedIndex = FinanceCalculators.profiles.indexOf(prefs.activeProfile).coerceAtLeast(0),
                                onSelect = { viewModel.setActiveProfile(FinanceCalculators.profiles[it]) },
                                scrollable = false
                            )
                            Text("Family Member Filter", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            CleanTabStrip(
                                tabs = FinanceCalculators.familyMembers,
                                selectedIndex = FinanceCalculators.familyMembers.indexOf(prefs.activeFamilyMember).coerceAtLeast(0),
                                onSelect = { viewModel.setActiveFamilyMember(FinanceCalculators.familyMembers[it]) },
                                scrollable = true
                            )
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("PIN & Decoy/Duress Lock", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (prefs.isAppLockEnabled) "Enabled — protects balances & vault" else "Disabled — tap to configure PIN",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(onClick = { showPinSetupDialog = true }) {
                                    Text(if (prefs.isAppLockEnabled) "Manage" else "Set PIN")
                                }
                            }
                            SettingSwitchRow(
                                title = "Quick Privacy Hide Mode",
                                subtitle = "Mask all amounts as ₹ ••••• across the app",
                                checked = prefs.isPrivacyMasked,
                                onCheckedChange = { viewModel.togglePrivacyMode() }
                            )
                            SettingSwitchRow(
                                title = "Indian Fiscal Year (Apr–Mar)",
                                subtitle = "Use April–March financial year grouping",
                                checked = prefs.isFiscalYearAprMar,
                                onCheckedChange = { viewModel.setFiscalYearMode(it) }
                            )
                        }
                    }
                }
            }

            SettingsTab.MODULES -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Modular Feature Control", style = MaterialTheme.typography.titleMedium)
                            Text("Turn off unused modules to hide tabs and simplify the interface.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            SettingSwitchRow("Past-Expense Auto-Suggestions", "Suggest category & amount from past notes", prefs.enableAutoSuggestions) {
                                viewModel.setModuleToggle("auto_suggestions", it)
                            }
                            SettingSwitchRow("Live Crypto & AMFI MF Sync", "Fetch real-time CoinGecko & MFapi.in quotes", prefs.enableLiveApiSync) {
                                viewModel.setModuleToggle("live_api", it)
                            }
                            SettingSwitchRow("Salary & DA Arrear Tracker", "Show Salary tab with slip attachments", prefs.enableSalaryModule) {
                                viewModel.setModuleToggle("salary", it)
                            }
                            SettingSwitchRow("8th Pay Commission Simulator", "Show What-If fitment factor sandbox", prefs.enableEighthCpc) {
                                viewModel.setModuleToggle("eighth_cpc", it)
                            }
                            SettingSwitchRow("Insurance & Nominee Vault", "Health, Term Life & Vehicle policy manager", prefs.enableInsuranceVault) {
                                viewModel.setModuleToggle("insurance", it)
                            }
                            SettingSwitchRow("Financial Calculators", "SI/CI (₹ & %) and EMI / Loan suite", prefs.enableCalculators) {
                                viewModel.setModuleToggle("calculators", it)
                            }

                            OutlinedButton(
                                onClick = { viewModel.clearSuggestionHistory() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Clear Past-Expense Suggestion History")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            currentlyEnabled = prefs.isAppLockEnabled,
            onSave = { en, p, d ->
                viewModel.saveAppLockConfig(en, p, d)
                showPinSetupDialog = false
            },
            onDismiss = { showPinSetupDialog = false }
        )
    }

    pendingRestoreSnapshotPath?.let { path ->
        var restorePwd by remember { mutableStateOf(backupPassword) }
        FullBoxThemedDialog(
            title = "Decrypt & Restore Snapshot",
            subtitle = "Enter the encryption password used when creating this AES-256 snapshot",
            onDismiss = { pendingRestoreSnapshotPath = null },
            confirmLabel = "Decrypt & Restore",
            onConfirm = {
                viewModel.restoreFromLocalSnapshot(path, restorePwd)
                pendingRestoreSnapshotPath = null
            }
        ) {
            OutlinedTextField(
                value = restorePwd,
                onValueChange = { restorePwd = it },
                label = { Text("Backup Password / PIN") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PinSetupDialog(
    currentlyEnabled: Boolean,
    onSave: (Boolean, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var enabled by remember { mutableStateOf(true) }
    var primaryPin by remember { mutableStateOf("") }
    var decoyPin by remember { mutableStateOf("") }

    FullBoxThemedDialog(
        title = "Configure PIN & Decoy Lock",
        subtitle = "Protect balances with a primary PIN and an optional clean secondary Decoy PIN",
        onDismiss = onDismiss,
        confirmLabel = if (enabled) "Save PIN" else if (currentlyEnabled) "Disable Lock" else "Save",
        onConfirm = { onSave(enabled, primaryPin, decoyPin) }
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Enable PIN Lock", style = MaterialTheme.typography.titleSmall)
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }
        if (enabled) {
            OutlinedTextField(
                value = primaryPin,
                onValueChange = { primaryPin = it.filter(Char::isDigit).take(8) },
                label = { Text("Primary PIN (4-8 digits)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = decoyPin,
                onValueChange = { decoyPin = it.filter(Char::isDigit).take(8) },
                label = { Text("Optional Decoy / Duress PIN (opens clean profile)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
