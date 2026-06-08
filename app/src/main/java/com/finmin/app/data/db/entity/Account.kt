package com.finmin.app.data.db.entity
import androidx.room.*
import java.util.UUID

enum class AccountType(val displayName: String) {
    CHECKING("Checking"), SAVINGS("Savings"), CREDIT_CARD("Credit Card"),
    INVESTMENT("Investment"), MORTGAGE("Mortgage"), DEBT("Debt"), OTHER("Other")
}

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: AccountType = AccountType.CHECKING,
    val balance: Long = 0L,
    @ColumnInfo(name = "off_budget") val offBudget: Boolean = false,
    val closed: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)
