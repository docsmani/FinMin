@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.screens.budget

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.finmin.app.ui.theme.*
import com.finmin.app.util.CurrencyUtils
import com.finmin.app.util.DateUtils

@Composable
fun BudgetScreen(vm: BudgetViewModel) {
    val state by vm.state.collectAsState()
    var editCid    by remember { mutableStateOf<String?>(null) }
    var editName   by remember { mutableStateOf("") }
    var editBudget by remember { mutableStateOf(0L) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FinMin", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineMedium) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            // Month navigator
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary).padding(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = vm::prevMonth) { Icon(Icons.Default.ChevronLeft, null, tint = Color.White) }
                Text(DateUtils.monthDisplayName(state.month), color = Color.White,
                    fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = vm::nextMonth) { Icon(Icons.Default.ChevronRight, null, tint = Color.White) }
            }
            // Summary
            Card(Modifier.fillMaxWidth().padding(12.dp, 6.dp), elevation = CardDefaults.cardElevation(2.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceAround) {
                    BudgetSummaryItem("Income",    state.totalIncome,   PositiveGreen)
                    BudgetSummaryItem("Budgeted",  state.totalBudgeted, MaterialTheme.colorScheme.onSurface)
                    BudgetSummaryItem("To Budget", state.toBudget,
                        if (state.toBudget >= 0) PositiveGreen else NegativeRed)
                }
            }
            if (state.loading) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    // Income section
                    if (state.incomeGroups.isNotEmpty()) {
                        item { BudgetSectionHeader("INCOME") }
                        state.incomeGroups.forEach { grp ->
                            grp.rows.forEach { row ->
                                item(row.cat.id + "_inc") { IncomeCategoryItem(row) }
                            }
                        }
                    }
                    // Expense groups
                    state.expenseGroups.forEach { grp ->
                        item(grp.group.id + "_hdr") {
                            BudgetGroupItem(grp, onClick = { vm.toggleCollapse(grp.group.id) })
                        }
                        if (!grp.collapsed) {
                            item(grp.group.id + "_cols") { BudgetColumnHeaders() }
                            grp.rows.forEach { row ->
                                item(row.cat.id) {
                                    CategoryBudgetItem(row, onClick = {
                                        editCid    = row.cat.id
                                        editName   = row.cat.name
                                        editBudget = row.budgeted
                                    })
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (editCid != null) {
        BudgetEditorSheet(
            name    = editName,
            current = editBudget,
            onDismiss = { editCid = null },
            onSave  = { amt -> vm.setBudget(editCid!!, amt); editCid = null }
        )
    }
}

@Composable private fun BudgetSummaryItem(label: String, amount: Long, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(CurrencyUtils.formatAmount(amount), style = MaterialTheme.typography.titleMedium,
            color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable private fun BudgetSectionHeader(title: String) {
    Text(title,
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp, 6.dp),
        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
}

@Composable private fun BudgetGroupItem(grp: GroupRow, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp, 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (grp.collapsed) Icons.Default.ChevronRight else Icons.Default.ExpandMore,
                null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(grp.group.name.uppercase(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        if (!grp.collapsed) {
            Row {
                listOf(
                    CurrencyUtils.formatAmount(grp.totalBudgeted),
                    CurrencyUtils.formatAmount(-grp.totalSpent),
                    CurrencyUtils.formatAmount(grp.totalAvailable)
                ).forEach { t ->
                    Text(t, Modifier.width(72.dp), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
                }
            }
        }
    }
}

@Composable private fun BudgetColumnHeaders() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), Arrangement.End) {
        Spacer(Modifier.weight(1f))
        listOf("Budgeted", "Spent", "Available").forEach { l ->
            Text(l, Modifier.width(72.dp), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
        }
    }
}

// Renamed from CatRow → CategoryBudgetItem to avoid data class name clash
@Composable private fun CategoryBudgetItem(row: CatRow, onClick: () -> Unit) {
    val availColor = when {
        row.available < 0  -> NegativeRed
        row.available == 0L -> NeutralGrey
        else               -> PositiveGreen
    }
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(row.cat.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            if (row.budgeted == 0L) "—" else CurrencyUtils.formatAmount(row.budgeted),
            Modifier.width(72.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End,
            color = if (row.budgeted > 0) MaterialTheme.colorScheme.onSurface else NeutralGrey
        )
        Text(
            if (row.spent == 0L) "—" else CurrencyUtils.formatAmount(-row.spent),
            Modifier.width(72.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End
        )
        Text(
            CurrencyUtils.formatAmount(row.available),
            Modifier.width(72.dp), style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (row.available < 0) FontWeight.Bold else FontWeight.Normal,
            color = availColor, textAlign = TextAlign.End
        )
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
}

// Renamed from IncomeCatRow → IncomeCategoryItem
@Composable private fun IncomeCategoryItem(row: CatRow) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        Text(row.cat.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text("Received: ${CurrencyUtils.formatAmount(-row.spent)}", color = PositiveGreen,
            fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
}

@Composable private fun BudgetEditorSheet(name: String, current: Long, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var text by remember { mutableStateOf(if (current == 0L) "" else "%.2f".format(current / 100.0)) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(24.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Set Budget — $name", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Amount") }, prefix = { Text("$") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDismiss, Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = { onSave(try { (text.toDouble() * 100).toLong() } catch (e: Exception) { 0L }) },
                    Modifier.weight(1f)
                ) { Text("Save") }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
