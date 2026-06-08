package com.finmin.app.ui.screens.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finmin.app.data.db.entity.Category
import com.finmin.app.data.db.entity.CategoryGroup
import com.finmin.app.data.repository.BudgetRepository
import com.finmin.app.data.repository.CategoryRepository
import com.finmin.app.data.repository.TransactionRepository
import com.finmin.app.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CatRow(val cat: Category, val budgeted: Long, val spent: Long, val available: Long)
data class GroupRow(val group: CategoryGroup, val rows: List<CatRow>, val collapsed: Boolean = false) {
    val totalBudgeted  get() = rows.sumOf { it.budgeted }
    val totalSpent     get() = rows.sumOf { it.spent }
    val totalAvailable get() = rows.sumOf { it.available }
}
data class BudgetState(
    val month: String = DateUtils.currentMonth(),
    val toBudget: Long = 0L,
    val totalIncome: Long = 0L,
    val totalBudgeted: Long = 0L,
    val incomeGroups: List<GroupRow> = emptyList(),
    val expenseGroups: List<GroupRow> = emptyList(),
    val loading: Boolean = true
)

class BudgetViewModel(
    private val budgetRepo: BudgetRepository,
    private val catRepo: CategoryRepository,
    private val txRepo: TransactionRepository
) : ViewModel() {

    private val _month     = MutableStateFlow(DateUtils.currentMonth())
    private val _collapsed = MutableStateFlow(setOf<String>())
    private val _state     = MutableStateFlow(BudgetState())
    val state: StateFlow<BudgetState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                catRepo.getAllGroups(),
                catRepo.getAllCategories(),
                _month
            ) { groups, cats, month -> Triple(groups, cats, month) }
            .collect { (groups, cats, month) -> load(groups, cats, month) }
        }
    }

    // FIX: use 'for' loops instead of .map{} so suspend functions can be called legally
    private suspend fun load(groups: List<CategoryGroup>, cats: List<Category>, month: String) {
        val cells    = budgetRepo.getForMonth(month).first().associateBy { it.categoryId }
        val col      = _collapsed.value
        val income   = txRepo.getIncome(month)
        var totalBudgeted = 0L
        val groupRows = mutableListOf<GroupRow>()

        for (grp in groups) {
            val filteredCats = cats.filter { it.groupId == grp.id && !it.hidden }
            val rows = mutableListOf<CatRow>()
            for (cat in filteredCats) {
                val budgeted  = cells[cat.id]?.budgeted ?: 0L
                val spent     = txRepo.getSpent(cat.id, month)      // suspend — OK in 'for' loop
                val available = budgetRepo.getAvailable(cat.id, month, txRepo) // suspend — OK
                if (!grp.isIncome) totalBudgeted += budgeted
                rows.add(CatRow(cat, budgeted, spent, available))
            }
            groupRows.add(GroupRow(grp, rows.toList(), grp.id in col))
        }

        _state.value = BudgetState(
            month         = month,
            toBudget      = income - totalBudgeted,
            totalIncome   = income,
            totalBudgeted = totalBudgeted,
            incomeGroups  = groupRows.filter { it.group.isIncome },
            expenseGroups = groupRows.filter { !it.group.isIncome },
            loading       = false
        )
    }

    fun prevMonth() { _month.value = DateUtils.previousMonth(_month.value) }
    fun nextMonth() { _month.value = DateUtils.nextMonth(_month.value) }
    fun toggleCollapse(gid: String) {
        _collapsed.update { if (gid in it) it - gid else it + gid }
    }
    fun setBudget(cid: String, amount: Long) {
        viewModelScope.launch { budgetRepo.setBudget(_month.value, cid, amount) }
    }
}
