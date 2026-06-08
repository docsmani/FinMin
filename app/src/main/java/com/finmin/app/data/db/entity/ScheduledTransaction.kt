package com.finmin.app.data.db.entity
import androidx.room.*
import java.util.UUID

enum class ScheduleFrequency(val displayName: String) {
    DAILY("Daily"), WEEKLY("Weekly"), BIWEEKLY("Every 2 Weeks"),
    MONTHLY("Monthly"), QUARTERLY("Every 3 Months"), YEARLY("Yearly")
}

@Entity(tableName = "scheduled_transactions")
data class ScheduledTransaction(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "account_id")  val accountId: String,
    @ColumnInfo(name = "payee_id")    val payeeId: String? = null,
    @ColumnInfo(name = "category_id") val categoryId: String? = null,
    val amount: Long = 0L,
    @ColumnInfo(name = "next_date")   val nextDate: Long,
    val frequency: ScheduleFrequency = ScheduleFrequency.MONTHLY,
    @ColumnInfo(name = "end_date")    val endDate: Long? = null,
    val notes: String = "",
    val completed: Boolean = false,
    val name: String = ""
)
