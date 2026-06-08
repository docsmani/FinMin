package com.finmin.app.ui.screens.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finmin.app.data.db.entity.Category
import com.finmin.app.data.repository.CategoryRepository
import com.finmin.app.data.repository.TransactionRepository
import com.finmin.app.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CatSpend(val cat: Category, val amount: Long, val pct: Float)
data class MonthRow(val month: String, val income: Long, val expenses: Long)
data class ReportState(
    val tab: Int = 0,
    val month: String = DateUtils.currentMonth(),
    val catSpend: List<CatSpend> = emptyList(),
    val monthly: List<MonthRow> = emptyList(),
    val totalIncome: Long = 0L,
    val totalExpenses: Long = 0L,
    val loading: Boolean = true
)

class ReportViewModel(
    private val txRepo: TransactionRepository,
    private val catRepo: CategoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ReportState())
    val state: StateFlow<ReportState> = _state.asStateFlow()

    init { reload() }

    private fun reload() {
        viewModelScope.launch {
            loadMonthly()
            loadSpending(_state.value.month)
        }
    }

    private suspend fun loadSpending(month: String) {
        val cats     = catRepo.getAllCategories().first()
        val s        = DateUtils.monthStart(month)
        val e        = DateUtils.monthEnd(month)
        val spending = txRepo.getCategorySpending(s, e)

        // Non-suspend operations — .mapNotNull/.filter/.map are fine here (no suspend calls inside)
        val items = spending.mapNotNull { cs ->
            val cat = cats.find { it.id == cs.category_id } ?: return@mapNotNull null
            if (cat.isIncome) null else CatSpend(cat, -cs.total, 0f)
        }.filter { it.amount > 0 }.sortedByDescending { it.amount }

        val total   = items.sumOf { it.amount }.coerceAtLeast(1L)
        val withPct = items.map { it.copy(pct = it.amount.toFloat() / total) }

        // suspend calls are direct — not inside a lambda
        val income   = txRepo.getIncome(month)
        val expenses = -txRepo.getExpenses(month)

        _state.update { it.copy(catSpend = withPct, totalIncome = income, totalExpenses = expenses, loading = false) }
    }

    // FIX: use 'for' loop instead of .map{} — getIncome/getExpenses are suspend funs
    private suspend fun loadMonthly() {
        val months = DateUtils.getLast12Months()
        val data = mutableListOf<MonthRow>()
        for (m in months) {
            val income   = txRepo.getIncome(m)      // suspend — OK in 'for'
            val expenses = -txRepo.getExpenses(m)   // suspend — OK in 'for'
            data.add(MonthRow(m, income, expenses))
        }
        _state.update { it.copy(monthly = data.toList()) }
    }

    fun setTab(t: Int)   { _state.update { it.copy(tab = t) } }
    fun setMonth(m: String) {
        _state.update { it.copy(month = m, loading = true) }
        viewModelScope.launch { loadSpending(m) }
    }
}
