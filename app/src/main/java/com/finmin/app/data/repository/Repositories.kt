package com.finmin.app.data.repository

import com.finmin.app.data.db.FinMinDatabase
import com.finmin.app.data.db.entity.*
import com.finmin.app.util.DateUtils
import kotlinx.coroutines.flow.first
import java.util.UUID

class AccountRepository(private val db: FinMinDatabase) {
    fun getAllActive() = db.accountDao().getAllActive()
    fun getAll()       = db.accountDao().getAll()
    fun getByIdFlow(id: String) = db.accountDao().getByIdFlow(id)
    suspend fun getById(id: String) = db.accountDao().getById(id)

    suspend fun insert(a: Account) {
        db.accountDao().insert(a)
        if (db.payeeDao().getTransferPayee(a.id) == null)
            db.payeeDao().insert(Payee(name = "Transfer: ${a.name}", transferAccountId = a.id))
    }
    suspend fun update(a: Account) {
        db.accountDao().update(a)
        db.payeeDao().getTransferPayee(a.id)?.let { db.payeeDao().update(it.copy(name = "Transfer: ${a.name}")) }
    }
    suspend fun setClosed(id: String, v: Boolean) = db.accountDao().setClosed(id, v)
    suspend fun delete(a: Account) = db.accountDao().delete(a)
    suspend fun recalc(id: String) {
        val bal = db.transactionDao().workingBalance(id) ?: 0L
        db.accountDao().updateBalance(id, bal)
    }
}

class CategoryRepository(private val db: FinMinDatabase) {
    fun getAllGroups()      = db.categoryGroupDao().getAll()
    fun getAllCategories()  = db.categoryDao().getAll()
    suspend fun getGroupById(id: String)  = db.categoryGroupDao().getById(id)
    suspend fun getCategoryById(id: String) = db.categoryDao().getById(id)
    suspend fun getIncomeGroup() = db.categoryGroupDao().getIncomeGroup()
    suspend fun insertGroup(g: CategoryGroup) = db.categoryGroupDao().insert(g)
    suspend fun updateGroup(g: CategoryGroup) = db.categoryGroupDao().update(g)
    suspend fun deleteGroup(g: CategoryGroup) = db.categoryGroupDao().delete(g)
    suspend fun insertCategory(c: Category) = db.categoryDao().insert(c)
    suspend fun updateCategory(c: Category) = db.categoryDao().update(c)
    suspend fun deleteCategory(c: Category) = db.categoryDao().delete(c)
    suspend fun nextGroupOrder() = (db.categoryGroupDao().maxSortOrder() ?: 0) + 1
    suspend fun nextCatOrder(gid: String) = (db.categoryDao().maxSortOrderInGroup(gid) ?: 0) + 1
}

class PayeeRepository(private val db: FinMinDatabase) {
    fun getAll() = db.payeeDao().getAll()
    fun getAllIncludingTransfer() = db.payeeDao().getAllIncludingTransfer()
    suspend fun getById(id: String)   = db.payeeDao().getById(id)
    suspend fun getByName(n: String)  = db.payeeDao().getByName(n)
    suspend fun search(q: String)     = db.payeeDao().search(q)
    suspend fun getTransferPayee(aid: String) = db.payeeDao().getTransferPayee(aid)
    suspend fun insert(p: Payee) = db.payeeDao().insert(p)
    suspend fun update(p: Payee) = db.payeeDao().update(p)
    suspend fun delete(p: Payee) = db.payeeDao().delete(p)
    suspend fun rename(id: String, name: String) = db.payeeDao().rename(id, name)
    suspend fun findOrCreate(name: String): Payee {
        val t = name.trim()
        return db.payeeDao().getByName(t) ?: Payee(name = t).also { db.payeeDao().insert(it) }
    }
}

class TransactionRepository(private val db: FinMinDatabase) {
    fun getByAccount(aid: String) = db.transactionDao().getByAccount(aid)
    fun getAll()                  = db.transactionDao().getAll()
    suspend fun getById(id: String) = db.transactionDao().getById(id)

