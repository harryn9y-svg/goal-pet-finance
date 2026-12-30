package com.goalpet.finance.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class WalletType {
    MAIN,
    SPENDING,
    SAVINGS,
    INVESTMENT,
    CUSTOM,
    GOAL
}

enum class GoalStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ARCHIVED
}

enum class TransactionType {
    INCOME,
    EXPENSE,
    TRANSFER
}

enum class PetSpecies(
    val displayName: String,
    val speciesLabel: String,
    val defaultName: String
) {
    MOCHI("Mochi", "Mèo Mây", "Mochi"),
    KITSUNE("Kitsune", "Cáo Sakura", "Kitsune"),
    POKO("Poko", "Rùa Ngọc", "Poko")
}

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: WalletType,
    /** Stored in integer VND minor units to avoid floating-point drift. Never negative. */
    val balance: Long = 0L,
    val icon: String = "👛",
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goals",
    foreignKeys = [
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["walletId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["walletId"], unique = true)]
)
data class GoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val reason: String = "",
    val icon: String = "🎯",
    val targetAmount: Long,
    val deadlineEpochDay: Long? = null,
    val startEpochDay: Long,
    val status: GoalStatus = GoalStatus.ACTIVE,
    /** 1-to-1 link to dedicated Goal Wallet. Goal balance is always read from this wallet. */
    val walletId: String,
    val petSpecies: PetSpecies = PetSpecies.MOCHI,
    val petName: String = "Mochi",
    /** Highest unlocked evolution stage (0..4). Never decreases on withdrawal. */
    val highestStageUnlocked: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["walletId"]),
        Index(value = ["fromWalletId"]),
        Index(value = ["toWalletId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: TransactionType,
    val amount: Long,
    /** Used for INCOME (always MAIN) and EXPENSE (default SPENDING). */
    val walletId: String? = null,
    /** Used for TRANSFER (one side must be MAIN). */
    val fromWalletId: String? = null,
    val toWalletId: String? = null,
    val categoryGroup: String = "",
    val categoryDetail: String = "",
    /** Independent attribute for EXPENSE: Planned/Considered vs Unexpected. */
    val isPlanned: Boolean = true,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val groupName: String,
    val detailName: String,
    val isIncome: Boolean = false,
    val isHidden: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "pet_milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["goalId"])]
)
data class PetMilestoneEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    /** CREATED, PCT_25, PCT_50, PCT_75, COMPLETED, POST_COMPLETE_WITHDRAW */
    val code: String,
    val label: String,
    val achievedAt: Long = System.currentTimeMillis()
)

/**
 * Joined projection guaranteeing Goal Balance == Goal Wallet Balance (Single Source of Truth).
 */
data class GoalWithBalance(
    val id: String,
    val name: String,
    val description: String,
    val reason: String,
    val icon: String,
    val targetAmount: Long,
    val deadlineEpochDay: Long?,
    val startEpochDay: Long,
    val status: GoalStatus,
    val walletId: String,
    val petSpecies: PetSpecies,
    val petName: String,
    val highestStageUnlocked: Int,
    val createdAt: Long,
    val completedAt: Long?,
    val currentBalance: Long
) {
    val remainingAmount: Long
        get() = (targetAmount - currentBalance).coerceAtLeast(0L)

    val displayProgressPercent: Int
        get() = if (targetAmount <= 0L) 0
        else ((currentBalance.toDouble() / targetAmount.toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 100)

    val isOverTarget: Boolean
        get() = targetAmount > 0L && currentBalance > targetAmount
}

@Entity(tableName = "recurring_transactions")
data class RecurringTransactionEntity(
    @PrimaryKey val id: String,
    val type: TransactionType,
    val amount: Long,
    val walletId: String? = null,
    val fromWalletId: String? = null,
    val toWalletId: String? = null,
    val categoryGroup: String = "",
    val categoryDetail: String = "",
    val note: String = "",
    /** Day of month (1..28) when this recurring transaction is due. */
    val dayOfMonth: Int = 1,
    val isActive: Boolean = true,
    val lastExecutedEpochDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["categoryGroup"], unique = true)]
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val categoryGroup: String,
    val monthlyLimit: Long,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

