@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.screens.payees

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finmin.app.data.db.entity.Payee
import com.finmin.app.data.repository.PayeeRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class PayeeViewModel(private val repo: PayeeRepository) : ViewModel() {
    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search

    val allPayees: StateFlow<List<Payee>> = repo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filtered: StateFlow<List<Payee>> = combine(allPayees, _search) { list, q ->
        if (q.isBlank()) list else list.filter { it.name.contains(q, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearch(q: String) { _search.value = q }
    fun add(name: String) = viewModelScope.launch { repo.insert(Payee(name = name.trim())) }
    fun rename(p: Payee, name: String) = viewModelScope.launch { repo.rename(p.id, name.trim()) }
    fun toggleFav(p: Payee) = viewModelScope.launch { repo.update(p.copy(favorite = !p.favorite)) }
    fun delete(p: Payee) = viewModelScope.launch { repo.delete(p) }
}

@Composable
fun PayeesScreen(vm: PayeeViewModel, onBack: () -> Unit) {
    val payees  by vm.filtered.collectAsState()
    val search  by vm.search.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Payee?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Payees", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Default.Add, null, tint = Color.White)
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            OutlinedTextField(search, { vm.setSearch(it) },
                placeholder = { Text("Search payees…") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (search.isNotEmpty()) IconButton(onClick = { vm.setSearch("") }) { Icon(Icons.Default.Clear, null) } },
                modifier = Modifier.fillMaxWidth().padding(12.dp), singleLine = true)
            if (payees.isEmpty()) {
                Box(Modifier.fillMaxSize(), Alignment.Center) { Text("No payees yet", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                LazyColumn {
                    items(payees, key = { it.id }) { p ->
                        var showDel by remember { mutableStateOf(false) }
                        ListItem(
                            headlineContent  = { Text(p.name, fontWeight = FontWeight.Medium) },
                            leadingContent   = { Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary) },
                            trailingContent  = {
                                Row {
                                    IconButton(onClick = { vm.toggleFav(p) }) {
                                        Icon(if (p.favorite) Icons.Default.Star else Icons.Default.Star, null,
                                            tint = if (p.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editing = p }) { Icon(Icons.Default.Edit, null) }
                                    IconButton(onClick = { showDel = true }) { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) }
                                }
                            },
                            modifier = Modifier.clickable { editing = p }
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        if (showDel) AlertDialog(
                            onDismissRequest = { showDel = false },
                            title = { Text("Delete ${p.name}?") },
                            text  = { Text("Transactions linked to this payee will be kept.") },
                            confirmButton = { TextButton(onClick = { vm.delete(p); showDel = false }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Delete") } },
                            dismissButton = { TextButton(onClick = { showDel = false }) { Text("Cancel") } }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
    if (showAdd) NameDialog("Add Payee", onDismiss = { showAdd = false }, onConfirm = { vm.add(it); showAdd = false })
    editing?.let { p -> NameDialog("Rename Payee", initial = p.name, onDismiss = { editing = null }, onConfirm = { vm.rename(p, it); editing = null }) }
}

@Composable private fun NameDialog(title: String, initial: String = "", onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text  = { OutlinedTextField(text, { text = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true) },
        confirmButton = { Button(onClick = { if (text.isNotBlank()) onConfirm(text) }, enabled = text.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
