package com.goalpet.finance.data

import androidx.room.withTransaction
import com.goalpet.finance.data.local.AppDatabase
import com.goalpet.finance.data.local.BudgetEntity
import com.goalpet.finance.data.local.CategoryEntity
import com.goalpet.finance.data.local.GoalEntity
import com.goalpet.finance.data.local.GoalStatus
import com.goalpet.finance.data.local.GoalWithBalance
import com.goalpet.finance.data.local.PetMilestoneEntity
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.data.local.RecurringTransactionEntity
import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.data.local.WalletEntity
import com.goalpet.finance.data.local.WalletType
import com.goalpet.finance.domain.formatVnd
import com.goalpet.finance.domain.petStageForPercent
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

sealed class LedgerResult {
    data class Success(val message: String) : LedgerResult()
    data class Error(val reason: String) : LedgerResult()
}

data class BackupSnapshot(
    val wallets: List<WalletEntity>,
    val goals: List<GoalEntity>,
    val transactions: List<TransactionEntity>,
    val categories: List<CategoryEntity>,
    val milestones: List<PetMilestoneEntity>,
    val recurringTransactions: List<RecurringTransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList()
)

class FinanceRepository(private val db: AppDatabase) {

    private val walletDao = db.walletDao()
    private val goalDao = db.goalDao()
    private val txDao = db.transactionDao()
    private val categoryDao = db.categoryDao()
    private val milestoneDao = db.petMilestoneDao()
    private val recurringDao = db.recurringTransactionDao()
    private val budgetDao = db.budgetDao()

    fun observeWallets(): Flow<List<WalletEntity>> = walletDao.observeAllWallets()
    fun observeGoals(): Flow<List<GoalWithBalance>> = goalDao.observeGoalsWithBalance()
    fun observeGoal(goalId: String): Flow<GoalWithBalance?> = goalDao.observeGoalWithBalance(goalId)
    fun observeTransactions(): Flow<List<TransactionEntity>> = txDao.observeAll()
    fun observeTransactionsForWallet(walletId: String): Flow<List<TransactionEntity>> = txDao.observeForWallet(walletId)
    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeVisible()
    fun observeAllCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()
    fun observeMilestonesForGoal(goalId: String): Flow<List<PetMilestoneEntity>> = milestoneDao.observeForGoal(goalId)
    fun observeLatestMilestone(): Flow<PetMilestoneEntity?> = milestoneDao.observeLatest()
    fun observeRecurring(): Flow<List<RecurringTransactionEntity>> = recurringDao.observeAll()
    fun observeBudgets(): Flow<List<BudgetEntity>> = budgetDao.observeAll()

    suspend fun ensureSeeded() {
        db.withTransaction {
            if (walletDao.count() == 0) {
                walletDao.insertAll(
                    listOf(
                        WalletEntity(AppDatabase.MAIN_WALLET_ID, "Ví chính (Main)", WalletType.MAIN, 0L, "🏦"),
                        WalletEntity(AppDatabase.SPENDING_WALLET_ID, "Tiêu dùng", WalletType.SPENDING, 0L, "🛒"),
                        WalletEntity(AppDatabase.SAVINGS_WALLET_ID, "Tiết kiệm chung", WalletType.SAVINGS, 0L, "🪴"),
                        WalletEntity(AppDatabase.INVESTMENT_WALLET_ID, "Đầu tư", WalletType.INVESTMENT, 0L, "📈")
                    )
                )
            }
            if (categoryDao.count() == 0) {
                categoryDao.insertAll(defaultCategories())
            }
        }
    }

