package com.finmin.app.data.db.dao
import androidx.room.*
import com.finmin.app.data.db.entity.Account
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE closed=0 ORDER BY sort_order,name")
    fun getAllActive(): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE off_budget=0 AND closed=0 ORDER BY sort_order")
    fun getBudget(): Flow<List<Account>>

    @Query("SELECT * FROM accounts ORDER BY sort_order")
    fun getAll(): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE id=:id")
    suspend fun getById(id: String): Account?

    @Query("SELECT * FROM accounts WHERE id=:id")
    fun getByIdFlow(id: String): Flow<Account?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: Account)

    @Update
    suspend fun update(account: Account)

    @Query("UPDATE accounts SET balance=:balance WHERE id=:id")
    suspend fun updateBalance(id: String, balance: Long)

    @Query("UPDATE accounts SET closed=:closed WHERE id=:id")
    suspend fun setClosed(id: String, closed: Boolean)

    @Delete
    suspend fun delete(account: Account)
}
