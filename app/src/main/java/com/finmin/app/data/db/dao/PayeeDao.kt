package com.finmin.app.data.db.dao
import androidx.room.*
import com.finmin.app.data.db.entity.Payee
import kotlinx.coroutines.flow.Flow

@Dao
interface PayeeDao {
    @Query("SELECT * FROM payees WHERE transfer_account_id IS NULL ORDER BY favorite DESC,name")
    fun getAll(): Flow<List<Payee>>

    @Query("SELECT * FROM payees ORDER BY name")
    fun getAllIncludingTransfer(): Flow<List<Payee>>

    @Query("SELECT * FROM payees WHERE id=:id")
    suspend fun getById(id: String): Payee?

    @Query("SELECT * FROM payees WHERE transfer_account_id=:accountId LIMIT 1")
    suspend fun getTransferPayee(accountId: String): Payee?

    @Query("SELECT * FROM payees WHERE LOWER(name)=LOWER(:name) LIMIT 1")
    suspend fun getByName(name: String): Payee?

    @Query("SELECT * FROM payees WHERE name LIKE '%'||:q||'%' AND transfer_account_id IS NULL ORDER BY name LIMIT 8")
    suspend fun search(q: String): List<Payee>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(p: Payee)

    @Update
    suspend fun update(p: Payee)

    @Delete
    suspend fun delete(p: Payee)

    @Query("UPDATE payees SET name=:name WHERE id=:id")
    suspend fun rename(id: String, name: String)
}
