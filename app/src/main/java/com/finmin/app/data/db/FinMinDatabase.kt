package com.finmin.app.data.db

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import com.finmin.app.data.db.dao.*
import com.finmin.app.data.db.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class Converters {
    @TypeConverter fun fromAccountType(v: AccountType) = v.name
    @TypeConverter fun toAccountType(v: String) = AccountType.entries.firstOrNull { it.name == v } ?: AccountType.CHECKING
    @TypeConverter fun fromFreq(v: ScheduleFrequency) = v.name
    @TypeConverter fun toFreq(v: String) = ScheduleFrequency.entries.firstOrNull { it.name == v } ?: ScheduleFrequency.MONTHLY
}

@Database(
    entities = [Account::class, CategoryGroup::class, Category::class, Payee::class,
                FinTransaction::class, BudgetMonth::class, Rule::class, ScheduledTransaction::class],
    version = 1, exportSchema = false
)
@TypeConverters(Converters::class)
abstract class FinMinDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryGroupDao(): CategoryGroupDao
    abstract fun categoryDao(): CategoryDao
    abstract fun payeeDao(): PayeeDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetMonthDao(): BudgetMonthDao
    abstract fun ruleDao(): RuleDao
    abstract fun scheduledTransactionDao(): ScheduledTransactionDao

    companion object {
        @Volatile private var INSTANCE: FinMinDatabase? = null

        fun getInstance(ctx: Context): FinMinDatabase = INSTANCE ?: synchronized(this) {
            Room.databaseBuilder(ctx.applicationContext, FinMinDatabase::class.java, "finmin.db")
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        INSTANCE?.let { database ->
                            CoroutineScope(Dispatchers.IO).launch { seed(database) }
                        }
                    }
                }).build().also { INSTANCE = it }
        }

        private suspend fun seed(db: FinMinDatabase) {
            val incomeGid = "grp-income"
            val billsGid  = "grp-bills"
            val livingGid = "grp-living"
            val savingsGid= "grp-savings"

            db.categoryGroupDao().insert(CategoryGroup(id = incomeGid,  name = "Income",             isIncome = true,  sortOrder = 0))
            db.categoryGroupDao().insert(CategoryGroup(id = billsGid,   name = "Bills",               isIncome = false, sortOrder = 1))
            db.categoryGroupDao().insert(CategoryGroup(id = livingGid,  name = "Everyday Expenses",   isIncome = false, sortOrder = 2))
            db.categoryGroupDao().insert(CategoryGroup(id = savingsGid, name = "Savings Goals",       isIncome = false, sortOrder = 3))

            db.categoryDao().insert(Category(id = "cat-income",     groupId = incomeGid,  name = "Income",         isIncome = true, sortOrder = 0))
            listOf("Rent/Mortgage","Phone","Internet","Utilities","Insurance").forEachIndexed { i, n ->
                db.categoryDao().insert(Category(groupId = billsGid,   name = n, sortOrder = i))
            }
            listOf("Groceries","Dining Out","Coffee","Transportation","Entertainment").forEachIndexed { i, n ->
                db.categoryDao().insert(Category(groupId = livingGid,  name = n, sortOrder = i))
            }
            listOf("Emergency Fund","Vacation","New Car").forEachIndexed { i, n ->
                db.categoryDao().insert(Category(groupId = savingsGid, name = n, sortOrder = i))
            }
        }
    }
}
