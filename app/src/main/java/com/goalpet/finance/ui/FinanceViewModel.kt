package com.goalpet.finance.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.goalpet.finance.data.AppPreferences
import com.goalpet.finance.data.AppThemeMode
import com.goalpet.finance.data.AppVisualStyle
import com.goalpet.finance.data.BackupSnapshot
import com.goalpet.finance.data.FinanceRepository
import com.goalpet.finance.data.LedgerResult
import com.goalpet.finance.data.LocalBackupManager
import com.goalpet.finance.data.local.AppDatabase
import com.goalpet.finance.data.local.BudgetEntity
import com.goalpet.finance.data.local.CategoryEntity
import com.goalpet.finance.data.local.GoalStatus
import com.goalpet.finance.data.local.GoalWithBalance
import com.goalpet.finance.data.local.PetMilestoneEntity
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.data.local.RecurringTransactionEntity
import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.data.local.WalletEntity
import com.goalpet.finance.domain.AppCurrency
import com.goalpet.finance.domain.RecoveryOption
import com.goalpet.finance.domain.RecoveryOptionType
import com.goalpet.finance.domain.UnexpectedExpenseInsight
import com.goalpet.finance.domain.evaluateUnexpectedExpenseImpact
import com.goalpet.finance.ui.i18n.AppLanguage
import com.goalpet.finance.ui.screens.OnboardingGoalDraft
import com.goalpet.finance.ui.screens.PinVerifyOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class FinanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = FinanceRepository(AppDatabase.getInstance(application))
    private val prefs = AppPreferences(application)

    private val _language = MutableStateFlow(prefs.getLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _currency = MutableStateFlow(prefs.getCurrency())
    val currency: StateFlow<AppCurrency> = _currency.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.getThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _visualStyle = MutableStateFlow(prefs.getVisualStyle())
    val visualStyle: StateFlow<AppVisualStyle> = _visualStyle.asStateFlow()

    private val _isOnboardingDone = MutableStateFlow(prefs.isOnboardingDone())
    val isOnboardingDone: StateFlow<Boolean> = _isOnboardingDone.asStateFlow()

    private val _isPinEnabled = MutableStateFlow(prefs.isPinEnabled())
    val isPinEnabled: StateFlow<Boolean> = _isPinEnabled.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(prefs.isBiometricEnabled())
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _isUnlocked = MutableStateFlow(!prefs.isPinEnabled())
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _pendingAwarenessInsight = MutableStateFlow<UnexpectedExpenseInsight?>(null)
    val pendingAwarenessInsight: StateFlow<UnexpectedExpenseInsight?> = _pendingAwarenessInsight.asStateFlow()

    val wallets: StateFlow<List<WalletEntity>> = repo.observeWallets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val goals: StateFlow<List<GoalWithBalance>> = repo.observeGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repo.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allCategories: StateFlow<List<CategoryEntity>> = repo.observeAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recurringTransactions: StateFlow<List<RecurringTransactionEntity>> = repo.observeRecurring()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repo.observeBudgets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val latestMilestone: StateFlow<PetMilestoneEntity?> = repo.observeLatestMilestone()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Total Recorded Assets = SUM of all wallet balances (Goal Wallets already included, never double-counted). */
    val totalAssets: StateFlow<Long> = wallets
        .map { list -> list.sumOf { it.balance } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val totalGoalAllocated: StateFlow<Long> = goals
        .map { list -> list.sumOf { it.currentBalance } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    private fun isVi(): Boolean = _language.value == AppLanguage.VI

    // --- Preferences & Theme ---
    fun setLanguage(lang: AppLanguage) {
        prefs.setLanguage(lang)
        _language.value = lang
    }

    fun setCurrency(curr: AppCurrency) {
        prefs.setCurrency(curr)
        _currency.value = curr
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.setThemeMode(mode)
        _themeMode.value = mode
    }

    fun setVisualStyle(style: AppVisualStyle) {
        prefs.setVisualStyle(style)
        _visualStyle.value = style
    }

    // --- Onboarding ---
    fun skipOnboarding() {
        prefs.setOnboardingDone(true)
        _isOnboardingDone.value = true
    }

    fun completeOnboarding(
        mainBal: Long,
        spendingBal: Long,
        savingsBal: Long,
        investmentBal: Long,
        firstGoal: OnboardingGoalDraft?
    ) = viewModelScope.launch {
        if (mainBal > 0L || spendingBal > 0L || savingsBal > 0L || investmentBal > 0L) {
            repo.setOpeningBalances(mainBal, spendingBal, savingsBal, investmentBal)
        }
        if (firstGoal != null && firstGoal.name.isNotBlank() && firstGoal.targetAmount > 0L) {
            val deadline = firstGoal.months?.let { LocalDate.now().plusMonths(it.toLong()).toEpochDay() }
            repo.createGoal(
                name = firstGoal.name,
                reason = "",
                icon = "🎯",
                targetAmount = firstGoal.targetAmount,
                deadlineEpochDay = deadline,
                petSpecies = firstGoal.petSpecies,
                petName = firstGoal.petName
            )
        }
        prefs.setOnboardingDone(true)
        _isOnboardingDone.value = true
    }

    // --- Security: PIN, Recovery Code, Rate-Limit, Biometric, Auto-Lock ---
    fun lockIfPinEnabled() {
        if (_isPinEnabled.value) {
            _isUnlocked.value = false
        }
    }

    fun saveNewPin(pin: String) {
        prefs.savePin(pin)
        _isPinEnabled.value = true
        _isUnlocked.value = true
        _events.tryEmit(if (isVi()) "Đã thiết lập mã PIN 4 số." else "4-digit PIN has been set.")
    }

    fun saveNewPinWithRecovery(pin: String): String {
        val code = prefs.savePinWithRecovery(pin)
        _isPinEnabled.value = true
        _isUnlocked.value = true
        _events.tryEmit(if (isVi()) "Đã thiết lập mã PIN & mã khôi phục." else "PIN & recovery code saved.")
        return code
    }

    fun regenerateRecoveryCode(): String {
        val code = prefs.regenerateRecoveryCode()
        _events.tryEmit(if (isVi()) "Đã tạo mã khôi phục mới." else "New recovery code generated.")
        return code
    }

    fun verifyPin(pin: String): Boolean = prefs.verifyPin(pin)

    fun verifyPinAndUnlock(pin: String): Boolean {
        val ok = prefs.verifyPin(pin)
        if (ok) {
            prefs.resetFailedPinAttempts()
            _isUnlocked.value = true
        }
        return ok
    }

    fun verifyPinWithRateLimit(pin: String): PinVerifyOutcome {
        val remaining = prefs.getLockoutRemainingSeconds()
        if (remaining > 0) return PinVerifyOutcome(success = false, lockoutSeconds = remaining)
        val ok = prefs.verifyPin(pin)
        return if (ok) {
            prefs.resetFailedPinAttempts()
            _isUnlocked.value = true
            PinVerifyOutcome(success = true, lockoutSeconds = 0)
        } else {
            val lockoutUntil = prefs.recordFailedPinAttempt()
            val sec = if (lockoutUntil > 0L) prefs.getLockoutRemainingSeconds() else 0
            PinVerifyOutcome(success = false, lockoutSeconds = sec)
        }
    }

    fun verifyRecoveryCode(rawCode: String): Boolean = prefs.verifyRecoveryCode(rawCode)

    fun resetPinWithRecoveryCode(rawCode: String, newPin: String): String? {
        if (!prefs.verifyRecoveryCode(rawCode)) return null
        val rotated = prefs.savePinWithRecovery(newPin)
        _isPinEnabled.value = true
        return rotated
    }

    fun unlockWithBiometric() {
        prefs.resetFailedPinAttempts()
        _isUnlocked.value = true
    }

    fun disablePinWithVerification(pin: String): Boolean {
        if (!prefs.verifyPin(pin)) return false
        prefs.clearPin()
        _isPinEnabled.value = false
        _isBiometricEnabled.value = false
        _isUnlocked.value = true
        _events.tryEmit(if (isVi()) "Đã tắt khóa mã PIN." else "PIN lock disabled.")
        return true
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.setBiometricEnabled(enabled)
        val actual = prefs.isBiometricEnabled()
        _isBiometricEnabled.value = actual
        _events.tryEmit(
            if (actual) {
                if (isVi()) "Đã bật đăng nhập sinh trắc học." else "Biometric login enabled."
            } else {
                if (isVi()) "Đã tắt đăng nhập sinh trắc học." else "Biometric login disabled."
            }
        )
    }

    fun resetWalletsAndTransactions() = viewModelScope.launch {
        handle(repo.resetWalletsAndTransactions())
        com.goalpet.finance.widget.WidgetUpdater.refreshAll(getApplication())
    }

    fun resetAllLocalData() = viewModelScope.launch {
        handle(repo.clearAllLocalData())
        com.goalpet.finance.widget.WidgetUpdater.refreshAll(getApplication())
    }

    fun emergencyResetAllData() = viewModelScope.launch {
        repo.clearAllLocalData()
        prefs.clearPin()
        _isPinEnabled.value = false
        _isBiometricEnabled.value = false
        _isUnlocked.value = true
        _events.tryEmit(
            if (isVi()) "Đã xóa dữ liệu cục bộ và đặt lại ứng dụng." else "Local data wiped and app reset."
        )
    }

    // --- Backup & Restore (JSON via SAF) ---
    suspend fun exportBackupJson(): String {
        val snap = repo.exportAllData()
        return LocalBackupManager.toJson(
            wallets = snap.wallets,
            goals = snap.goals,
            transactions = snap.transactions,
            categories = snap.categories,
            milestones = snap.milestones,
            recurringTransactions = snap.recurringTransactions,
            budgets = snap.budgets
        )
    }

    fun importBackupJson(json: String) = viewModelScope.launch {
        try {
            val payload = LocalBackupManager.fromJson(json)
            val result = repo.restoreFromBackup(
                BackupSnapshot(
                    wallets = payload.wallets,
                    goals = payload.goals,
                    transactions = payload.transactions,
                    categories = payload.categories,
                    milestones = payload.milestones,
                    recurringTransactions = payload.recurringTransactions,
                    budgets = payload.budgets
                )
            )
            handle(result)
        } catch (e: Exception) {
            _events.tryEmit(
                if (isVi()) "Tệp sao lưu không hợp lệ: ${e.message}" else "Invalid backup file: ${e.message}"
            )
        }
    }

    // --- Observers ---
    fun observeGoal(goalId: String): Flow<GoalWithBalance?> = repo.observeGoal(goalId)
    fun observeMilestones(goalId: String): Flow<List<PetMilestoneEntity>> = repo.observeMilestonesForGoal(goalId)
    fun observeWalletTransactions(walletId: String): Flow<List<TransactionEntity>> = repo.observeTransactionsForWallet(walletId)

    private fun handle(result: LedgerResult, onSuccess: (() -> Unit)? = null) {
        when (result) {
            is LedgerResult.Success -> {
                _events.tryEmit(result.message)
                onSuccess?.invoke()
            }
            is LedgerResult.Error -> _events.tryEmit(result.reason)
        }
    }

    // --- Transactions ---
    fun recordIncome(
        amount: Long,
        detail: String,
        note: String,
        timestamp: Long = System.currentTimeMillis(),
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        handle(repo.recordIncome(amount, detail, note, timestamp), onSuccess)
    }

    fun recordExpense(
        amount: Long,
        walletId: String,
        group: String,
        detail: String,
        isPlanned: Boolean,
        note: String,
        timestamp: Long = System.currentTimeMillis(),
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        val balanceBefore = wallets.value.find { it.id == walletId }?.balance ?: 0L
        val result = repo.recordExpense(amount, walletId, group, detail, isPlanned, note, timestamp)
        handle(result) {
            onSuccess()
            // Phase 2: Proactive Financial Awareness on significant Unexpected expenses
            if (!isPlanned) {
                val activeGoals = goals.value.filter { it.status == GoalStatus.ACTIVE }
                val spendingAfter = (balanceBefore - amount).coerceAtLeast(0L)
                val insight = evaluateUnexpectedExpenseImpact(
                    expenseAmount = amount,
                    spendingBalanceAfter = spendingAfter,
                    activeGoals = activeGoals
                )
                if (insight != null) {
                    _pendingAwarenessInsight.value = insight
                }
            }
        }
    }

    fun recordTransfer(
        amount: Long,
        fromWalletId: String,
        toWalletId: String,
        note: String,
        timestamp: Long = System.currentTimeMillis(),
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        handle(repo.recordTransfer(amount, fromWalletId, toWalletId, note, timestamp), onSuccess)
    }

    fun recordBatchTransactions(
        items: List<com.goalpet.finance.domain.ParsedQuickTransaction>,
        expenseWalletId: String,
        timestamp: Long = System.currentTimeMillis(),
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        val validItems = items.filter { (it.amount ?: 0L) > 0L }
        if (validItems.isEmpty()) {
            _events.tryEmit(if (isVi()) "Không có giao dịch hợp lệ để lưu." else "No valid transactions to save.")
            return@launch
        }
        var savedCount = 0
        var firstError: String? = null
        for (item in validItems) {
            val amt = item.amount ?: continue
            val res = when (item.type) {
                TransactionType.INCOME -> repo.recordIncome(
                    amount = amt,
                    categoryDetail = item.categoryDetail.ifBlank { "Thu nhập" },
                    note = item.note,
                    timestamp = timestamp
                )
                TransactionType.TRANSFER -> {
                    val fromId = item.fromWalletId ?: AppDatabase.MAIN_WALLET_ID
                    val toId = item.toWalletId ?: AppDatabase.SAVINGS_WALLET_ID
                    repo.recordTransfer(
                        amount = amt,
                        fromWalletId = fromId,
                        toWalletId = toId,
                        note = item.note,
                        timestamp = timestamp
                    )
                }
                else -> repo.recordExpense(
                    amount = amt,
                    walletId = expenseWalletId,
                    categoryGroup = item.categoryGroup,
                    categoryDetail = item.categoryDetail.ifBlank { item.categoryGroup },
                    isPlanned = item.isPlanned,
                    note = item.note,
                    timestamp = timestamp
                )
            }
            when (res) {
                is LedgerResult.Success -> savedCount++
                is LedgerResult.Error -> {
                    if (firstError == null) firstError = res.reason
                    break
                }
            }
        }
        if (savedCount > 0 && firstError == null) {
            _events.tryEmit(
                if (isVi()) "Đã lưu $savedCount giao dịch từ danh sách giọng nói!"
                else "Saved $savedCount transactions from voice list!"
            )
            onSuccess()
        } else if (savedCount > 0) {
            _events.tryEmit(
                if (isVi()) "Đã lưu $savedCount/${validItems.size} giao dịch. Dừng lại vì: $firstError"
                else "Saved $savedCount/${validItems.size} items. Stopped: $firstError"
            )
        } else if (firstError != null) {
            _events.tryEmit(firstError)
        }
    }

    fun updateTransaction(
        txId: String,
        newAmount: Long,
        newWalletId: String?,
        newFromWalletId: String?,
        newToWalletId: String?,
        newGroup: String,
        newDetail: String,
        newIsPlanned: Boolean,
        newNote: String,
        newTimestamp: Long,
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        handle(
            repo.updateTransaction(
                txId = txId,
                newAmount = newAmount,
                newWalletId = newWalletId,
                newFromWalletId = newFromWalletId,
                newToWalletId = newToWalletId,
                newGroup = newGroup,
                newDetail = newDetail,
                newIsPlanned = newIsPlanned,
                newNote = newNote,
                newTimestamp = newTimestamp
            ),
            onSuccess
        )
    }

    fun deleteTransaction(txId: String) = viewModelScope.launch {
        handle(repo.deleteTransaction(txId))
    }

    // --- Proactive Awareness Recovery ---
    fun dismissAwarenessInsight() {
        _pendingAwarenessInsight.value = null
    }

    fun applyRecoveryOption(option: RecoveryOption) = viewModelScope.launch {
        val insight = _pendingAwarenessInsight.value
        _pendingAwarenessInsight.value = null
        if (insight == null) return@launch

        when (option.type) {
            RecoveryOptionType.EXTEND_DEADLINE -> {
                val goal = goals.value.find { it.id == insight.affectedGoalId } ?: return@launch
                val currentDeadline = goal.deadlineEpochDay ?: LocalDate.now().plusMonths(3).toEpochDay()
                val newDeadline = currentDeadline + option.suggestedExtraDays.coerceAtLeast(14L)
                handle(
                    repo.updateGoal(
                        goalId = goal.id,
                        name = goal.name,
                        reason = goal.reason,
                        icon = goal.icon,
                        targetAmount = goal.targetAmount,
                        deadlineEpochDay = newDeadline,
                        petName = goal.petName
                    )
                )
            }
            RecoveryOptionType.BOOST_MONTHLY_SAVINGS -> {
                _events.tryEmit(
                    if (isVi()) "Đã ghi nhận kế hoạch bù tiết kiệm cho ${insight.affectedGoalName}."
                    else "Noted monthly catch-up plan for ${insight.affectedGoalName}."
                )
            }
            RecoveryOptionType.KEEP_CURRENT_PLAN -> {
                _events.tryEmit(
                    if (isVi()) "Giữ nguyên kế hoạch hiện tại — bạn luôn làm chủ nhịp độ của mình."
                    else "Keeping your current plan — you are always in control."
                )
            }
        }
    }

    // --- Goals ---
    fun createGoal(
        name: String,
        reason: String,
        icon: String,
        targetAmount: Long,
        deadlineEpochDay: Long?,
        petSpecies: PetSpecies,
        petName: String,
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        handle(
            repo.createGoal(name, reason, icon, targetAmount, deadlineEpochDay, petSpecies, petName),
            onSuccess
        )
    }

    fun updateGoal(
        goalId: String,
        name: String,
        reason: String,
        icon: String,
        targetAmount: Long,
        deadlineEpochDay: Long?,
        petName: String,
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        handle(
            repo.updateGoal(goalId, name, reason, icon, targetAmount, deadlineEpochDay, petName),
            onSuccess
        )
    }

    fun archiveGoal(goalId: String, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        handle(repo.archiveGoal(goalId), onSuccess)
    }

    fun togglePauseGoal(goalId: String) = viewModelScope.launch {
        handle(repo.togglePauseGoal(goalId))
    }

    // --- Wallets ---
    fun createCustomWallet(name: String, icon: String, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        handle(repo.createCustomWallet(name, icon), onSuccess)
    }

    fun renameWallet(walletId: String, newName: String) = viewModelScope.launch {
        handle(repo.renameWallet(walletId, newName))
    }

    fun archiveWallet(walletId: String, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        handle(repo.archiveWallet(walletId), onSuccess)
    }

    fun unarchiveWallet(walletId: String) = viewModelScope.launch {
        handle(repo.unarchiveWallet(walletId))
    }

    // --- Categories ---
    fun addCategory(groupName: String, detailName: String, isIncome: Boolean) = viewModelScope.launch {
        handle(repo.addCategory(groupName, detailName, isIncome))
    }

    fun toggleHideCategory(id: String, hidden: Boolean) = viewModelScope.launch {
        handle(repo.toggleHideCategory(id, hidden))
    }

    fun updateCategory(id: String, groupName: String, detailName: String) = viewModelScope.launch {
        handle(repo.updateCategory(id, groupName, detailName))
    }

    fun deleteCategory(id: String) = viewModelScope.launch {
        handle(repo.deleteCategory(id))
    }

    // --- Recurring Transactions ---
    fun addRecurring(
        type: TransactionType,
        amount: Long,
        categoryGroup: String,
        categoryDetail: String,
        note: String,
        dayOfMonth: Int
    ) = viewModelScope.launch {
        val walletId = when (type) {
            TransactionType.INCOME -> AppDatabase.MAIN_WALLET_ID
            TransactionType.EXPENSE -> AppDatabase.SPENDING_WALLET_ID
            TransactionType.TRANSFER -> null
        }
        val fromId = if (type == TransactionType.TRANSFER) AppDatabase.MAIN_WALLET_ID else null
        val toId = if (type == TransactionType.TRANSFER) AppDatabase.SAVINGS_WALLET_ID else null
        handle(repo.addRecurring(type, amount, walletId, fromId, toId, categoryGroup, categoryDetail, note, dayOfMonth))
    }

    fun toggleRecurring(id: String, active: Boolean) = viewModelScope.launch {
        handle(repo.toggleRecurring(id, active))
    }

    fun deleteRecurring(id: String) = viewModelScope.launch {
        handle(repo.deleteRecurring(id))
    }

    fun executeRecurringNow(id: String) = viewModelScope.launch {
        handle(repo.executeRecurringNow(id))
    }

    // --- Optional Budgets ---
    fun upsertBudget(categoryGroup: String, monthlyLimit: Long) = viewModelScope.launch {
        handle(repo.upsertBudget(categoryGroup, monthlyLimit))
    }

    fun deleteBudget(id: String) = viewModelScope.launch {
        handle(repo.deleteBudget(id))
    }
}