    suspend fun recordIncome(
        amount: Long,
        categoryDetail: String,
        note: String,
        timestamp: Long = System.currentTimeMillis()
    ): LedgerResult {
        if (amount <= 0L) return LedgerResult.Error("Số tiền phải lớn hơn 0đ.")
        return db.withTransaction {
            val main = walletDao.getById(AppDatabase.MAIN_WALLET_ID)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy Ví chính.")
            walletDao.updateBalance(main.id, main.balance + amount)
            txDao.insert(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID()}",
                    type = TransactionType.INCOME,
                    amount = amount,
                    walletId = main.id,
                    categoryGroup = "Thu nhập",
                    categoryDetail = categoryDetail.ifBlank { "Thu nhập" },
                    isPlanned = true,
                    note = note.trim(),
                    timestamp = timestamp
                )
            )
            LedgerResult.Success("Đã ghi nhận thu nhập +${formatVnd(amount)} vào Ví chính.")
        }
    }

    suspend fun recordExpense(
        amount: Long,
        walletId: String = AppDatabase.SPENDING_WALLET_ID,
        categoryGroup: String,
        categoryDetail: String,
        isPlanned: Boolean,
        note: String,
        timestamp: Long = System.currentTimeMillis()
    ): LedgerResult {
        if (amount <= 0L) return LedgerResult.Error("Số tiền phải lớn hơn 0đ.")
        return db.withTransaction {
            val wallet = walletDao.getById(walletId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví chi tiêu.")
            if (wallet.isArchived) {
                return@withTransaction LedgerResult.Error("Không thể chi tiêu từ ví đã lưu trữ.")
            }
            if (wallet.type == WalletType.GOAL) {
                return@withTransaction LedgerResult.Error("Không thể chi tiêu trực tiếp từ Ví mục tiêu. Hãy rút về Ví chính trước.")
            }
            if (amount > wallet.balance) {
                return@withTransaction LedgerResult.Error(
                    "${wallet.name} không đủ số dư (hiện có ${formatVnd(wallet.balance)})."
                )
            }
            walletDao.updateBalance(wallet.id, wallet.balance - amount)
            txDao.insert(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID()}",
                    type = TransactionType.EXPENSE,
                    amount = amount,
                    walletId = wallet.id,
                    categoryGroup = categoryGroup.ifBlank { "Khác" },
                    categoryDetail = categoryDetail.ifBlank { categoryGroup.ifBlank { "Chi tiêu" } },
                    isPlanned = isPlanned,
                    note = note.trim(),
                    timestamp = timestamp
                )
            )
            val msg = if (isPlanned) {
                "Đã lưu chi tiêu -${formatVnd(amount)}."
            } else {
                "Đã lưu khoản chi ngoài dự kiến -${formatVnd(amount)}. Số dư Goal Wallets không bị ảnh hưởng."
            }
            LedgerResult.Success(msg)
        }
    }

    /**
     * Hub-and-Spoke Transfer: one side MUST be MAIN_WALLET_ID.
     * Automatically updates Goal Progress and immutable Pet Milestones when transferring with a Goal Wallet.
     */
    suspend fun recordTransfer(
        amount: Long,
        fromWalletId: String,
        toWalletId: String,
        note: String,
        timestamp: Long = System.currentTimeMillis()
    ): LedgerResult {
        if (amount <= 0L) return LedgerResult.Error("Số tiền chuyển phải lớn hơn 0đ.")
        if (fromWalletId == toWalletId) return LedgerResult.Error("Ví nguồn và ví đích phải khác nhau.")
        if (fromWalletId != AppDatabase.MAIN_WALLET_ID && toWalletId != AppDatabase.MAIN_WALLET_ID) {
            return LedgerResult.Error("Quy tắc ví: Chỉ được chuyển tiền qua lại với Ví chính (Main Wallet).")
        }

        return db.withTransaction {
            val fromWallet = walletDao.getById(fromWalletId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví nguồn.")
            val toWallet = walletDao.getById(toWalletId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví đích.")
            if (fromWallet.isArchived || toWallet.isArchived) {
                return@withTransaction LedgerResult.Error("Không thể chuyển tiền với ví đã lưu trữ.")
            }
            if (amount > fromWallet.balance) {
                return@withTransaction LedgerResult.Error(
                    "${fromWallet.name} không đủ số dư (hiện có ${formatVnd(fromWallet.balance)})."
                )
            }

            val newFromBalance = fromWallet.balance - amount
            val newToBalance = toWallet.balance + amount
            walletDao.updateBalance(fromWallet.id, newFromBalance)
            walletDao.updateBalance(toWallet.id, newToBalance)

            txDao.insert(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID()}",
                    type = TransactionType.TRANSFER,
                    amount = amount,
                    fromWalletId = fromWallet.id,
                    toWalletId = toWallet.id,
                    note = note.trim().ifBlank { "${fromWallet.name} → ${toWallet.name}" },
                    timestamp = timestamp
                )
            )

            // Handle Goal Wallet deposit: update milestones & completion
            if (toWallet.type == WalletType.GOAL) {
                val goal = goalDao.getByWalletId(toWallet.id)
                if (goal != null) {
                    val pct = if (goal.targetAmount <= 0L) 0 else ((newToBalance.toDouble() / goal.targetAmount) * 100.0).toInt()
                    val reachedStage = petStageForPercent(pct)
                    val newHighestStage = maxOf(goal.highestStageUnlocked, reachedStage)
                    val existingCodes = milestoneDao.getCodesForGoal(goal.id).toSet()

                    val unlockedNames = mutableListOf<String>()
                    listOf(
                        25 to ("PCT_25" to "Đạt mốc 25% mục tiêu ${goal.name}"),
                        50 to ("PCT_50" to "Đạt mốc 50% mục tiêu ${goal.name}"),
                        75 to ("PCT_75" to "Đạt mốc 75% mục tiêu ${goal.name}"),
                        100 to ("COMPLETED" to "Hoàn thành 100% mục tiêu ${goal.name}!")
                    ).forEach { (threshold, pair) ->
                        if (pct >= threshold && pair.first !in existingCodes) {
                            milestoneDao.insert(
                                PetMilestoneEntity(
                                    id = "ms_${UUID.randomUUID()}",
                                    goalId = goal.id,
                                    code = pair.first,
                                    label = pair.second
                                )
                            )
                            unlockedNames.add("${threshold}%")
                        }
                    }

                    val becameCompleted = pct >= 100 && goal.status != GoalStatus.COMPLETED
                    goalDao.update(
                        goal.copy(
                            highestStageUnlocked = newHighestStage,
                            status = if (becameCompleted) GoalStatus.COMPLETED else goal.status,
                            completedAt = if (becameCompleted) System.currentTimeMillis() else goal.completedAt
                        )
                    )

                    val msg = when {
                        becameCompleted -> "🎉 Chúc mừng! ${goal.name} đạt 100% & ${goal.petName} đã trưởng thành!"
                        unlockedNames.isNotEmpty() -> "✨ Đã nạp ${formatVnd(amount)}! ${goal.petName} vừa mở khóa mốc ${unlockedNames.last()}!"
                        else -> "Đã nạp ${formatVnd(amount)} từ Ví chính → ${goal.name}."
                    }
                    return@withTransaction LedgerResult.Success(msg)
                }
            }

            // Handle Goal Wallet withdrawal: non-punitive! Preserve milestones & highestStageUnlocked
            if (fromWallet.type == WalletType.GOAL) {
                val goal = goalDao.getByWalletId(fromWallet.id)
                if (goal != null) {
                    if (goal.status == GoalStatus.COMPLETED) {
                        milestoneDao.insert(
                            PetMilestoneEntity(
                                id = "ms_${UUID.randomUUID()}",
                                goalId = goal.id,
                                code = "POST_COMPLETE_WITHDRAW",
                                label = "Rút ${formatVnd(amount)} sau khi hoàn thành mục tiêu"
                            )
                        )
                    }
                    return@withTransaction LedgerResult.Success(
                        "Đã rút ${formatVnd(amount)} về Ví chính. Thành tựu của ${goal.petName} vẫn được giữ nguyên."
                    )
                }
            }

            LedgerResult.Success("Đã chuyển ${formatVnd(amount)} (${fromWallet.name} → ${toWallet.name}).")
        }
    }

    /**
     * Reverses a transaction atomically ONLY IF reversing it keeps all wallet balances >= 0.
     */
    suspend fun deleteTransaction(txId: String): LedgerResult {
        return db.withTransaction {
            val tx = txDao.getById(txId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy giao dịch.")
            when (tx.type) {
                TransactionType.INCOME -> {
                    val w = tx.walletId?.let { walletDao.getById(it) }
                        ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví liên quan.")
                    if (w.balance < tx.amount) {
                        return@withTransaction LedgerResult.Error(
                            "Không thể xóa vì sẽ làm ${w.name} bị âm số dư."
                        )
                    }
                    walletDao.updateBalance(w.id, w.balance - tx.amount)
                }
                TransactionType.EXPENSE -> {
                    val w = tx.walletId?.let { walletDao.getById(it) }
                        ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví liên quan.")
                    walletDao.updateBalance(w.id, w.balance + tx.amount)
                }
                TransactionType.TRANSFER -> {
                    val fromW = tx.fromWalletId?.let { walletDao.getById(it) }
                    val toW = tx.toWalletId?.let { walletDao.getById(it) }
                    if (fromW == null || toW == null) {
                        return@withTransaction LedgerResult.Error("Không tìm thấy ví liên quan.")
                    }
                    if (toW.balance < tx.amount) {
                        return@withTransaction LedgerResult.Error(
                            "Không thể xóa vì sẽ làm ${toW.name} bị âm số dư."
                        )
                    }
                    walletDao.updateBalance(toW.id, toW.balance - tx.amount)
                    walletDao.updateBalance(fromW.id, fromW.balance + tx.amount)
                }
            }
            txDao.deleteById(tx.id)
            LedgerResult.Success("Đã xóa giao dịch và cập nhật lại số dư.")
        }
    }

    suspend fun createGoal(
        name: String,
        reason: String,
        icon: String,
        targetAmount: Long,
        deadlineEpochDay: Long?,
        petSpecies: PetSpecies,
        petName: String
    ): LedgerResult {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return LedgerResult.Error("Vui lòng nhập tên mục tiêu.")
        if (targetAmount <= 0L) return LedgerResult.Error("Số tiền mục tiêu phải lớn hơn 0đ.")

        return db.withTransaction {
            val goalId = "goal_${UUID.randomUUID()}"
            val walletId = "gw_${UUID.randomUUID()}"
            val cleanPetName = petName.trim().ifBlank { petSpecies.defaultName }

            walletDao.insert(
                WalletEntity(
                    id = walletId,
                    name = "Ví mục tiêu: $cleanName",
                    type = WalletType.GOAL,
                    balance = 0L,
                    icon = icon.ifBlank { "🎯" }
                )
            )
            goalDao.insert(
                GoalEntity(
                    id = goalId,
                    name = cleanName,
                    reason = reason.trim(),
                    icon = icon.ifBlank { "🎯" },
                    targetAmount = targetAmount,
                    deadlineEpochDay = deadlineEpochDay,
                    startEpochDay = LocalDate.now().toEpochDay(),
                    status = GoalStatus.ACTIVE,
                    walletId = walletId,
                    petSpecies = petSpecies,
                    petName = cleanPetName,
                    highestStageUnlocked = 0
                )
            )
            milestoneDao.insert(
                PetMilestoneEntity(
                    id = "ms_${UUID.randomUUID()}",
                    goalId = goalId,
                    code = "CREATED",
                    label = "Khởi tạo mục tiêu $cleanName cùng $cleanPetName"
                )
            )
            LedgerResult.Success("Đã tạo mục tiêu \"$cleanName\" kèm Goal Wallet & Pet $cleanPetName!")
        }
    }

    suspend fun togglePauseGoal(goalId: String): LedgerResult {
        return db.withTransaction {
            val goal = goalDao.getById(goalId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy mục tiêu.")
            if (goal.status == GoalStatus.COMPLETED) {
                return@withTransaction LedgerResult.Error("Mục tiêu đã hoàn thành.")
            }
            val next = if (goal.status == GoalStatus.PAUSED) GoalStatus.ACTIVE else GoalStatus.PAUSED
            goalDao.update(goal.copy(status = next))
            LedgerResult.Success(if (next == GoalStatus.PAUSED) "Đã tạm dừng mục tiêu." else "Đã tiếp tục mục tiêu.")
        }
    }

    suspend fun createCustomWallet(name: String, icon: String = "💼"): LedgerResult {
        val clean = name.trim()
        if (clean.isEmpty()) return LedgerResult.Error("Vui lòng nhập tên ví.")
        walletDao.insert(
            WalletEntity(
                id = "w_${UUID.randomUUID()}",
                name = clean,
                type = WalletType.CUSTOM,
                balance = 0L,
                icon = icon.ifBlank { "💼" }
            )
        )
        return LedgerResult.Success("Đã tạo ví \"$clean\".")
    }

    suspend fun archiveWallet(walletId: String): LedgerResult {
        return db.withTransaction {
            val w = walletDao.getById(walletId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví.")
            if (w.type == WalletType.MAIN || w.type == WalletType.SPENDING) {
                return@withTransaction LedgerResult.Error("Không thể lưu trữ ví hệ thống cốt lõi.")
            }
            if (w.type == WalletType.GOAL) {
                return@withTransaction LedgerResult.Error("Không thể lưu trữ trực tiếp Ví mục tiêu. Hãy lưu trữ Mục tiêu tương ứng trong mục Mục tiêu.")
            }
            if (w.balance > 0L) {
                return@withTransaction LedgerResult.Error("Hãy chuyển toàn bộ số dư về Ví chính trước khi lưu trữ.")
            }
            walletDao.setArchived(w.id, true)
            LedgerResult.Success("Đã lưu trữ ví \"${w.name}\" (toàn bộ lịch sử giao dịch vẫn được giữ nguyên).")
        }
    }

    /**
     * Atomically reverses the old transaction's balance impact and applies the updated values.
     * Blocks with a clear error if any wallet would go negative or violates Hub-and-Spoke rules.
     */
    suspend fun updateTransaction(
        txId: String,
        newAmount: Long,
        newWalletId: String?,
        newFromWalletId: String?,
        newToWalletId: String?,
        newGroup: String,
        newDetail: String,
        newIsPlanned: Boolean,
        newNote: String,
        newTimestamp: Long
    ): LedgerResult {
        if (newAmount <= 0L) return LedgerResult.Error("Số tiền phải lớn hơn 0đ.")

        return db.withTransaction {
            val oldTx = txDao.getById(txId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy giao dịch.")

            // Resolve and validate target wallets for the updated transaction
            val resolvedWalletId: String?
            val resolvedFromId: String?
            val resolvedToId: String?

            when (oldTx.type) {
                TransactionType.INCOME -> {
                    val target = newWalletId ?: AppDatabase.MAIN_WALLET_ID
                    if (target != AppDatabase.MAIN_WALLET_ID) {
                        return@withTransaction LedgerResult.Error("Thu nhập chỉ được ghi nhận vào Ví chính (Main Wallet).")
                    }
                    resolvedWalletId = target
                    resolvedFromId = null
                    resolvedToId = null
                }
                TransactionType.EXPENSE -> {
                    val target = newWalletId ?: oldTx.walletId ?: AppDatabase.SPENDING_WALLET_ID
                    val w = walletDao.getById(target)
                        ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví chi tiêu.")
                    if (w.type == WalletType.GOAL) {
                        return@withTransaction LedgerResult.Error("Không thể chi tiêu trực tiếp từ Ví mục tiêu. Hãy rút về Ví chính trước.")
                    }
                    if (w.isArchived && target != oldTx.walletId) {
                        return@withTransaction LedgerResult.Error("Không thể chọn ví đã lưu trữ.")
                    }
                    resolvedWalletId = target
                    resolvedFromId = null
                    resolvedToId = null
                }
                TransactionType.TRANSFER -> {
                    val fromId = newFromWalletId ?: oldTx.fromWalletId
                        ?: return@withTransaction LedgerResult.Error("Thiếu ví nguồn cho giao dịch chuyển tiền.")
                    val toId = newToWalletId ?: oldTx.toWalletId
                        ?: return@withTransaction LedgerResult.Error("Thiếu ví đích cho giao dịch chuyển tiền.")
                    if (fromId == toId) {
                        return@withTransaction LedgerResult.Error("Ví nguồn và ví đích phải khác nhau.")
                    }
                    if (fromId != AppDatabase.MAIN_WALLET_ID && toId != AppDatabase.MAIN_WALLET_ID) {
                        return@withTransaction LedgerResult.Error("Quy tắc ví: Chỉ được chuyển tiền qua lại với Ví chính (Main Wallet).")
                    }
                    val fromW = walletDao.getById(fromId)
                        ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví nguồn.")
                    val toW = walletDao.getById(toId)
                        ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví đích.")
                    if ((fromW.isArchived && fromId != oldTx.fromWalletId) ||
                        (toW.isArchived && toId != oldTx.toWalletId)
                    ) {
                        return@withTransaction LedgerResult.Error("Không thể chuyển tiền với ví đã lưu trữ.")
                    }
                    resolvedWalletId = null
                    resolvedFromId = fromId
                    resolvedToId = toId
                }
            }

            // Load all involved wallets into an in-memory map to verify non-negative balances atomically
            val involvedIds = listOfNotNull(
                oldTx.walletId, oldTx.fromWalletId, oldTx.toWalletId,
                resolvedWalletId, resolvedFromId, resolvedToId
            ).distinct()

            val walletsById = mutableMapOf<String, WalletEntity>()
            val simulatedBalances = mutableMapOf<String, Long>()
            for (wid in involvedIds) {
                val w = walletDao.getById(wid)
                    ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví liên quan.")
                walletsById[wid] = w
                simulatedBalances[wid] = w.balance
            }

            // Step 1: Reverse old transaction impact
            when (oldTx.type) {
                TransactionType.INCOME -> {
                    val wid = oldTx.walletId ?: return@withTransaction LedgerResult.Error("Giao dịch thu nhập thiếu ví.")
                    simulatedBalances[wid] = (simulatedBalances[wid] ?: 0L) - oldTx.amount
                }
                TransactionType.EXPENSE -> {
                    val wid = oldTx.walletId ?: return@withTransaction LedgerResult.Error("Giao dịch chi tiêu thiếu ví.")
                    simulatedBalances[wid] = (simulatedBalances[wid] ?: 0L) + oldTx.amount
                }
                TransactionType.TRANSFER -> {
                    val fromId = oldTx.fromWalletId ?: return@withTransaction LedgerResult.Error("Giao dịch chuyển thiếu ví nguồn.")
                    val toId = oldTx.toWalletId ?: return@withTransaction LedgerResult.Error("Giao dịch chuyển thiếu ví đích.")
                    simulatedBalances[toId] = (simulatedBalances[toId] ?: 0L) - oldTx.amount
                    simulatedBalances[fromId] = (simulatedBalances[fromId] ?: 0L) + oldTx.amount
                }
            }

            // Step 2: Apply new transaction impact
            when (oldTx.type) {
                TransactionType.INCOME -> {
                    val wid = resolvedWalletId!!
                    simulatedBalances[wid] = (simulatedBalances[wid] ?: 0L) + newAmount
                }
                TransactionType.EXPENSE -> {
                    val wid = resolvedWalletId!!
                    simulatedBalances[wid] = (simulatedBalances[wid] ?: 0L) - newAmount
                }
                TransactionType.TRANSFER -> {
                    val fromId = resolvedFromId!!
                    val toId = resolvedToId!!
                    simulatedBalances[fromId] = (simulatedBalances[fromId] ?: 0L) - newAmount
                    simulatedBalances[toId] = (simulatedBalances[toId] ?: 0L) + newAmount
                }
            }

            // Step 3: Guard against any negative balance before persisting
            for ((wid, balance) in simulatedBalances) {
                if (balance < 0L) {
                    val wName = walletsById[wid]?.name ?: wid
                    return@withTransaction LedgerResult.Error(
                        "Không thể cập nhật giao dịch vì sẽ làm $wName bị âm số dư."
                    )
                }
            }

            // Step 4: Persist balances and updated transaction
            for ((wid, balance) in simulatedBalances) {
                walletDao.updateBalance(wid, balance)
            }

            val updatedTx = oldTx.copy(
                amount = newAmount,
                walletId = resolvedWalletId,
                fromWalletId = resolvedFromId,
                toWalletId = resolvedToId,
                categoryGroup = when (oldTx.type) {
                    TransactionType.INCOME -> "Thu nhập"
                    TransactionType.EXPENSE -> newGroup.ifBlank { "Khác" }
                    TransactionType.TRANSFER -> ""
                },
                categoryDetail = when (oldTx.type) {
                    TransactionType.INCOME -> newDetail.ifBlank { "Thu nhập" }
                    TransactionType.EXPENSE -> newDetail.ifBlank { newGroup.ifBlank { "Chi tiêu" } }
                    TransactionType.TRANSFER -> ""
                },
                isPlanned = if (oldTx.type == TransactionType.EXPENSE) newIsPlanned else true,
                note = newNote.trim(),
                timestamp = newTimestamp
            )
            txDao.update(updatedTx)

            // Step 5: If transfer into a Goal Wallet, unlock any newly reached milestones (non-punitive)
            if (oldTx.type == TransactionType.TRANSFER && resolvedToId != null) {
                val toW = walletsById[resolvedToId]
                if (toW?.type == WalletType.GOAL) {
                    val newToBalance = simulatedBalances[resolvedToId] ?: 0L
                    syncGoalMilestonesAfterDeposit(resolvedToId, newToBalance)
                }
            }

            LedgerResult.Success("Đã cập nhật giao dịch và đồng bộ số dư.")
        }
    }

    private suspend fun syncGoalMilestonesAfterDeposit(goalWalletId: String, newBalance: Long) {
        val goal = goalDao.getByWalletId(goalWalletId) ?: return
        val pct = if (goal.targetAmount <= 0L) 0 else ((newBalance.toDouble() / goal.targetAmount) * 100.0).toInt()
        val reachedStage = petStageForPercent(pct)
        val newHighestStage = maxOf(goal.highestStageUnlocked, reachedStage)
        val existingCodes = milestoneDao.getCodesForGoal(goal.id).toSet()

        listOf(
            25 to ("PCT_25" to "Đạt mốc 25% mục tiêu ${goal.name}"),
            50 to ("PCT_50" to "Đạt mốc 50% mục tiêu ${goal.name}"),
            75 to ("PCT_75" to "Đạt mốc 75% mục tiêu ${goal.name}"),
            100 to ("COMPLETED" to "Hoàn thành 100% mục tiêu ${goal.name}!")
        ).forEach { (threshold, pair) ->
            if (pct >= threshold && pair.first !in existingCodes) {
                milestoneDao.insert(
                    PetMilestoneEntity(
                        id = "ms_${UUID.randomUUID()}",
                        goalId = goal.id,
                        code = pair.first,
                        label = pair.second
                    )
                )
            }
        }

        val becameCompleted = pct >= 100 && goal.status != GoalStatus.COMPLETED
        goalDao.update(
            goal.copy(
                highestStageUnlocked = newHighestStage,
                status = if (becameCompleted) GoalStatus.COMPLETED else goal.status,
                completedAt = if (becameCompleted) System.currentTimeMillis() else goal.completedAt
            )
        )
    }

    suspend fun updateGoal(
        goalId: String,
        name: String,
        reason: String,
        icon: String,
        targetAmount: Long,
        deadlineEpochDay: Long?,
        petName: String
    ): LedgerResult {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return LedgerResult.Error("Vui lòng nhập tên mục tiêu.")
        if (targetAmount <= 0L) return LedgerResult.Error("Số tiền mục tiêu phải lớn hơn 0đ.")

        return db.withTransaction {
            val goal = goalDao.getById(goalId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy mục tiêu.")
            val cleanPetName = petName.trim().ifBlank { goal.petSpecies.defaultName }
            val cleanIcon = icon.ifBlank { goal.icon }

            goalDao.update(
                goal.copy(
                    name = cleanName,
                    reason = reason.trim(),
                    icon = cleanIcon,
                    targetAmount = targetAmount,
                    deadlineEpochDay = deadlineEpochDay,
                    petName = cleanPetName
                )
            )
            walletDao.updateName(goal.walletId, "Ví mục tiêu: $cleanName")

            if (goal.status != GoalStatus.ARCHIVED) {
                val goalWallet = walletDao.getById(goal.walletId)
                if (goalWallet != null) {
                    syncGoalMilestonesAfterDeposit(goal.walletId, goalWallet.balance)
                }
            }

            LedgerResult.Success("Đã cập nhật mục tiêu \"$cleanName\".")
        }
    }

    suspend fun archiveGoal(goalId: String): LedgerResult {
        return db.withTransaction {
            val goal = goalDao.getById(goalId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy mục tiêu.")
            val wallet = walletDao.getById(goal.walletId)
            if (wallet != null && wallet.balance > 0L) {
                return@withTransaction LedgerResult.Error(
                    "Hãy rút toàn bộ số dư (${formatVnd(wallet.balance)}) về Ví chính trước khi lưu trữ mục tiêu."
                )
            }
            goalDao.updateStatus(goal.id, GoalStatus.ARCHIVED)
            if (wallet != null) {
                walletDao.setArchived(wallet.id, true)
            }
            LedgerResult.Success("Đã lưu trữ mục tiêu \"${goal.name}\".")
        }
    }

    suspend fun renameWallet(walletId: String, newName: String): LedgerResult {
        val clean = newName.trim()
        if (clean.isEmpty()) return LedgerResult.Error("Vui lòng nhập tên ví.")
        return db.withTransaction {
            walletDao.getById(walletId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví.")
            walletDao.updateName(walletId, clean)
            LedgerResult.Success("Đã đổi tên ví thành \"$clean\".")
        }
    }

    suspend fun unarchiveWallet(walletId: String): LedgerResult {
        return db.withTransaction {
            val w = walletDao.getById(walletId)
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy ví.")
            walletDao.setArchived(w.id, false)
            if (w.type == WalletType.GOAL) {
                val linkedGoal = goalDao.getByWalletId(w.id)
                if (linkedGoal != null) {
                    val restoredStatus = if (linkedGoal.completedAt != null) {
                        GoalStatus.COMPLETED
                    } else {
                        GoalStatus.ACTIVE
                    }
                    goalDao.updateStatus(linkedGoal.id, restoredStatus)
                }
            }
            LedgerResult.Success("Đã khôi phục ví \"${w.name}\".")
        }
    }

    suspend fun addCategory(
        groupName: String,
        detailName: String,
        isIncome: Boolean
    ): LedgerResult {
        val cleanGroup = groupName.trim()
        val cleanDetail = detailName.trim()
        if (cleanGroup.isEmpty() || cleanDetail.isEmpty()) {
            return LedgerResult.Error("Vui lòng nhập đầy đủ nhóm và tên danh mục.")
        }
        return db.withTransaction {
            val existing = categoryDao.getAllSync()
            val duplicate = existing.any {
                it.isIncome == isIncome &&
                    it.groupName.equals(cleanGroup, ignoreCase = true) &&
                    it.detailName.equals(cleanDetail, ignoreCase = true)
            }
            if (duplicate) {
                return@withTransaction LedgerResult.Error("Danh mục \"$cleanDetail\" đã tồn tại.")
            }
            categoryDao.insert(
                CategoryEntity(
                    id = "cat_${UUID.randomUUID()}",
                    groupName = cleanGroup,
                    detailName = cleanDetail,
                    isIncome = isIncome,
                    isHidden = false,
                    sortOrder = existing.size
                )
            )
            LedgerResult.Success("Đã thêm danh mục \"$cleanDetail\".")
        }
    }

    suspend fun toggleHideCategory(id: String, hidden: Boolean): LedgerResult {
        categoryDao.setHidden(id, hidden)
        return LedgerResult.Success(if (hidden) "Đã ẩn danh mục." else "Đã hiện lại danh mục.")
    }

    suspend fun updateCategory(
        id: String,
        groupName: String,
        detailName: String
    ): LedgerResult {
        val cleanGroup = groupName.trim()
        val cleanDetail = detailName.trim()
        if (cleanGroup.isEmpty() || cleanDetail.isEmpty()) {
            return LedgerResult.Error("Vui lòng nhập đầy đủ nhóm và tên danh mục.")
        }
        return db.withTransaction {
            val all = categoryDao.getAllSync()
            val target = all.find { it.id == id }
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy danh mục.")
            val duplicate = all.any {
                it.id != id &&
                    it.isIncome == target.isIncome &&
                    it.groupName.equals(cleanGroup, ignoreCase = true) &&
                    it.detailName.equals(cleanDetail, ignoreCase = true)
            }
            if (duplicate) {
                return@withTransaction LedgerResult.Error("Danh mục \"$cleanDetail\" đã tồn tại.")
            }
            categoryDao.updateCategory(id, cleanGroup, cleanDetail)
            LedgerResult.Success("Đã cập nhật danh mục \"$cleanDetail\".")
        }
    }

    suspend fun deleteCategory(id: String): LedgerResult {
        return db.withTransaction {
            val target = categoryDao.getAllSync().find { it.id == id }
                ?: return@withTransaction LedgerResult.Error("Không tìm thấy danh mục.")
            categoryDao.deleteById(id)
            LedgerResult.Success("Đã xóa danh mục \"${target.detailName}\".")
        }
    }

    /**
     * Sets opening balances during Onboarding without recording fake Income transactions.
     * Allowed only when the ledger has 0 transactions.
     */
    suspend fun setOpeningBalances(
        mainBalance: Long,
        spendingBalance: Long,
        savingsBalance: Long,
        investmentBalance: Long
    ): LedgerResult {
        if (mainBalance < 0L || spendingBalance < 0L || savingsBalance < 0L || investmentBalance < 0L) {
            return LedgerResult.Error("Số dư ban đầu không được âm.")
        }
        ensureSeeded()
        return db.withTransaction {
            if (txDao.getAllSync().isNotEmpty()) {
                return@withTransaction LedgerResult.Error(
                    "Chỉ có thể thiết lập số dư ban đầu khi chưa có giao dịch nào."
                )
            }
            walletDao.updateBalance(AppDatabase.MAIN_WALLET_ID, mainBalance)
            walletDao.updateBalance(AppDatabase.SPENDING_WALLET_ID, spendingBalance)
            walletDao.updateBalance(AppDatabase.SAVINGS_WALLET_ID, savingsBalance)
            walletDao.updateBalance(AppDatabase.INVESTMENT_WALLET_ID, investmentBalance)
            LedgerResult.Success("Đã thiết lập số dư ban đầu cho các ví.")
        }
    }

    suspend fun addRecurring(
        type: TransactionType,
        amount: Long,
        walletId: String? = null,
        fromWalletId: String? = null,
        toWalletId: String? = null,
        categoryGroup: String = "",
        categoryDetail: String = "",
        note: String = "",
        dayOfMonth: Int = 1
    ): LedgerResult {
        if (amount <= 0L) return LedgerResult.Error("Số tiền phải lớn hơn 0đ.")
        if (dayOfMonth !in 1..28) return LedgerResult.Error("Ngày lặp lại hàng tháng phải từ 1 đến 28.")
        if (type == TransactionType.TRANSFER) {
            if (fromWalletId.isNullOrBlank() || toWalletId.isNullOrBlank() || fromWalletId == toWalletId) {
                return LedgerResult.Error("Vui lòng chọn ví nguồn và ví đích khác nhau.")
            }
            if (fromWalletId != AppDatabase.MAIN_WALLET_ID && toWalletId != AppDatabase.MAIN_WALLET_ID) {
                return LedgerResult.Error("Quy tắc ví: Chỉ được chuyển tiền qua lại với Ví chính (Main Wallet).")
            }
        }
        val entity = RecurringTransactionEntity(
            id = "rec_${UUID.randomUUID()}",
            type = type,
            amount = amount,
            walletId = when (type) {
                TransactionType.INCOME -> AppDatabase.MAIN_WALLET_ID
                TransactionType.EXPENSE -> walletId ?: AppDatabase.SPENDING_WALLET_ID
                TransactionType.TRANSFER -> null
            },
            fromWalletId = if (type == TransactionType.TRANSFER) fromWalletId else null,
            toWalletId = if (type == TransactionType.TRANSFER) toWalletId else null,
            categoryGroup = categoryGroup.trim(),
            categoryDetail = categoryDetail.trim(),
            note = note.trim(),
            dayOfMonth = dayOfMonth,
            isActive = true
        )
        recurringDao.insert(entity)
        return LedgerResult.Success("Đã tạo giao dịch định kỳ hàng tháng (ngày $dayOfMonth).")
    }

    suspend fun toggleRecurring(id: String, active: Boolean): LedgerResult {
        recurringDao.setActive(id, active)
        return LedgerResult.Success(if (active) "Đã bật giao dịch định kỳ." else "Đã tạm dừng giao dịch định kỳ.")
    }

    suspend fun deleteRecurring(id: String): LedgerResult {
        recurringDao.deleteById(id)
        return LedgerResult.Success("Đã xóa giao dịch định kỳ.")
    }

    suspend fun executeRecurringNow(id: String): LedgerResult {
        val item = recurringDao.getById(id)
            ?: return LedgerResult.Error("Không tìm thấy giao dịch định kỳ.")
        val result = when (item.type) {
            TransactionType.INCOME -> recordIncome(
                amount = item.amount,
                categoryDetail = item.categoryDetail.ifBlank { "Thu nhập định kỳ" },
                note = item.note.ifBlank { "Thu nhập định kỳ" }
            )
            TransactionType.EXPENSE -> recordExpense(
                amount = item.amount,
                walletId = item.walletId ?: AppDatabase.SPENDING_WALLET_ID,
                categoryGroup = item.categoryGroup.ifBlank { "Khác" },
                categoryDetail = item.categoryDetail.ifBlank { "Chi tiêu định kỳ" },
                isPlanned = true,
                note = item.note.ifBlank { "Chi tiêu định kỳ" }
            )
            TransactionType.TRANSFER -> recordTransfer(
                amount = item.amount,
                fromWalletId = item.fromWalletId ?: AppDatabase.MAIN_WALLET_ID,
                toWalletId = item.toWalletId ?: AppDatabase.SPENDING_WALLET_ID,
                note = item.note.ifBlank { "Chuyển tiền định kỳ" }
            )
        }
        if (result is LedgerResult.Success) {
            recurringDao.updateLastExecuted(item.id, LocalDate.now().toEpochDay())
        }
        return result
    }

    suspend fun upsertBudget(categoryGroup: String, monthlyLimit: Long): LedgerResult {
        val cleanGroup = categoryGroup.trim()
        if (cleanGroup.isEmpty()) return LedgerResult.Error("Vui lòng chọn nhóm danh mục.")
        if (monthlyLimit <= 0L) return LedgerResult.Error("Hạn mức tháng phải lớn hơn 0đ.")
        return db.withTransaction {
            val existing = budgetDao.getByCategoryGroup(cleanGroup)
            val entity = if (existing != null) {
                existing.copy(monthlyLimit = monthlyLimit, isActive = true)
            } else {
                BudgetEntity(
                    id = "bdg_${UUID.randomUUID()}",
                    categoryGroup = cleanGroup,
                    monthlyLimit = monthlyLimit,
                    isActive = true
                )
            }
            budgetDao.upsert(entity)
            LedgerResult.Success("Đã lưu hạn mức ${formatVnd(monthlyLimit)}/tháng cho \"$cleanGroup\".")
        }
    }

    suspend fun deleteBudget(id: String): LedgerResult {
        budgetDao.deleteById(id)
        return LedgerResult.Success("Đã xóa hạn mức chi tiêu.")
    }

    /** Quick Reset: deletes all transactions and resets every wallet balance to 0 while preserving custom categories, wallets, goals, and settings. */
    suspend fun resetWalletsAndTransactions(): LedgerResult {
        db.withTransaction {
            txDao.deleteAll()
            walletDao.resetAllBalancesToZero()
        }
        return LedgerResult.Success("Đã xóa toàn bộ giao dịch và đưa số dư tất cả ví về 0đ.")
    }

    /** Emergency Reset: clears all tables in FK-safe order then re-seeds default wallets & categories. */
    suspend fun clearAllLocalData(): LedgerResult {
        db.withTransaction {
            milestoneDao.deleteAll()
            goalDao.deleteAll()
            txDao.deleteAll()
            recurringDao.deleteAll()
            budgetDao.deleteAll()
            categoryDao.deleteAll()
            walletDao.deleteAll()
        }
        ensureSeeded()
        return LedgerResult.Success("Đã đặt lại toàn bộ dữ liệu về trạng thái ban đầu.")
    }

    suspend fun exportAllData(): BackupSnapshot {
        return db.withTransaction {
            BackupSnapshot(
                wallets = walletDao.getAllSync(),
                goals = goalDao.getAllSync(),
                transactions = txDao.getAllSync(),
                categories = categoryDao.getAllSync(),
                milestones = milestoneDao.getAllSync(),
                recurringTransactions = recurringDao.getAllSync(),
                budgets = budgetDao.getAllSync()
            )
        }
    }

    suspend fun restoreFromBackup(snapshot: BackupSnapshot): LedgerResult {
        if (snapshot.wallets.none { it.id == AppDatabase.MAIN_WALLET_ID && it.type == WalletType.MAIN }) {
            return LedgerResult.Error("Bản sao lưu không hợp lệ: thiếu Ví chính (Main Wallet).")
        }
        if (snapshot.wallets.none { it.id == AppDatabase.SPENDING_WALLET_ID && it.type == WalletType.SPENDING }) {
            return LedgerResult.Error("Bản sao lưu không hợp lệ: thiếu Ví tiêu dùng (Spending Wallet).")
        }
        if (snapshot.wallets.any { it.balance < 0L }) {
            return LedgerResult.Error("Bản sao lưu không hợp lệ: phát hiện ví có số dư âm.")
        }
        val walletIds = snapshot.wallets.map { it.id }.toSet()
        if (snapshot.goals.any { it.walletId !in walletIds }) {
            return LedgerResult.Error("Bản sao lưu không hợp lệ: có mục tiêu liên kết tới ví không tồn tại.")
        }
        if (snapshot.goals.map { it.walletId }.distinct().size != snapshot.goals.size) {
            return LedgerResult.Error("Bản sao lưu không hợp lệ: phát hiện nhiều mục tiêu dùng chung một ví.")
        }
        val goalIds = snapshot.goals.map { it.id }.toSet()
        if (snapshot.milestones.any { it.goalId !in goalIds }) {
            return LedgerResult.Error("Bản sao lưu không hợp lệ: có cột mốc liên kết tới mục tiêu không tồn tại.")
        }

        return db.withTransaction {
            // Clear in FK-safe order
            milestoneDao.deleteAll()
            goalDao.deleteAll()
            txDao.deleteAll()
            recurringDao.deleteAll()
            budgetDao.deleteAll()
            categoryDao.deleteAll()
            walletDao.deleteAll()

            // Restore in FK-safe order
            walletDao.insertAll(snapshot.wallets)
            val categoriesToInsert = snapshot.categories.ifEmpty { defaultCategories() }
            categoryDao.insertAll(categoriesToInsert)
            goalDao.insertAll(snapshot.goals)
            milestoneDao.insertAll(snapshot.milestones)
            txDao.insertAll(snapshot.transactions)
            recurringDao.insertAll(snapshot.recurringTransactions)
            budgetDao.insertAll(snapshot.budgets)

            LedgerResult.Success("Đã khôi phục dữ liệu từ bản sao lưu thành công.")
        }
    }

    private fun defaultCategories(): List<CategoryEntity> {
        var order = 0
        val expenseGroups = listOf(
            "Ăn uống" to listOf("Ăn sáng", "Ăn trưa", "Ăn tối", "Cà phê", "Trà sữa"),
            "Di chuyển" to listOf("Xăng", "Taxi", "Xe buýt", "Gửi xe"),
            "Nhà ở" to listOf("Tiền thuê nhà", "Điện", "Nước", "Internet"),
            "Mua sắm" to listOf("Quần áo", "Mỹ phẩm", "Đồ gia dụng"),
            "Giải trí" to listOf("Xem phim", "Du lịch", "Sở thích"),
            "Sức khỏe" to listOf("Thuốc", "Khám bệnh", "Fitness"),
            "Giáo dục" to listOf("Học phí", "Sách", "Khóa học")
        )
        val incomeDetails = listOf("Lương", "Thưởng", "Freelance", "Thu nhập khác")

        val list = mutableListOf<CategoryEntity>()
        expenseGroups.forEach { (group, details) ->
            details.forEach { detail ->
                list.add(CategoryEntity("cat_exp_${order}", group, detail, isIncome = false, sortOrder = order++))
            }
        }
        incomeDetails.forEach { detail ->
            list.add(CategoryEntity("cat_inc_${order}", "Thu nhập", detail, isIncome = true, sortOrder = order++))
        }
        return list
    }
}
