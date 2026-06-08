@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.screens.settings

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finmin.app.FinMinApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

data class SettingsState(val darkMode: Boolean = false, val statusMsg: String = "")

class SettingsViewModel(private val app: FinMinApp) : ViewModel() {
    private val prefs = app.getSharedPreferences("finmin_prefs", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(SettingsState(darkMode = prefs.getBoolean("dark_mode", false)))
    val state: StateFlow<SettingsState> = _state

    fun toggleDark(onToggle: (Boolean) -> Unit) {
        val v = !_state.value.darkMode
        prefs.edit().putBoolean("dark_mode", v).apply()
        _state.value = _state.value.copy(darkMode = v)
        onToggle(v)
    }

    fun exportCsv(context: Context) {
        viewModelScope.launch {
            _state.value = _state.value.copy(statusMsg = "Exporting…")
            try {
                // Use .first() to get a single snapshot — fixes the nested collect deadlock bug
                val txs      = app.db.transactionDao().getAll().first()
                val accounts = app.db.accountDao().getAllActive().first()
                val payees   = app.db.payeeDao().getAllIncludingTransfer().first()
                val cats     = app.db.categoryDao().getAll().first()

                val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val sb = StringBuilder()
                sb.appendLine("Date,Account,Payee,Category,Amount,Cleared,Notes")
                txs.filter { !it.startingBalance }.forEach { tx ->
                    val d    = dateFmt.format(Date(tx.date))
                    val acc  = accounts.find { it.id == tx.accountId }?.name ?: ""
                    val pay  = payees.find { it.id == tx.payeeId }?.name ?: tx.importedPayee ?: ""
                    val cat  = cats.find { it.id == tx.categoryId }?.name ?: ""
                    val amt  = "%.2f".format(tx.amount / 100.0)
                    sb.appendLine("$d,\"$acc\",\"$pay\",\"$cat\",$amt,${tx.cleared},\"${tx.notes}\"")
                }

                val dir  = context.getExternalFilesDir(null) ?: context.filesDir
                val file = File(dir, "finmin_export_${System.currentTimeMillis()}.csv")
                file.writeText(sb.toString())
                _state.value = _state.value.copy(statusMsg = "Exported: ${file.name}")
            } catch (e: Exception) {
                _state.value = _state.value.copy(statusMsg = "Export failed: ${e.message}")
            }
        }
    }

    fun clearStatus() { _state.value = _state.value.copy(statusMsg = "") }
}

@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    onPayees: () -> Unit,
    onCategories: () -> Unit,
    onSchedules: () -> Unit,
    onRules: () -> Unit,
    onThemeChange: (Boolean) -> Unit
) {
    val state   by vm.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(state.statusMsg) {
        if (state.statusMsg.isNotEmpty()) {
            kotlinx.coroutines.delay(4000)
            vm.clearStatus()
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Settings", fontWeight = FontWeight.Bold) }) }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad)) {
            item { SectionLabel("MANAGE") }
            item { SettingsRow(Icons.Default.Person,   "Payees",                   "Manage payee names",          onClick = onPayees) }
            item { SettingsRow(Icons.Default.Label,    "Categories",               "Edit budget categories",      onClick = onCategories) }
            item { SettingsRow(Icons.Default.Schedule, "Scheduled Transactions",   "Recurring bills & income",    onClick = onSchedules) }
            item { SettingsRow(Icons.Default.Tune,     "Rules",                    "Auto-categorisation rules",   onClick = onRules) }

            item { SectionLabel("APPEARANCE") }
            item {
                ListItem(
                    headlineContent  = { Text("Dark Mode") },
                    leadingContent   = { Icon(Icons.Default.Brightness4, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent  = { Switch(state.darkMode, { vm.toggleDark(onThemeChange) }) }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            }

            item { SectionLabel("DATA") }
            item {
                SettingsRow(Icons.Default.GetApp, "Export to CSV",
                    subtitle = if (state.statusMsg.isNotEmpty()) state.statusMsg else "Download all transactions as CSV",
                    onClick  = { vm.exportCsv(context) })
            }

            item { SectionLabel("ABOUT") }
            item {
                ListItem(
                    headlineContent   = { Text("FinMin", fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text("Version 1.0.0 · Zero-based personal budget") },
                    leadingContent    = { Icon(Icons.Default.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.primary) }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable private fun SectionLabel(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
}

@Composable private fun SettingsRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        headlineContent   = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(subtitle, style = MaterialTheme.typography.bodySmall) },
        leadingContent    = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent   = { Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        modifier          = Modifier.clickable { onClick() }   // ← FIXED: was wrong "androidx.compose.foundation.clickable { }" call
    )
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
}