    suspend fun insert(tx: FinTransaction) {
        db.transactionDao().insert(tx)
        recalc(tx.accountId)
    }

    suspend fun insertTransfer(tx: FinTransaction, toAccountId: String, toPayeeId: String?) {
        val paired = tx.copy(
            id = UUID.randomUUID().toString(),
            accountId = toAccountId,
            payeeId = toPayeeId,
            amount = -tx.amount,
            transferId = tx.id
        )
        val linked = tx.copy(transferId = paired.id)
        db.transactionDao().insert(linked)
        db.transactionDao().insert(paired)
        recalc(tx.accountId)
        recalc(toAccountId)
    }

    suspend fun update(tx: FinTransaction) {
        val old = db.transactionDao().getById(tx.id)
        db.transactionDao().update(tx)
        recalc(tx.accountId)
        if (old != null && old.accountId != tx.accountId) recalc(old.accountId)
        if (tx.transferId != null) {
            db.transactionDao().getTransferPair(tx.id)?.let { pair ->
                db.transactionDao().update(pair.copy(amount = -tx.amount, date = tx.date, notes = tx.notes, cleared = tx.cleared))
                recalc(pair.accountId)
            }
        }
    }

    suspend fun delete(tx: FinTransaction) {
        if (tx.isParent) db.transactionDao().deleteChildren(tx.id)
        if (tx.transferId != null) {
            db.transactionDao().getTransferPair(tx.id)?.let { p ->
                db.transactionDao().delete(p); recalc(p.accountId)
            }
        }
        db.transactionDao().delete(tx)
        recalc(tx.accountId)
    }

    suspend fun setCleared(id: String, v: Boolean) {
        db.transactionDao().setCleared(id, v)
        db.transactionDao().getById(id)?.let { recalc(it.accountId) }
    }

    suspend fun reconcile(aid: String) = db.transactionDao().reconcile(aid)

    suspend fun getIncome(month: String) =
        db.transactionDao().totalIncome(DateUtils.monthStart(month), DateUtils.monthEnd(month)) ?: 0L
    suspend fun getExpenses(month: String) =
        db.transactionDao().totalExpenses(DateUtils.monthStart(month), DateUtils.monthEnd(month)) ?: 0L
    suspend fun getSpent(cid: String, month: String) =
        db.transactionDao().spentForCategory(cid, DateUtils.monthStart(month), DateUtils.monthEnd(month)) ?: 0L
    suspend fun getCategorySpending(s: Long, e: Long) = db.transactionDao().categorySpending(s, e)
    suspend fun getForRange(s: Long, e: Long) = db.transactionDao().getForRange(s, e)
    suspend fun clearedBalance(aid: String) = db.transactionDao().clearedBalance(aid) ?: 0L
    suspend fun workingBalance(aid: String) = db.transactionDao().workingBalance(aid) ?: 0L

    private suspend fun recalc(aid: String) {
        val bal = db.transactionDao().workingBalance(aid) ?: 0L
        db.accountDao().updateBalance(aid, bal)
    }
}

class BudgetRepository(private val db: FinMinDatabase) {
    fun getForMonth(month: String) = db.budgetMonthDao().getForMonth(month)
    suspend fun getCell(month: String, cid: String) = db.budgetMonthDao().getCell(month, cid)

    suspend fun setBudget(month: String, cid: String, amount: Long) {
        if (amount == 0L) db.budgetMonthDao().deleteCell(month, cid)
        else db.budgetMonthDao().upsert(BudgetMonth(month = month, categoryId = cid, budgeted = amount))
    }

    suspend fun getAvailable(cid: String, month: String, txRepo: TransactionRepository): Long {
        val budgeted = db.budgetMonthDao().getCell(month, cid)?.budgeted ?: 0L
        val spent    = txRepo.getSpent(cid, month)
        return budgeted + spent
    }

    suspend fun toBudget(month: String, txRepo: TransactionRepository): Long {
        val income    = txRepo.getIncome(month)
        val budgeted  = db.budgetMonthDao().totalBudgeted(month) ?: 0L
        return income - budgeted
    }
}
