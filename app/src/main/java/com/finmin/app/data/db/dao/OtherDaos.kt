package com.finmin.app.data.db.dao
import androidx.room.*
import com.finmin.app.data.db.entity.BudgetMonth
import com.finmin.app.data.db.entity.Rule
import com.finmin.app.data.db.entity.ScheduledTransaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetMonthDao {
    @Query("SELECT * FROM budget_months WHERE month=:month")
    fun getForMonth(month: String): Flow<List<BudgetMonth>>

    @Query("SELECT * FROM budget_months WHERE month=:month")
    suspend fun getForMonthSync(month: String): List<BudgetMonth>

    @Query("SELECT * FROM budget_months WHERE month=:month AND category_id=:cid")
    suspend fun getCell(month: String, cid: String): BudgetMonth?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(b: BudgetMonth)

    @Query("DELETE FROM budget_months WHERE month=:month AND category_id=:cid")
    suspend fun deleteCell(month: String, cid: String)

    @Query("SELECT SUM(budgeted) FROM budget_months WHERE month=:month AND category_id IN (SELECT id FROM categories WHERE is_income=0)")
    suspend fun totalBudgeted(month: String): Long?
}

@Dao
interface RuleDao {
    @Query("SELECT * FROM rules ORDER BY priority,created_at")
    fun getAll(): Flow<List<Rule>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(r: Rule)

    @Update
    suspend fun update(r: Rule)

    @Delete
    suspend fun delete(r: Rule)
}

@Dao
interface ScheduledTransactionDao {
    @Query("SELECT * FROM scheduled_transactions WHERE completed=0 ORDER BY next_date")
    fun getActive(): Flow<List<ScheduledTransaction>>

    @Query("SELECT * FROM scheduled_transactions WHERE id=:id")
    suspend fun getById(id: String): ScheduledTransaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(s: ScheduledTransaction)

    @Update
    suspend fun update(s: ScheduledTransaction)

    @Delete
    suspend fun delete(s: ScheduledTransaction)

    @Query("UPDATE scheduled_transactions SET next_date=:d WHERE id=:id")
    suspend fun updateNextDate(id: String, d: Long)

    @Query("UPDATE scheduled_transactions SET completed=1 WHERE id=:id")
    suspend fun complete(id: String)
}
