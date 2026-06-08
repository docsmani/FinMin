@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.screens.schedule

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finmin.app.data.db.dao.ScheduledTransactionDao
import com.finmin.app.data.db.entity.*
import com.finmin.app.data.repository.*
import com.finmin.app.ui.theme.PositiveGreen
import com.finmin.app.util.CurrencyUtils
import com.finmin.app.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class ScheduleViewModel(
    private val dao: ScheduledTransactionDao,
    private val txRepo: TransactionRepository,
    private val accountRepo: AccountRepository,
    private val payeeRepo: PayeeRepository,
    private val catRepo: CategoryRepository
) : ViewModel() {
    val schedules: StateFlow<List<ScheduledTransaction>> = dao.getActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val accounts: StateFlow<List<Account>> = accountRepo.getAllActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val payees: StateFlow<List<Payee>> = payeeRepo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val categories: StateFlow<List<Category>> = catRepo.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(name: String, aid: String, pid: String?, cid: String?, amount: Long, nextDate: Long, freq: ScheduleFrequency, notes: String) {
        viewModelScope.launch { dao.insert(ScheduledTransaction(name = name, accountId = aid, payeeId = pid, categoryId = cid, amount = amount, nextDate = nextDate, frequency = freq, notes = notes)) }
    }

    fun post(s: ScheduledTransaction) {
        viewModelScope.launch {
            txRepo.insert(FinTransaction(accountId = s.accountId, payeeId = s.payeeId, categoryId = s.categoryId, amount = s.amount, date = s.nextDate, notes = s.notes, scheduleId = s.id))
            dao.updateNextDate(s.id, advance(s))
        }
    }

    fun skip(s: ScheduledTransaction) { viewModelScope.launch { dao.updateNextDate(s.id, advance(s)) } }
    fun delete(s: ScheduledTransaction) { viewModelScope.launch { dao.delete(s) } }
    fun isOverdue(s: ScheduledTransaction) = s.nextDate < System.currentTimeMillis()

    private fun advance(s: ScheduledTransaction): Long {
        val c = Calendar.getInstance().apply { timeInMillis = s.nextDate }
        when (s.frequency) {
            ScheduleFrequency.DAILY     -> c.add(Calendar.DAY_OF_YEAR, 1)
            ScheduleFrequency.WEEKLY    -> c.add(Calendar.WEEK_OF_YEAR, 1)
            ScheduleFrequency.BIWEEKLY  -> c.add(Calendar.WEEK_OF_YEAR, 2)
            ScheduleFrequency.MONTHLY   -> c.add(Calendar.MONTH, 1)
            ScheduleFrequency.QUARTERLY -> c.add(Calendar.MONTH, 3)
            ScheduleFrequency.YEARLY    -> c.add(Calendar.YEAR, 1)
        }
        return c.timeInMillis
    }
}

