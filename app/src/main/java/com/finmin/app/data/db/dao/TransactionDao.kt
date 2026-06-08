package com.finmin.app.data.db.dao
import androidx.room.*
import com.finmin.app.data.db.entity.FinTransaction
import kotlinx.coroutines.flow.Flow

data class CategorySpending(val category_id: String, val total: Long)

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE account_id=:aid AND parent_id IS NULL ORDER BY date DESC,created_at DESC")
    fun getByAccount(aid: String): Flow<List<FinTransaction>>

    @Query("SELECT * FROM transactions WHERE parent_id IS NULL AND starting_balance=0 ORDER BY date DESC,created_at DESC")
    fun getAll(): Flow<List<FinTransaction>>

    @Query("SELECT * FROM transactions WHERE id=:id")
    suspend fun getById(id: String): FinTransaction?

    @Query("SELECT * FROM transactions WHERE transfer_id=:tid LIMIT 1")
    suspend fun getTransferPair(tid: String): FinTransaction?

    @Query("SELECT * FROM transactions WHERE parent_id=:pid ORDER BY created_at")
    suspend fun getChildren(pid: String): List<FinTransaction>

    @Query("SELECT SUM(amount) FROM transactions WHERE account_id=:aid AND starting_balance=0")
    suspend fun workingBalance(aid: String): Long?

    @Query("SELECT SUM(amount) FROM transactions WHERE account_id=:aid AND cleared=1 AND starting_balance=0")
    suspend fun clearedBalance(aid: String): Long?

    @Query("""SELECT SUM(amount) FROM transactions
        WHERE account_id IN (SELECT id FROM accounts WHERE off_budget=0)
        AND category_id IN (SELECT id FROM categories WHERE is_income=1)
        AND date>=:s AND date<:e AND parent_id IS NULL AND starting_balance=0""")
    suspend fun totalIncome(s: Long, e: Long): Long?

    @Query("""SELECT SUM(amount) FROM transactions
        WHERE account_id IN (SELECT id FROM accounts WHERE off_budget=0)
        AND category_id IN (SELECT id FROM categories WHERE is_income=0)
        AND date>=:s AND date<:e AND parent_id IS NULL AND starting_balance=0""")
    suspend fun totalExpenses(s: Long, e: Long): Long?

    @Query("""SELECT SUM(amount) FROM transactions
        WHERE category_id=:cid AND date>=:s AND date<:e AND parent_id IS NULL AND starting_balance=0""")
    suspend fun spentForCategory(cid: String, s: Long, e: Long): Long?

    @Query("""SELECT category_id, SUM(amount) as total FROM transactions
        WHERE date>=:s AND date<:e AND category_id IS NOT NULL
        AND parent_id IS NULL AND starting_balance=0
        AND account_id IN (SELECT id FROM accounts WHERE off_budget=0)
        GROUP BY category_id""")
    suspend fun categorySpending(s: Long, e: Long): List<CategorySpending>

    @Query("SELECT * FROM transactions WHERE starting_balance=0 AND parent_id IS NULL AND date>=:s AND date<:e ORDER BY date DESC")
    suspend fun getForRange(s: Long, e: Long): List<FinTransaction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(t: FinTransaction)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<FinTransaction>)

    @Update
    suspend fun update(t: FinTransaction)

    @Delete
    suspend fun delete(t: FinTransaction)

    @Query("DELETE FROM transactions WHERE id=:id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM transactions WHERE parent_id=:pid")
    suspend fun deleteChildren(pid: String)

    @Query("UPDATE transactions SET cleared=:cleared WHERE id=:id")
    suspend fun setCleared(id: String, cleared: Boolean)

    @Query("UPDATE transactions SET reconciled=1,cleared=1 WHERE account_id=:aid AND cleared=1")
    suspend fun reconcile(aid: String)
}
