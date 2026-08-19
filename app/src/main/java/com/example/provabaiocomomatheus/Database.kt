package com.example.provabaiocomomatheus

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val vehicle: String,
    val plate: String
)

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val username: String,
    val password: String,
    val role: String
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val id: String,
    val clientId: String?,
    val serviceName: String,
    val observations: String,
    val date: String,
    val status: String,
    val discount: Double,
    val estimatedDays: String
)

@Entity(tableName = "budget_items")
data class BudgetItemEntity(
    @PrimaryKey val id: String,
    val budgetId: String,
    val name: String,
    val type: String,
    val value: Double,
    val quantity: Int,
    val costPrice: Double,
    val profit: Double,
    val deadline: String
)

@Entity(tableName = "cash_transactions")
data class CashTransactionEntity(
    @PrimaryKey val id: String,
    val description: String,
    val value: Double,
    val type: String,
    val date: String
)

data class BudgetWithItems(
    @Embedded val budget: BudgetEntity,
    @Relation(parentColumn = "id", entityColumn = "budgetId")
    val items: List<BudgetItemEntity>,
    @Relation(parentColumn = "clientId", entityColumn = "id")
    val client: ClientEntity?
)

@Dao
interface OficinaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgetItem(item: BudgetItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: CashTransactionEntity)

    @Transaction
    @Query("SELECT * FROM budgets")
    fun getFullBudgets(): Flow<List<BudgetWithItems>>

    @Query("SELECT * FROM cash_transactions")
    fun getAllTransactions(): Flow<List<CashTransactionEntity>>

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudget(id: String)

    @Query("DELETE FROM budget_items WHERE budgetId = :budgetId")
    suspend fun deleteItemsByBudget(budgetId: String)

    @Query("DELETE FROM cash_transactions WHERE id = :id")
    suspend fun deleteTransaction(id: String)

    @Query("UPDATE budgets SET status = :status WHERE id = :id")
    suspend fun updateBudgetStatus(id: String, status: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUser(userId: String)
}

@Database(entities = [ClientEntity::class, UserEntity::class, BudgetEntity::class, BudgetItemEntity::class, CashTransactionEntity::class], version = 7, exportSchema = false)
abstract class OficinaDatabase : RoomDatabase() {
    abstract fun dao(): OficinaDao
    companion object {
        @Volatile private var INSTANCE: OficinaDatabase? = null
        fun getDatabase(context: Context): OficinaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(context.applicationContext, OficinaDatabase::class.java, "oficina_db")
                    .fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
