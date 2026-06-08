@file:OptIn(ExperimentalMaterial3Api::class)
package com.finmin.app.ui.navigation

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.*
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.finmin.app.FinMinApp
import com.finmin.app.VMFactory
import com.finmin.app.ui.screens.accounts.AccountsScreen
import com.finmin.app.ui.screens.accounts.AccountViewModel
import com.finmin.app.ui.screens.budget.BudgetScreen
import com.finmin.app.ui.screens.budget.BudgetViewModel
import com.finmin.app.ui.screens.categories.CategoriesScreen
import com.finmin.app.ui.screens.categories.CategoryViewModel
import com.finmin.app.ui.screens.payees.PayeesScreen
import com.finmin.app.ui.screens.payees.PayeeViewModel
import com.finmin.app.ui.screens.reports.ReportViewModel
import com.finmin.app.ui.screens.reports.ReportsScreen
import com.finmin.app.ui.screens.rules.RuleViewModel
import com.finmin.app.ui.screens.rules.RulesScreen
import com.finmin.app.ui.screens.schedule.ScheduleScreen
import com.finmin.app.ui.screens.schedule.ScheduleViewModel
import com.finmin.app.ui.screens.settings.SettingsScreen
import com.finmin.app.ui.screens.settings.SettingsViewModel
import com.finmin.app.ui.screens.transactions.AccountDetailScreen
import com.finmin.app.ui.screens.transactions.AddTransactionScreen
import com.finmin.app.ui.screens.transactions.AllTransactionsScreen
import com.finmin.app.ui.screens.transactions.TransactionViewModel

@Composable
fun FinMinNavGraph(app: FinMinApp, onThemeChange: (Boolean) -> Unit) {
    val factory = remember { VMFactory(app) }
    val nav     = rememberNavController()

    val budgetVM   : BudgetViewModel      = viewModel(factory = factory)
    val accountVM  : AccountViewModel     = viewModel(factory = factory)
    val txVM       : TransactionViewModel = viewModel(factory = factory)
    val reportVM   : ReportViewModel      = viewModel(factory = factory)
    val payeeVM    : PayeeViewModel       = viewModel(factory = factory)
    val catVM      : CategoryViewModel    = viewModel(factory = factory)
    val scheduleVM : ScheduleViewModel    = viewModel(factory = factory)
    val ruleVM     : RuleViewModel        = viewModel(factory = factory)
    val settingsVM : SettingsViewModel    = viewModel(factory = factory)

    val navBack by nav.currentBackStackEntryAsState()
    val currentRoute = navBack?.destination?.route

    val showBottomBar = bottomTabs.any { it.screen.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.screen.route
                        NavigationBarItem(
                            selected = selected,
                            onClick  = {
                                nav.navigate(tab.screen.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState    = true
                                }
                            },
                            icon  = { Icon(if (selected) tab.iconSel else tab.icon, tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = Screen.Budget.route,
            modifier = androidx.compose.ui.Modifier.padding(pad)) {

            composable(Screen.Budget.route)       { BudgetScreen(budgetVM) }
            composable(Screen.Accounts.route)     { AccountsScreen(accountVM) { id -> nav.navigate(Screen.AccountDetail.go(id)) } }
            composable(Screen.Transactions.route) { AllTransactionsScreen(txVM, onAdd = { nav.navigate(Screen.AddTransaction.go()) }, onEdit = { id -> nav.navigate(Screen.EditTransaction.go(id)) }) }
            composable(Screen.Reports.route)      { ReportsScreen(reportVM) }
            composable(Screen.Settings.route)     {
                SettingsScreen(settingsVM,
                    onPayees     = { nav.navigate(Screen.Payees.route) },
                    onCategories = { nav.navigate(Screen.Categories.route) },
                    onSchedules  = { nav.navigate(Screen.Schedules.route) },
                    onRules      = { nav.navigate(Screen.Rules.route) },
                    onThemeChange = onThemeChange)
            }

            composable(Screen.AccountDetail.route,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { back ->
                val id = back.arguments?.getString("id") ?: return@composable
                AccountDetailScreen(id, txVM,
                    onBack = { nav.popBackStack() },
                    onAdd  = { aid -> nav.navigate(Screen.AddTransaction.go(aid)) },
                    onEdit = { txId -> nav.navigate(Screen.EditTransaction.go(txId)) })
            }

            composable("add_tx?aid={aid}",
                arguments = listOf(navArgument("aid") { type = NavType.StringType; nullable = true; defaultValue = null })
            ) { back ->
                AddTransactionScreen(txVM, preselectedAid = back.arguments?.getString("aid"), onBack = { nav.popBackStack() })
            }

            composable(Screen.EditTransaction.route,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { back ->
                val id = back.arguments?.getString("id") ?: return@composable
                AddTransactionScreen(txVM, editTxId = id, onBack = { nav.popBackStack() })
            }

            composable(Screen.Payees.route)     { PayeesScreen(payeeVM)     { nav.popBackStack() } }
            composable(Screen.Categories.route) { CategoriesScreen(catVM)   { nav.popBackStack() } }
            composable(Screen.Schedules.route)  { ScheduleScreen(scheduleVM){ nav.popBackStack() } }
            composable(Screen.Rules.route)      { RulesScreen(ruleVM)       { nav.popBackStack() } }
        }
    }
}
