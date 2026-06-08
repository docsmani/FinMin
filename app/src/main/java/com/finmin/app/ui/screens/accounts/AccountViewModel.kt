package com.finmin.app.ui.screens.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finmin.app.data.db.entity.Account
import com.finmin.app.data.db.entity.AccountType
import com.finmin.app.data.db.entity.FinTransaction
import com.finmin.app.data.repository.AccountRepository
import com.finmin.app.data.repository.TransactionRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AccountsState(
    val budget: List<Account> = emptyList(),
    val offBudget: List<Account> = emptyList(),
    val closed: List<Account> = emptyList(),
    val netWorth: Long = 0L,
    val loading: Boolean = true
)

class AccountViewModel(
    private val accountRepo: AccountRepository,
    private val txRepo: TransactionRepository
) : ViewModel() {
    private val _state = MutableStateFlow(AccountsState())
    val state: StateFlow<AccountsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            accountRepo.getAllActive().collect { accounts ->
                _state.value = AccountsState(
                    budget    = accounts.filter { !it.offBudget && !it.closed },
                    offBudget = accounts.filter {  it.offBudget && !it.closed },
                    closed    = accounts.filter {  it.closed },
                    netWorth  = accounts.filter { !it.closed }.sumOf { it.balance },
                    loading   = false
                )
            }
        }
    }

    fun add(name: String, type: AccountType, startBal: Long, offBudget: Boolean, notes: String) {
        viewModelScope.launch {
            val a = Account(name = name.trim(), type = type, offBudget = offBudget, notes = notes, balance = startBal)
            accountRepo.insert(a)
            if (startBal != 0L) {
                txRepo.insert(FinTransaction(
                    accountId = a.id,
                    categoryId = if (!offBudget) "cat-income" else null,
                    amount = startBal, startingBalance = true, cleared = true, notes = "Starting Balance"
                ))
            }
        }
    }
    fun update(a: Account) = viewModelScope.launch { accountRepo.update(a) }
    fun close(a: Account)  = viewModelScope.launch { accountRepo.setClosed(a.id, true) }
    fun reopen(a: Account) = viewModelScope.launch { accountRepo.setClosed(a.id, false) }
    fun delete(a: Account) = viewModelScope.launch { accountRepo.delete(a) }
}
