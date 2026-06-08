@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.screens.rules

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finmin.app.data.db.dao.RuleDao
import com.finmin.app.data.db.entity.Rule
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RuleViewModel(private val dao: RuleDao) : ViewModel() {
    val rules: StateFlow<List<Rule>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(condField: String, condOp: String, condVal: String, actionField: String, actionVal: String) {
        viewModelScope.launch {
            val conds = """[{"field":"$condField","op":"$condOp","value":"$condVal"}]"""
            val acts  = """[{"op":"set","field":"$actionField","value":"$actionVal"}]"""
            dao.insert(Rule(conditions = conds, actions = acts))
        }
    }
    fun toggle(r: Rule) = viewModelScope.launch { dao.update(r.copy(enabled = !r.enabled)) }
    fun delete(r: Rule) = viewModelScope.launch { dao.delete(r) }
}

@Composable
fun RulesScreen(vm: RuleViewModel, onBack: () -> Unit) {
    val rules  by vm.rules.collectAsState()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Rules", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Default.Add, null, tint = androidx.compose.ui.graphics.Color.White)
            }
        }
    ) { pad ->
        if (rules.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(pad), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Tune, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Text("No rules yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("Rules auto-categorise imported transactions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(pad)) {
                items(rules, key = { it.id }) { r ->
                    var showDel by remember { mutableStateOf(false) }
                    val condSummary = r.conditions.replace("[{\"field\":\"","").replace("\",\"op\":\"","  ").replace("\",\"value\":\"","  ").replace("\"}]","").take(60)
                    val actSummary  = r.actions.replace("[{\"op\":\"set\",\"field\":\"","set ").replace("\",\"value\":\"","  →  ").replace("\"}]","").take(60)
                    ListItem(
                        headlineContent  = { Text("IF  $condSummary", fontWeight = FontWeight.Medium, color = if (r.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant) },
                        supportingContent = { Text("THEN  $actSummary", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) },
                        leadingContent   = { Icon(Icons.Default.Tune, null, tint = if (r.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                        trailingContent  = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(r.enabled, { vm.toggle(r) })
                                IconButton(onClick = { showDel = true }) { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    if (showDel) AlertDialog(
                        onDismissRequest = { showDel = false }, title = { Text("Delete rule?") },
                        confirmButton = { TextButton(onClick = { vm.delete(r); showDel = false }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Delete") } },
                        dismissButton = { TextButton(onClick = { showDel = false }) { Text("Cancel") } }
                    )
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
    if (showAdd) AddRuleSheet(onDismiss = { showAdd = false }) { cf, co, cv, af, av -> vm.add(cf, co, cv, af, av); showAdd = false }
}

@Composable private fun AddRuleSheet(onDismiss: () -> Unit, onSave: (String, String, String, String, String) -> Unit) {
    var condField by remember { mutableStateOf("imported_payee") }
    var condOp    by remember { mutableStateOf("contains") }
    var condVal   by remember { mutableStateOf("") }
    var actField  by remember { mutableStateOf("category") }
    var actVal    by remember { mutableStateOf("") }
    var cfEx by remember { mutableStateOf(false) }
    var coEx by remember { mutableStateOf(false) }
    var afEx by remember { mutableStateOf(false) }

    val condFields = listOf("imported_payee","payee","notes","amount")
    val condOps    = listOf("contains","is","starts_with","ends_with")
    val actFields  = listOf("category","payee","notes","cleared")

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(20.dp).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Add Rule", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("IF…", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(cfEx, { cfEx = it }, Modifier.weight(1f)) {
                    OutlinedTextField(condField, {}, readOnly = true, label = { Text("Field") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(cfEx) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                    ExposedDropdownMenu(cfEx, { cfEx = false }) { condFields.forEach { f -> DropdownMenuItem({ Text(f) }, { condField = f; cfEx = false }) } }
                }
                ExposedDropdownMenuBox(coEx, { coEx = it }, Modifier.weight(1f)) {
                    OutlinedTextField(condOp, {}, readOnly = true, label = { Text("Op") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(coEx) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                    ExposedDropdownMenu(coEx, { coEx = false }) { condOps.forEach { o -> DropdownMenuItem({ Text(o) }, { condOp = o; coEx = false }) } }
                }
            }
            OutlinedTextField(condVal, { condVal = it }, label = { Text("Value") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("THEN set…", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            ExposedDropdownMenuBox(afEx, { afEx = it }) {
                OutlinedTextField(actField, {}, readOnly = true, label = { Text("Field") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(afEx) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                ExposedDropdownMenu(afEx, { afEx = false }) { actFields.forEach { f -> DropdownMenuItem({ Text(f) }, { actField = f; afEx = false }) } }
            }
            OutlinedTextField(actVal, { actVal = it }, label = { Text("Value") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(onClick = { if (condVal.isNotBlank() && actVal.isNotBlank()) onSave(condField, condOp, condVal, actField, actVal) },
                modifier = Modifier.fillMaxWidth(), enabled = condVal.isNotBlank() && actVal.isNotBlank()) { Text("Save Rule") }
            Spacer(Modifier.height(16.dp))
        }
    }
}
