package com.finmin.app.data.db.entity
import androidx.room.*
import java.util.UUID

@Entity(
    tableName = "categories",
    foreignKeys = [ForeignKey(
        entity = CategoryGroup::class, parentColumns = ["id"], childColumns = ["group_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("group_id")]
)
data class Category(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "group_id") val groupId: String,
    val name: String,
    val hidden: Boolean = false,
    @ColumnInfo(name = "is_income") val isIncome: Boolean = false,
    val notes: String = "",
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0
)
