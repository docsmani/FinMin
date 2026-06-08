package com.finmin.app.data.db.entity
import androidx.room.*
import java.util.UUID

@Entity(
    tableName = "transactions",
    foreignKeys = [ForeignKey(
        entity = Account::class, parentColumns = ["id"], childColumns = ["account_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("account_id"), Index("date"), Index("category_id"), Index("parent_id")]
)
data class FinTransaction(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "account_id")     val accountId: String,
    @ColumnInfo(name = "payee_id")       val payeeId: String? = null,
    @ColumnInfo(name = "category_id")    val categoryId: String? = null,
    val amount: Long = 0L,
    val date: Long = System.currentTimeMillis(),
    val notes: String = "",
    val cleared: Boolean = false,
    val reconciled: Boolean = false,
    @ColumnInfo(name = "transfer_id")    val transferId: String? = null,
    @ColumnInfo(name = "is_parent")      val isParent: Boolean = false,
    @ColumnInfo(name = "parent_id")      val parentId: String? = null,
    @ColumnInfo(name = "imported_payee") val importedPayee: String? = null,
    @ColumnInfo(name = "starting_balance") val startingBalance: Boolean = false,
    @ColumnInfo(name = "schedule_id")    val scheduleId: String? = null,
    @ColumnInfo(name = "created_at")     val createdAt: Long = System.currentTimeMillis()
)
