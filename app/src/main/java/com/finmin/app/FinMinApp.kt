package com.finmin.app

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.finmin.app.data.db.FinMinDatabase
import com.finmin.app.data.repository.*
import com.finmin.app.ui.screens.accounts.AccountViewModel
import com.finmin.app.ui.screens.budget.BudgetViewModel
import com.finmin.app.ui.screens.categories.CategoryViewModel
import com.finmin.app.ui.screens.payees.PayeeViewModel
import com.finmin.app.ui.screens.reports.ReportViewModel
import com.finmin.app.ui.screens.rules.RuleViewModel
import com.finmin.app.ui.screens.schedule.ScheduleViewModel
import com.finmin.app.ui.screens.settings.SettingsViewModel
import com.finmin.app.ui.screens.transactions.TransactionViewModel

class FinMinApp : Application() {
    val db          by lazy { FinMinDatabase.getInstance(this) }
    val accountRepo by lazy { AccountRepository(db) }
    val categoryRepo by lazy { CategoryRepository(db) }
    val payeeRepo   by lazy { PayeeRepository(db) }
    val txRepo      by lazy { TransactionRepository(db) }
    val budgetRepo  by lazy { BudgetRepository(db) }
}

class VMFactory(private val app: FinMinApp) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(c: Class<T>): T = when {
        c.isAssignableFrom(BudgetViewModel::class.java)      -> BudgetViewModel(app.budgetRepo, app.categoryRepo, app.txRepo) as T
        c.isAssignableFrom(AccountViewModel::class.java)     -> AccountViewModel(app.accountRepo, app.txRepo) as T
        c.isAssignableFrom(TransactionViewModel::class.java) -> TransactionViewModel(app.txRepo, app.accountRepo, app.payeeRepo, app.categoryRepo) as T
        c.isAssignableFrom(ReportViewModel::class.java)      -> ReportViewModel(app.txRepo, app.categoryRepo) as T
        c.isAssignableFrom(PayeeViewModel::class.java)       -> PayeeViewModel(app.payeeRepo) as T
        c.isAssignableFrom(CategoryViewModel::class.java)    -> CategoryViewModel(app.categoryRepo) as T
        c.isAssignableFrom(ScheduleViewModel::class.java)    -> ScheduleViewModel(app.db.scheduledTransactionDao(), app.txRepo, app.accountRepo, app.payeeRepo, app.categoryRepo) as T
        c.isAssignableFrom(RuleViewModel::class.java)        -> RuleViewModel(app.db.ruleDao()) as T
        c.isAssignableFrom(SettingsViewModel::class.java)    -> SettingsViewModel(app) as T
        else -> throw IllegalArgumentException("Unknown VM: ${c.name}")
    }
}