@Composable
fun ScheduleScreen(vm: ScheduleViewModel, onBack: () -> Unit) {
    val schedules  by vm.schedules.collectAsState()
    val accounts   by vm.accounts.collectAsState()
    val payees     by vm.payees.collectAsState()
    val categories by vm.categories.collectAsState()
    var showAdd    by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Scheduled Transactions", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Default.Add, null, tint = Color.White)
            }
        }
    ) { pad ->
        if (schedules.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(pad), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Schedule, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Text("No scheduled transactions", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Tap + to add recurring bills", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(pad)) {
                items(schedules, key = { it.id }) { s ->
                    var menu     by remember { mutableStateOf(false) }
                    val overdue  = vm.isOverdue(s)
                    val payee    = payees.find { it.id == s.payeeId }?.name
                    val cat      = categories.find { it.id == s.categoryId }?.name
                    val account  = accounts.find { it.id == s.accountId }?.name
                    Surface(color = if (overdue) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface) {
                        ListItem(
                            headlineContent   = { Text(s.name.ifEmpty { payee ?: "Scheduled" }, fontWeight = FontWeight.Medium) },
                            supportingContent = {
                                Column {
                                    Text("${DateUtils.formatDisplay(s.nextDate)} · ${s.frequency.displayName}${if (cat != null) " · $cat" else ""}${if (account != null) " · $account" else ""}",
                                        style = MaterialTheme.typography.bodySmall, color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (overdue) Text("OVERDUE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                }
                            },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(CurrencyUtils.formatAmount(s.amount, showSign = true), fontWeight = FontWeight.Bold, color = if (s.amount >= 0) PositiveGreen else MaterialTheme.colorScheme.onSurface)
                                    Box {
                                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, null) }
                                        DropdownMenu(menu, { menu = false }) {
                                            DropdownMenuItem({ Text("Post Now") }, { vm.post(s); menu = false }, leadingIcon = { Icon(Icons.Default.PlayArrow, null) })
                                            DropdownMenuItem({ Text("Skip") }, { vm.skip(s); menu = false }, leadingIcon = { Icon(Icons.Default.SkipNext, null) })
                                            DropdownMenuItem({ Text("Delete", color = MaterialTheme.colorScheme.error) }, { vm.delete(s); menu = false }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) })
                                        }
                                    }
                                }
                            }
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
    if (showAdd) AddScheduleSheet(accounts, payees, categories, onDismiss = { showAdd = false }) { n, a, p, c, amt, nd, f, no -> vm.add(n, a, p, c, amt, nd, f, no); showAdd = false }
}

@Composable private fun AddScheduleSheet(
    accounts: List<Account>, payees: List<Payee>, cats: List<Category>,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String?, Long, Long, ScheduleFrequency, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var aid  by remember { mutableStateOf(accounts.firstOrNull()?.id ?: "") }
    var cid  by remember { mutableStateOf<String?>(null) }
    var amt  by remember { mutableStateOf("") }
    var isIn by remember { mutableStateOf(false) }
    var freq by remember { mutableStateOf(ScheduleFrequency.MONTHLY) }
    var notes by remember { mutableStateOf("") }
    var accEx by remember { mutableStateOf(false) }
    var catEx by remember { mutableStateOf(false) }
    var frqEx by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(20.dp).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Add Scheduled Transaction", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(name, { name = it }, label = { Text("Name (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            ExposedDropdownMenuBox(accEx, { accEx = it }) {
                OutlinedTextField(accounts.find { it.id == aid }?.name ?: "Select Account", {}, readOnly = true, label = { Text("Account") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accEx) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                ExposedDropdownMenu(accEx, { accEx = false }) { accounts.forEach { a -> DropdownMenuItem({ Text(a.name) }, { aid = a.id; accEx = false }) } }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(amt, { amt = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Amount") }, prefix = { Text("$") },
                    modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(isIn, { isIn = it }); Spacer(Modifier.width(4.dp)); Text(if (isIn) "In" else "Out") }
            }
            ExposedDropdownMenuBox(catEx, { catEx = it }) {
                OutlinedTextField(cats.find { it.id == cid }?.name ?: "No Category", {}, readOnly = true, label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catEx) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                ExposedDropdownMenu(catEx, { catEx = false }) {
                    DropdownMenuItem({ Text("— None —") }, { cid = null; catEx = false })
                    cats.forEach { c -> DropdownMenuItem({ Text(c.name) }, { cid = c.id; catEx = false }) }
                }
            }
            ExposedDropdownMenuBox(frqEx, { frqEx = it }) {
                OutlinedTextField(freq.displayName, {}, readOnly = true, label = { Text("Frequency") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(frqEx) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                ExposedDropdownMenu(frqEx, { frqEx = false }) { ScheduleFrequency.entries.forEach { f -> DropdownMenuItem({ Text(f.displayName) }, { freq = f; frqEx = false }) } }
            }
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                val cents = try { (amt.toDouble() * 100).toLong() } catch (e: Exception) { 0L }
                if (aid.isNotEmpty() && cents > 0) onSave(name, aid, null, cid, if (isIn) cents else -cents, DateUtils.todayMillis(), freq, notes)
            }, modifier = Modifier.fillMaxWidth(), enabled = aid.isNotEmpty() && amt.isNotEmpty()) { Text("Save Schedule") }
            Spacer(Modifier.height(16.dp))
        }
    }
}
