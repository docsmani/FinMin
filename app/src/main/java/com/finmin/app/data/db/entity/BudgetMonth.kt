package com.finmin.app.data.db.entity
import androidx.room.*

@Entity(
    tableName = "budget_months",
    primaryKeys = ["month", "category_id"],
    foreignKeys = [ForeignKey(
        entity = Category::class, parentColumns = ["id"], childColumns = ["category_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("category_id")]
)
data class BudgetMonth(
    val month: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val budgeted: Long = 0L,
    val notes: String = "",
    val carryover: Boolean = false
)
