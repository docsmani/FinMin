@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.screens.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.finmin.app.data.db.entity.FinTransaction
import com.finmin.app.ui.theme.*
import com.finmin.app.util.CurrencyUtils
import com.finmin.app.util.DateUtils

// ─── Account Detail ───────────────────────────────────────────────────────────
@Composable
fun AccountDetailScreen(aid: String, vm: TransactionViewModel, onBack: () -> Unit, onAdd: (String) -> Unit, onEdit: (String) -> Unit) {
    val state by vm.state.collectAsState()
    LaunchedEffect(aid) { vm.loadForAccount(aid) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.account?.name ?: "Account", fontWeight = FontWeight.Bold)
                        Text(CurrencyUtils.formatAmount(state.workingBal), style = MaterialTheme.typography.bodySmall,
                            color = if (state.workingBal >= 0) PositiveGreen else NegativeRed)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = { vm.reconcile(aid) }) {
                        Icon(Icons.Default.CheckCircle, "Reconcile", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onAdd(aid) }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Default.Add, null, tint = Color.White)
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            // Balance row
            Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceAround) {
                BalItem("Cleared",  state.clearedBal)
                BalItem("Uncleared", state.workingBal - state.clearedBal)
                BalItem("Working",  state.workingBal)
            }
            HorizontalDivider()
            TxList(state.items, state.loading, showAccount = false, onToggle = { vm.toggleCleared(it) }, onEdit = { onEdit(it.id) }, onDelete = { vm.delete(it) })
        }
    }
}

// ─── All Transactions ────────────────────────────────────────────────────────
@Composable
fun AllTransactionsScreen(vm: TransactionViewModel, onAdd: () -> Unit, onEdit: (String) -> Unit) {
    val state by vm.state.collectAsState()
    LaunchedEffect(Unit) { vm.loadAll() }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Transactions", fontWeight = FontWeight.Bold) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Default.Add, null, tint = Color.White)
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            TxList(state.items, state.loading, showAccount = true, onToggle = { vm.toggleCleared(it) }, onEdit = { onEdit(it.id) }, onDelete = { vm.delete(it) })
        }
    }
}

@Composable private fun BalItem(label: String, amount: Long) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(CurrencyUtils.formatAmount(amount), fontWeight = FontWeight.SemiBold, color = if (amount >= 0) PositiveGreen else NegativeRed)
    }
}

@Composable private fun TxList(
    items: List<TxDetail>, loading: Boolean, showAccount: Boolean,
    onToggle: (FinTransaction) -> Unit, onEdit: (FinTransaction) -> Unit, onDelete: (FinTransaction) -> Unit
) {
    when {
        loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        items.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Receipt, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text("No transactions yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        else -> LazyColumn {
            items(items, key = { it.tx.id }) { detail ->
                TxRow(detail, showAccount, onToggle = { onToggle(detail.tx) }, onEdit = { onEdit(detail.tx) }, onDelete = { onDelete(detail.tx) })
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable private fun TxRow(d: TxDetail, showAccount: Boolean, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var showDel by remember { mutableStateOf(false) }
    ListItem(
        headlineContent  = { Text(d.payeeName ?: "Unknown", fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                if (showAccount && d.accountName != null) Text(d.accountName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Text(buildString {
                    append(DateUtils.formatShort(d.tx.date))
                    if (d.catName != null) append(" · ${d.catName}")
                    if (d.tx.notes.isNotEmpty()) append(" · ${d.tx.notes}")
                }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        leadingContent  = {
            IconButton(onClick = onToggle) {
                Icon(if (d.tx.cleared) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, null,
                    tint = if (d.tx.cleared) PositiveGreen else NeutralGrey)
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(CurrencyUtils.formatAmount(d.tx.amount, showSign = true), fontWeight = FontWeight.SemiBold,
                    color = if (d.tx.amount >= 0) PositiveGreen else MaterialTheme.colorScheme.onSurface)
                // DELETE BUTTON — replaces combinedClickable (which needs experimental API)
                IconButton(onClick = { showDel = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                }
            }
        },
        modifier = Modifier.clickable { onEdit() }
    )
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    if (showDel) AlertDialog(
        onDismissRequest = { showDel = false },
        title = { Text("Delete transaction?") },
        confirmButton = { TextButton(onClick = { onDelete(); showDel = false }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { showDel = false }) { Text("Cancel") } }
    )
}
