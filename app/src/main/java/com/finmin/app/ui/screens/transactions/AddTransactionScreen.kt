@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.screens.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.finmin.app.data.db.entity.FinTransaction
import com.finmin.app.data.db.entity.Payee
import com.finmin.app.ui.theme.NegativeRed
import com.finmin.app.ui.theme.PositiveGreen
import com.finmin.app.util.DateUtils

@Composable
fun AddTransactionScreen(vm: TransactionViewModel, preselectedAid: String? = null, editTxId: String? = null, onBack: () -> Unit) {
    val accounts   by vm.formAccounts.collectAsState()
    val payees     by vm.formPayees.collectAsState()
    val categories by vm.formCategories.collectAsState()

    var existingTx  by remember { mutableStateOf<FinTransaction?>(null) }
    var accountId   by remember { mutableStateOf(preselectedAid ?: "") }
    var payeeText   by remember { mutableStateOf("") }
    var categoryId  by remember { mutableStateOf<String?>(null) }
    var amountText  by remember { mutableStateOf("") }
    var isIncome    by remember { mutableStateOf(false) }
    var date        by remember { mutableStateOf(DateUtils.todayMillis()) }
    var notes       by remember { mutableStateOf("") }
    var cleared     by remember { mutableStateOf(false) }
    var isTransfer  by remember { mutableStateOf(false) }
    var toAccountId by remember { mutableStateOf<String?>(null) }

    // Load existing tx for editing
    LaunchedEffect(editTxId) {
        if (editTxId != null) {
            vm.getById(editTxId)?.let { tx ->
                existingTx = tx
                accountId  = tx.accountId
                amountText = "%.2f".format(Math.abs(tx.amount) / 100.0)
                isIncome   = tx.amount > 0
                date       = tx.date
                notes      = tx.notes
                cleared    = tx.cleared
                categoryId = tx.categoryId
                val payee  = payees.find { it.id == tx.payeeId }
                if (payee != null) payeeText = payee.name
            }
        }
    }

    LaunchedEffect(accounts) {
        if (accountId.isEmpty() && accounts.isNotEmpty()) accountId = accounts.first().id
    }

    var accExpanded  by remember { mutableStateOf(false) }
    var catExpanded  by remember { mutableStateOf(false) }
    var toAccExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var suggestions  by remember { mutableStateOf<List<Payee>>(emptyList()) }
    var showSuggestions by remember { mutableStateOf(false) }
    val isEditing = existingTx != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Transaction" else "Add Transaction", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } }
            )
        }
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Expense / Income toggle
            Row(Modifier.fillMaxWidth(), Arrangement.Center) {
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(!isIncome, { isIncome = false }, SegmentedButtonDefaults.itemShape(0, 2),
                        colors = SegmentedButtonDefaults.colors(activeContainerColor = NegativeRed, activeContentColor = Color.White)) { Text("Expense") }
                    SegmentedButton(isIncome, { isIncome = true }, SegmentedButtonDefaults.itemShape(1, 2),
                        colors = SegmentedButtonDefaults.colors(activeContainerColor = PositiveGreen, activeContentColor = Color.White)) { Text("Income") }
                }
            }

            // Amount
            OutlinedTextField(amountText, { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Amount") }, prefix = { Text("$") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.headlineMedium.copy(color = if (isIncome) PositiveGreen else NegativeRed, fontWeight = FontWeight.Bold))

            // Account
            ExposedDropdownMenuBox(accExpanded, { accExpanded = it }) {
                OutlinedTextField(accounts.find { it.id == accountId }?.name ?: "Select Account", {}, readOnly = true, label = { Text("Account") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accExpanded) },
                    leadingIcon = { Icon(Icons.Default.AccountBalance, null) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                ExposedDropdownMenu(accExpanded, { accExpanded = false }) {
                    accounts.forEach { acc -> DropdownMenuItem({ Text(acc.name) }, { accountId = acc.id; accExpanded = false }) }
                }
            }

            // Transfer toggle
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(isTransfer, { isTransfer = it })
                Spacer(Modifier.width(8.dp))
                Text("Transfer between accounts")
            }

            if (isTransfer) {
                ExposedDropdownMenuBox(toAccExpanded, { toAccExpanded = it }) {
                    OutlinedTextField(accounts.find { it.id == toAccountId }?.name ?: "Select Destination", {}, readOnly = true, label = { Text("Transfer To") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(toAccExpanded) },
                        leadingIcon = { Icon(Icons.Default.SwapHoriz, null) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                    ExposedDropdownMenu(toAccExpanded, { toAccExpanded = false }) {
                        accounts.filter { it.id != accountId }.forEach { acc -> DropdownMenuItem({ Text(acc.name) }, { toAccountId = acc.id; toAccExpanded = false }) }
                    }
                }
            } else {
                // Payee with autocomplete
                Column {
                    OutlinedTextField(payeeText, { t ->
                        payeeText = t
                        suggestions = payees.filter { it.name.contains(t, ignoreCase = true) }.take(5)
                        showSuggestions = t.isNotEmpty() && suggestions.isNotEmpty()
                    }, label = { Text("Payee") }, leadingIcon = { Icon(Icons.Default.Person, null) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    if (showSuggestions) {
                        Card(Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(4.dp)) {
                            suggestions.forEach { p ->
                                DropdownMenuItem({ Text(p.name) }, { payeeText = p.name; showSuggestions = false })
                            }
                        }
                    }
                }
                // Category
                ExposedDropdownMenuBox(catExpanded, { catExpanded = it }) {
                    OutlinedTextField(categories.find { it.id == categoryId }?.name ?: "No Category", {}, readOnly = true, label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                        leadingIcon = { Icon(Icons.Default.Label, null) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                    ExposedDropdownMenu(catExpanded, { catExpanded = false }) {
                        DropdownMenuItem({ Text("— No Category —", color = MaterialTheme.colorScheme.onSurfaceVariant) }, { categoryId = null; catExpanded = false })
                        categories.forEach { cat -> DropdownMenuItem({ Text(cat.name) }, { categoryId = cat.id; catExpanded = false }) }
                    }
                }
            }

            // Date – clickable text field opens date picker
            OutlinedTextField(DateUtils.formatDisplay(date), {}, readOnly = true, label = { Text("Date") },
                leadingIcon = { Icon(Icons.Default.CalendarToday, null) },
                modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true })

            if (showDatePicker) {
                val dpState = rememberDatePickerState(initialSelectedDateMillis = date)
                DatePickerDialog(onDismissRequest = { showDatePicker = false },
                    confirmButton = { TextButton(onClick = { dpState.selectedDateMillis?.let { date = it }; showDatePicker = false }) { Text("OK") } }
                ) { DatePicker(dpState) }
            }

            // Notes
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") },
                leadingIcon = { Icon(Icons.Default.Notes, null) }, modifier = Modifier.fillMaxWidth(), maxLines = 3)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(cleared, { cleared = it })
                Spacer(Modifier.width(8.dp))
                Text("Mark as Cleared")
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val cents = try { (amountText.toDouble() * 100).toLong() } catch (e: Exception) { 0L }
                    val finalAmt = if (isIncome) cents else -cents
                    val tx = existingTx
                    if (tx != null) {
                        // EDIT: update existing transaction
                        vm.updateTx(tx, payeeText.ifBlank { null }, categoryId, finalAmt, date, notes, cleared)
                    } else {
                        // ADD: create new transaction
                        vm.addTx(accountId, payeeText.ifBlank { null }, categoryId, finalAmt, date, notes, cleared, isTransfer, toAccountId)
                    }
                    onBack()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = accountId.isNotEmpty() && amountText.isNotEmpty()
            ) {
                Icon(Icons.Default.Save, null)
                Spacer(Modifier.width(8.dp))
                Text(if (isEditing) "Update Transaction" else "Save Transaction", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
