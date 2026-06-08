@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.screens.accounts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.finmin.app.data.db.entity.Account
import com.finmin.app.data.db.entity.AccountType
import com.finmin.app.ui.theme.*
import com.finmin.app.util.CurrencyUtils

@Composable
fun AccountsScreen(vm: AccountViewModel, onAccountClick: (String) -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Accounts", fontWeight = FontWeight.Bold) }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, null) }, text = { Text("Add Account") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White)
        }
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad)) {
            item {
                Card(Modifier.fillMaxWidth().padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    elevation = CardDefaults.cardElevation(4.dp)) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Net Worth", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                        Text(CurrencyUtils.formatAmount(state.netWorth), style = MaterialTheme.typography.displayLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (state.budget.isNotEmpty()) {
                item { SecHeader("BUDGET", state.budget.sumOf { it.balance }) }
                items(state.budget, key = { it.id }) { AccRow(it) { onAccountClick(it.id) } }
            }
            if (state.offBudget.isNotEmpty()) {
                item { SecHeader("OFF BUDGET", state.offBudget.sumOf { it.balance }) }
                items(state.offBudget, key = { it.id }) { AccRow(it) { onAccountClick(it.id) } }
            }
            if (state.closed.isNotEmpty()) {
                item { SecHeader("CLOSED", null) }
                items(state.closed, key = { it.id }) { AccRow(it, closed = true) { onAccountClick(it.id) } }
            }
            item { Spacer(Modifier.height(100.dp)) }
        }
    }
    if (showAdd) AddAccountDialog(onDismiss = { showAdd = false }, onAdd = { n, t, b, o, no -> vm.add(n, t, b, o, no); showAdd = false })
}

@Composable private fun SecHeader(title: String, total: Long?) {
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (total != null) Text(CurrencyUtils.formatAmount(total), color = if (total >= 0) PositiveGreen else NegativeRed, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable private fun AccRow(a: Account, closed: Boolean = false, onClick: () -> Unit) {
    ListItem(
        headlineContent  = { Text(a.name, fontWeight = FontWeight.Medium, color = if (closed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface) },
        supportingContent = { Text(a.type.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        leadingContent   = { Icon(when(a.type) { AccountType.CREDIT_CARD -> Icons.Default.CreditCard; AccountType.INVESTMENT -> Icons.Default.TrendingUp; else -> Icons.Default.AccountBalance }, null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent  = { Text(CurrencyUtils.formatAmount(a.balance), fontWeight = FontWeight.SemiBold, color = if (a.balance >= 0) PositiveGreen else NegativeRed) },
        modifier         = Modifier.clickable { onClick() }
    )
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
}

@Composable fun AddAccountDialog(onDismiss: () -> Unit, onAdd: (String, AccountType, Long, Boolean, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AccountType.CHECKING) }
    var bal  by remember { mutableStateOf("") }
    var offBudget by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var typeExpanded by remember { mutableStateOf(false) }

    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("Add Account", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Account Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                ExposedDropdownMenuBox(typeExpanded, { typeExpanded = it }) {
                    OutlinedTextField(type.displayName, {}, readOnly = true, label = { Text("Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                    ExposedDropdownMenu(typeExpanded, { typeExpanded = false }) {
                        AccountType.entries.forEach { t -> DropdownMenuItem({ Text(t.displayName) }, { type = t; typeExpanded = false }) }
                    }
                }
                OutlinedTextField(bal, { bal = it.filter { c -> c.isDigit() || c == '.' || c == '-' } },
                    label = { Text("Starting Balance") }, prefix = { Text("$") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(offBudget, { offBudget = it })
                    Text("Off Budget (not included in budget)")
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { if (name.isNotBlank()) onAdd(name, type, try { (bal.toDouble() * 100).toLong() } catch (e: Exception) { 0L }, offBudget, notes) }, enabled = name.isNotBlank()) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
