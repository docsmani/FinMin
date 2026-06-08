@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.screens.reports

import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import com.finmin.app.ui.theme.*
import com.finmin.app.util.CurrencyUtils
import com.finmin.app.util.DateUtils

@Composable
fun ReportsScreen(vm: ReportViewModel) {
    val state by vm.state.collectAsState()
    Scaffold(topBar = { TopAppBar(title = { Text("Reports", fontWeight = FontWeight.Bold) }) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            TabRow(selectedTabIndex = state.tab) {
                listOf("Spending", "Monthly", "Net Worth").forEachIndexed { i, t ->
                    Tab(selected = state.tab == i, onClick = { vm.setTab(i) }, text = { Text(t) })
                }
            }
            when (state.tab) {
                0 -> SpendingTab(state, vm::setMonth)
                1 -> MonthlyTab(state)
                else -> NetWorthTab(state)
            }
        }
    }
}

@Composable private fun SpendingTab(state: ReportState, onMonth: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        // Month selector
        Row(Modifier.fillMaxWidth().padding(8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            IconButton(onClick = { onMonth(DateUtils.previousMonth(state.month)) }) { Icon(Icons.Default.ChevronLeft, null) }
            Text(DateUtils.monthDisplayName(state.month), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { onMonth(DateUtils.nextMonth(state.month)) }) { Icon(Icons.Default.ChevronRight, null) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), Arrangement.SpaceBetween) {
            Column {
                Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(CurrencyUtils.formatAmount(state.totalIncome), color = PositiveGreen, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(CurrencyUtils.formatAmount(state.totalExpenses), color = NegativeRed, fontWeight = FontWeight.Bold)
            }
        }
        if (state.loading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        } else if (state.catSpend.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { Text("No spending data for this month", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(state.catSpend) { item ->
                    val colorIdx = Math.abs(item.cat.name.hashCode()) % ChartColors.size
                    val barColor = ChartColors[colorIdx]
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text(item.cat.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(CurrencyUtils.formatAmount(item.amount), fontWeight = FontWeight.SemiBold, color = NegativeRed)
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.fillMaxWidth().height(8.dp).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)) {
                            Box(Modifier.fillMaxWidth(item.pct).height(8.dp).background(barColor, MaterialTheme.shapes.small))
                        }
                        Text("${(item.pct * 100).toInt()}% of spending", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable private fun MonthlyTab(state: ReportState) {
    val maxVal = (state.monthly.maxOfOrNull { maxOf(it.income, it.expenses) } ?: 1L).coerceAtLeast(1L)
    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("Income vs Expenses — Last 12 Months", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
        }
        items(state.monthly.reversed()) { row ->
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(DateUtils.monthDisplayName(row.month), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(3.dp))
                BarRow("Income",   row.income,   maxVal, PositiveGreen)
                Spacer(Modifier.height(2.dp))
                BarRow("Expenses", row.expenses, maxVal, NegativeRed)
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable private fun BarRow(label: String, value: Long, maxVal: Long, color: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(CurrencyUtils.formatAmount(value), Modifier.width(80.dp), style = MaterialTheme.typography.labelSmall, color = color)
        Box(Modifier.weight(1f).height(12.dp).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)) {
            if (value > 0) Box(Modifier.fillMaxWidth((value.toFloat() / maxVal).coerceIn(0f, 1f)).height(12.dp).background(color, MaterialTheme.shapes.small))
        }
    }
}

@Composable private fun NetWorthTab(state: ReportState) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("12-Month Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            val net12 = state.monthly.sumOf { it.income - it.expenses }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("12-Month Net", style = MaterialTheme.typography.labelLarge)
                    Text(CurrencyUtils.formatAmount(net12), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = if (net12 >= 0) PositiveGreen else NegativeRed)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        items(state.monthly.reversed()) { row ->
            val net = row.income - row.expenses
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(DateUtils.monthDisplayName(row.month), style = MaterialTheme.typography.bodyMedium)
                Text(CurrencyUtils.formatAmount(net), fontWeight = FontWeight.SemiBold, color = if (net >= 0) PositiveGreen else NegativeRed)
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}
