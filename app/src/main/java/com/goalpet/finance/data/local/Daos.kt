package com.goalpet.finance.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallets ORDER BY CASE type WHEN 'MAIN' THEN 0 WHEN 'SPENDING' THEN 1 WHEN 'SAVINGS' THEN 2 WHEN 'INVESTMENT' THEN 3 WHEN 'CUSTOM' THEN 4 ELSE 5 END, createdAt ASC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WalletEntity?

    @Query("SELECT COUNT(*) FROM wallets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(wallet: WalletEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(wallets: List<WalletEntity>)

    @Query("UPDATE wallets SET balance = :newBalance WHERE id = :id")
    suspend fun updateBalance(id: String, newBalance: Long)

    @Query("UPDATE wallets SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)

    @Query("UPDATE wallets SET name = :name WHERE id = :id")
    suspend fun updateName(id: String, name: String)
}

@Dao
interface GoalDao {
    @Query(
        """
        SELECT g.id, g.name, g.description, g.reason, g.icon, g.targetAmount,
               g.deadlineEpochDay, g.startEpochDay, g.status, g.walletId,
               g.petSpecies, g.petName, g.highestStageUnlocked, g.createdAt, g.completedAt,
               w.balance AS currentBalance
        FROM goals g
        INNER JOIN wallets w ON g.walletId = w.id
        ORDER BY CASE g.status WHEN 'ACTIVE' THEN 0 WHEN 'PAUSED' THEN 1 WHEN 'COMPLETED' THEN 2 ELSE 3 END,
                 g.createdAt DESC
        """
    )
    fun observeGoalsWithBalance(): Flow<List<GoalWithBalance>>

    @Query(
        """
        SELECT g.id, g.name, g.description, g.reason, g.icon, g.targetAmount,
               g.deadlineEpochDay, g.startEpochDay, g.status, g.walletId,
               g.petSpecies, g.petName, g.highestStageUnlocked, g.createdAt, g.completedAt,
               w.balance AS currentBalance
        FROM goals g
        INNER JOIN wallets w ON g.walletId = w.id
        WHERE g.id = :goalId
        LIMIT 1
        """
    )
    fun observeGoalWithBalance(goalId: String): Flow<GoalWithBalance?>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GoalEntity?

    @Query("SELECT * FROM goals WHERE walletId = :walletId LIMIT 1")
    suspend fun getByWalletId(walletId: String): GoalEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(goal: GoalEntity)

    @Update
    suspend fun update(goal: GoalEntity)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE walletId = :walletId OR fromWalletId = :walletId OR toWalletId = :walletId ORDER BY timestamp DESC")
    fun observeForWallet(walletId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE walletId = :walletId OR fromWalletId = :walletId OR toWalletId = :walletId")
    suspend fun countForWallet(walletId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(tx: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE isHidden = 0 ORDER BY isIncome ASC, sortOrder ASC, groupName ASC, detailName ASC")
    fun observeVisible(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: CategoryEntity)
}

@Dao
interface PetMilestoneDao {
    @Query("SELECT * FROM pet_milestones WHERE goalId = :goalId ORDER BY achievedAt DESC")
    fun observeForGoal(goalId: String): Flow<List<PetMilestoneEntity>>

    @Query("SELECT * FROM pet_milestones ORDER BY achievedAt DESC LIMIT 1")
    fun observeLatest(): Flow<PetMilestoneEntity?>

    @Query("SELECT code FROM pet_milestones WHERE goalId = :goalId")
    suspend fun getCodesForGoal(goalId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(milestone: PetMilestoneEntity)
}
