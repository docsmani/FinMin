@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.screens.categories

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finmin.app.data.db.entity.Category
import com.finmin.app.data.db.entity.CategoryGroup
import com.finmin.app.data.repository.CategoryRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class GroupWithCats(val group: CategoryGroup, val cats: List<Category>)

class CategoryViewModel(private val repo: CategoryRepository) : ViewModel() {
    val groups: StateFlow<List<CategoryGroup>> = repo.getAllGroups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val cats: StateFlow<List<Category>> = repo.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val grouped: StateFlow<List<GroupWithCats>> = combine(groups, cats) { gs, cs ->
        gs.map { g -> GroupWithCats(g, cs.filter { it.groupId == g.id }) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addGroup(name: String) = viewModelScope.launch { repo.insertGroup(CategoryGroup(name = name.trim(), sortOrder = repo.nextGroupOrder())) }
    fun renameGroup(g: CategoryGroup, name: String) = viewModelScope.launch { repo.updateGroup(g.copy(name = name.trim())) }
    fun toggleGroupHidden(g: CategoryGroup) = viewModelScope.launch { repo.updateGroup(g.copy(hidden = !g.hidden)) }
    fun deleteGroup(g: CategoryGroup) = viewModelScope.launch { repo.deleteGroup(g) }
    fun addCat(gid: String, name: String) = viewModelScope.launch { repo.insertCategory(Category(groupId = gid, name = name.trim(), sortOrder = repo.nextCatOrder(gid))) }
    fun renameCat(c: Category, name: String) = viewModelScope.launch { repo.updateCategory(c.copy(name = name.trim())) }
    fun toggleCatHidden(c: Category) = viewModelScope.launch { repo.updateCategory(c.copy(hidden = !c.hidden)) }
    fun deleteCat(c: Category) = viewModelScope.launch { repo.deleteCategory(c) }
}

@Composable
fun CategoriesScreen(vm: CategoryViewModel, onBack: () -> Unit) {
    val grouped by vm.grouped.collectAsState()
    var showAddGroup by remember { mutableStateOf(false) }
    var addCatTo    by remember { mutableStateOf<CategoryGroup?>(null) }
    var editGroup   by remember { mutableStateOf<CategoryGroup?>(null) }
    var editCat     by remember { mutableStateOf<Category?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Categories", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                actions = { IconButton(onClick = { showAddGroup = true }) { Icon(Icons.Default.CreateNewFolder, null, tint = MaterialTheme.colorScheme.primary) } })
        }
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad)) {
            grouped.forEach { gwc ->
                item(gwc.group.id + "_h") {
                    var menu by remember { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (gwc.group.isIncome) Icons.Default.TrendingUp else Icons.Default.FolderOpen, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(gwc.group.name + if (gwc.group.hidden) " (hidden)" else "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, null) }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem({ Text("Rename") }, { editGroup = gwc.group; menu = false }, leadingIcon = { Icon(Icons.Default.Edit, null) })
                                DropdownMenuItem({ Text("Add Category") }, { addCatTo = gwc.group; menu = false }, leadingIcon = { Icon(Icons.Default.Add, null) })
                                DropdownMenuItem({ Text(if (gwc.group.hidden) "Show" else "Hide") }, { vm.toggleGroupHidden(gwc.group); menu = false }, leadingIcon = { Icon(if (gwc.group.hidden) Icons.Default.Visibility else Icons.Default.VisibilityOff, null) })
                                if (!gwc.group.isIncome) DropdownMenuItem({ Text("Delete", color = MaterialTheme.colorScheme.error) }, { vm.deleteGroup(gwc.group); menu = false }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) })
                            }
                        }
                    }
                }
                items(gwc.cats, key = { it.id }) { cat ->
                    var menu by remember { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().clickable { editCat = cat }.padding(start = 32.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(cat.name + if (cat.hidden) " (hidden)" else "", style = MaterialTheme.typography.bodyMedium,
                            color = if (cat.hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        Box {
                            IconButton(onClick = { menu = true }, Modifier.size(32.dp)) { Icon(Icons.Default.MoreVert, null, Modifier.size(18.dp)) }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem({ Text("Rename") }, { editCat = cat; menu = false })
                                DropdownMenuItem({ Text(if (cat.hidden) "Show" else "Hide") }, { vm.toggleCatHidden(cat); menu = false })
                                DropdownMenuItem({ Text("Delete", color = MaterialTheme.colorScheme.error) }, { vm.deleteCat(cat); menu = false })
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }
                item(gwc.group.id + "_add") {
                    TextButton(onClick = { addCatTo = gwc.group }, Modifier.padding(start = 28.dp)) {
                        Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Category")
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
    if (showAddGroup) NameDlg("Add Group", onDismiss = { showAddGroup = false }, onConfirm = { vm.addGroup(it); showAddGroup = false })
    addCatTo?.let { g -> NameDlg("Add to ${g.name}", onDismiss = { addCatTo = null }, onConfirm = { vm.addCat(g.id, it); addCatTo = null }) }
    editGroup?.let { g -> NameDlg("Rename Group", g.name, onDismiss = { editGroup = null }, onConfirm = { vm.renameGroup(g, it); editGroup = null }) }
    editCat?.let   { c -> NameDlg("Rename Category", c.name, onDismiss = { editCat = null }, onConfirm = { vm.renameCat(c, it); editCat = null }) }
}

@Composable private fun NameDlg(title: String, initial: String = "", onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var t by remember { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { OutlinedTextField(t, { t = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true) },
        confirmButton = { Button(onClick = { if (t.isNotBlank()) onConfirm(t) }, enabled = t.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
