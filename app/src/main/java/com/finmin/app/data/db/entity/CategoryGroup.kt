package com.finmin.app.data.db.entity
import androidx.room.*
import java.util.UUID

@Entity(tableName = "category_groups")
data class CategoryGroup(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    @ColumnInfo(name = "is_income") val isIncome: Boolean = false,
    val hidden: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0
)
