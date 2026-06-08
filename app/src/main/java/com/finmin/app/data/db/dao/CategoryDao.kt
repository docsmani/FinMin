package com.finmin.app.data.db.dao
import androidx.room.*
import com.finmin.app.data.db.entity.Category
import com.finmin.app.data.db.entity.CategoryGroup
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryGroupDao {
    @Query("SELECT * FROM category_groups ORDER BY is_income DESC,sort_order")
    fun getAll(): Flow<List<CategoryGroup>>

    @Query("SELECT * FROM category_groups WHERE id=:id")
    suspend fun getById(id: String): CategoryGroup?

    @Query("SELECT * FROM category_groups WHERE is_income=1 LIMIT 1")
    suspend fun getIncomeGroup(): CategoryGroup?

    @Query("SELECT MAX(sort_order) FROM category_groups")
    suspend fun maxSortOrder(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(g: CategoryGroup)

    @Update
    suspend fun update(g: CategoryGroup)

    @Delete
    suspend fun delete(g: CategoryGroup)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sort_order")
    fun getAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE group_id=:gid ORDER BY sort_order")
    fun getByGroup(gid: String): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE id=:id")
    suspend fun getById(id: String): Category?

    @Query("SELECT MAX(sort_order) FROM categories WHERE group_id=:gid")
    suspend fun maxSortOrderInGroup(gid: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(c: Category)

    @Update
    suspend fun update(c: Category)

    @Delete
    suspend fun delete(c: Category)
}
