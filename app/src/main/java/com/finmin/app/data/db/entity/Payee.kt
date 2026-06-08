package com.finmin.app.data.db.entity
import androidx.room.*
import java.util.UUID

@Entity(tableName = "payees")
data class Payee(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    @ColumnInfo(name = "transfer_account_id") val transferAccountId: String? = null,
    val notes: String = "",
    val favorite: Boolean = false
)
