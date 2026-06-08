package com.finmin.app.data.db.entity
import androidx.room.*
import java.util.UUID

@Entity(tableName = "rules")
data class Rule(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val stage: String = "pre",
    val priority: Int = 0,
    val conditions: String = "[]",
    val actions: String = "[]",
    @ColumnInfo(name = "conditions_op") val conditionsOp: String = "and",
    val enabled: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)
