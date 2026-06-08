package com.finmin.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    object Budget      : Screen("budget")
    object Accounts    : Screen("accounts")
    object Transactions: Screen("transactions")
    object Reports     : Screen("reports")
    object Settings    : Screen("settings")
    object AccountDetail : Screen("account/{id}") { fun go(id: String) = "account/$id" }
    object AddTransaction: Screen("add_tx?aid={aid}") {
        fun go(aid: String? = null) = if (aid != null) "add_tx?aid=$aid" else "add_tx"
    }
    object EditTransaction: Screen("edit_tx/{id}") { fun go(id: String) = "edit_tx/$id" }
    object Payees    : Screen("payees")
    object Categories: Screen("categories")
    object Schedules : Screen("schedules")
    object Rules     : Screen("rules")
}

data class BottomTab(val screen: Screen, val label: String, val icon: ImageVector, val iconSel: ImageVector)

val bottomTabs = listOf(
    BottomTab(Screen.Budget,       "Budget",       Icons.Filled.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet),
    BottomTab(Screen.Accounts,     "Accounts",     Icons.Filled.AccountBalance,       Icons.Filled.AccountBalance),
    BottomTab(Screen.Transactions, "Transactions", Icons.Filled.Receipt,              Icons.Filled.Receipt),
    BottomTab(Screen.Reports,      "Reports",      Icons.Filled.BarChart,             Icons.Filled.BarChart),
    BottomTab(Screen.Settings,     "Settings",     Icons.Filled.Settings,             Icons.Filled.Settings)
)
