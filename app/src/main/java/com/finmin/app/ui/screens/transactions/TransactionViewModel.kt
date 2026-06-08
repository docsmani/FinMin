package com.finmin.app.ui.screens.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finmin.app.data.db.entity.*
import com.finmin.app.data.repository.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TxDetail(val tx: FinTransaction, val payeeName: String?, val catName: String?, val accountName: String?)

data class TxState(
    val items: List<TxDetail> = emptyList(),
    val account: Account? = null,
    val clearedBal: Long = 0L,
    val workingBal: Long = 0L,
    val loading: Boolean = true
)

class TransactionViewModel(
    private val txRepo: TransactionRepository,
    private val accountRepo: AccountRepository,
    private val payeeRepo: PayeeRepository,
    private val catRepo: CategoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TxState())
    val state: StateFlow<TxState> = _state.asStateFlow()

    // Always-available form data using stateIn (single subscription, no leaks)
    val formAccounts: StateFlow<List<Account>> = accountRepo.getAllActive()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val formPayees: StateFlow<List<Payee>> = payeeRepo.getAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val formCategories: StateFlow<List<Category>> = catRepo.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun loadForAccount(aid: String) {
        viewModelScope.launch {
            _state.value = TxState(loading = true)
            combine(txRepo.getByAccount(aid), accountRepo.getByIdFlow(aid)) { txs, acc -> Pair(txs, acc) }
                .collect { (txs, acc) ->
                    val details = enrich(txs)
                    val cleared = txs.filter { it.cleared && !it.startingBalance }.sumOf { it.amount }
                    val working = txs.filter { !it.startingBalance }.sumOf { it.amount }
                    _state.value = TxState(details, acc, cleared, working, false)
                }
        }
    }

    fun loadAll() {
        viewModelScope.launch {
            _state.value = TxState(loading = true)
            txRepo.getAll().collect { txs ->
                _state.value = TxState(items = enrich(txs), loading = false)
            }
        }
    }

    private fun enrich(txs: List<FinTransaction>): List<TxDetail> {
        val payees   = formPayees.value
        val cats     = formCategories.value
        val accounts = formAccounts.value
        return txs.map { tx ->
            TxDetail(tx,
                payees.find   { it.id == tx.payeeId    }?.name ?: tx.importedPayee,
                cats.find     { it.id == tx.categoryId }?.name,
                accounts.find { it.id == tx.accountId  }?.name)
        }
    }

    fun toggleCleared(tx: FinTransaction) = viewModelScope.launch { txRepo.setCleared(tx.id, !tx.cleared) }
    fun delete(tx: FinTransaction)        = viewModelScope.launch { txRepo.delete(tx) }
    fun reconcile(aid: String)            = viewModelScope.launch { txRepo.reconcile(aid) }
    suspend fun getById(id: String)       = txRepo.getById(id)

    fun addTx(aid: String, payeeName: String?, cid: String?, amount: Long, date: Long, notes: String, cleared: Boolean, isTransfer: Boolean, toAid: String?) {
        viewModelScope.launch {
            if (isTransfer && toAid != null) {
                val fromPayee = payeeRepo.getTransferPayee(toAid)
                val toPayee   = payeeRepo.getTransferPayee(aid)
                txRepo.insertTransfer(
                    FinTransaction(accountId = aid, payeeId = fromPayee?.id, amount = -amount, date = date, notes = notes, cleared = cleared),
                    toAid, toPayee?.id
                )
            } else {
                val payee = if (!payeeName.isNullOrBlank()) payeeRepo.findOrCreate(payeeName) else null
                txRepo.insert(FinTransaction(accountId = aid, payeeId = payee?.id, categoryId = cid, amount = amount, date = date, notes = notes, cleared = cleared))
            }
        }
    }

    fun updateTx(existing: FinTransaction, payeeName: String?, cid: String?, amount: Long, date: Long, notes: String, cleared: Boolean) {
        viewModelScope.launch {
            val payee = if (!payeeName.isNullOrBlank()) payeeRepo.findOrCreate(payeeName) else null
            txRepo.update(existing.copy(payeeId = payee?.id ?: existing.payeeId, categoryId = cid, amount = amount, date = date, notes = notes, cleared = cleared))
        }
    }
}
