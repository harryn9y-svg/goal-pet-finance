package com.goalpet.finance.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.goalpet.finance.data.AppPreferences
import com.goalpet.finance.data.FinanceRepository
import com.goalpet.finance.data.LedgerResult
import com.goalpet.finance.data.local.AppDatabase
import com.goalpet.finance.data.local.CategoryEntity
import com.goalpet.finance.data.local.GoalWithBalance
import com.goalpet.finance.data.local.PetMilestoneEntity
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.WalletEntity
import com.goalpet.finance.domain.AppCurrency
import com.goalpet.finance.ui.i18n.AppLanguage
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

class FinanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = FinanceRepository(AppDatabase.getInstance(application))
    private val prefs = AppPreferences(application)

    private val _language = MutableStateFlow(prefs.getLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _currency = MutableStateFlow(prefs.getCurrency())
    val currency: StateFlow<AppCurrency> = _currency.asStateFlow()

    private val _isPinEnabled = MutableStateFlow(prefs.isPinEnabled())
    val isPinEnabled: StateFlow<Boolean> = _isPinEnabled.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(prefs.isBiometricEnabled())
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _isUnlocked = MutableStateFlow(!prefs.isPinEnabled())
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    val wallets: StateFlow<List<WalletEntity>> = repo.observeWallets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val goals: StateFlow<List<GoalWithBalance>> = repo.observeGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repo.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repo.observeCategories()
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

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    fun setLanguage(lang: AppLanguage) {
        prefs.setLanguage(lang)
        _language.value = lang
    }

    fun setCurrency(curr: AppCurrency) {
        prefs.setCurrency(curr)
        _currency.value = curr
    }

    fun saveNewPin(pin: String) {
        prefs.savePin(pin)
        _isPinEnabled.value = true
        _isUnlocked.value = true
        _events.tryEmit(
            if (_language.value == AppLanguage.VI) "Đã thiết lập mã PIN 4 số." else "4-digit PIN has been set."
        )
    }

    fun verifyPin(pin: String): Boolean = prefs.verifyPin(pin)

    fun verifyPinAndUnlock(pin: String): Boolean {
        val ok = prefs.verifyPin(pin)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun unlockWithBiometric() {
        _isUnlocked.value = true
    }

    fun disablePinWithVerification(pin: String): Boolean {
        if (!prefs.verifyPin(pin)) return false
        prefs.clearPin()
        _isPinEnabled.value = false
        _isBiometricEnabled.value = false
        _isUnlocked.value = true
        _events.tryEmit(
            if (_language.value == AppLanguage.VI) "Đã tắt khóa mã PIN." else "PIN lock disabled."
        )
        return true
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.setBiometricEnabled(enabled)
        val actual = prefs.isBiometricEnabled()
        _isBiometricEnabled.value = actual
        _events.tryEmit(
            if (_language.value == AppLanguage.VI) {
                if (actual) "Đã bật đăng nhập sinh trắc học." else "Đã tắt đăng nhập sinh trắc học."
            } else {
                if (actual) "Biometric login enabled." else "Biometric login disabled."
            }
        )
    }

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

    fun seedDemoData() = viewModelScope.launch {
        handle(repo.seedDemoData())
    }

    fun recordIncome(amount: Long, detail: String, note: String, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        handle(repo.recordIncome(amount, detail, note), onSuccess)
    }

    fun recordExpense(
        amount: Long,
        walletId: String,
        group: String,
        detail: String,
        isPlanned: Boolean,
        note: String,
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        handle(repo.recordExpense(amount, walletId, group, detail, isPlanned, note), onSuccess)
    }

    fun recordTransfer(
        amount: Long,
        fromWalletId: String,
        toWalletId: String,
        note: String,
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        handle(repo.recordTransfer(amount, fromWalletId, toWalletId, note), onSuccess)
    }

    fun deleteTransaction(txId: String) = viewModelScope.launch {
        handle(repo.deleteTransaction(txId))
    }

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

    fun togglePauseGoal(goalId: String) = viewModelScope.launch {
        handle(repo.togglePauseGoal(goalId))
    }

    fun createCustomWallet(name: String, icon: String, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        handle(repo.createCustomWallet(name, icon), onSuccess)
    }

    fun archiveWallet(walletId: String, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        handle(repo.archiveWallet(walletId), onSuccess)
    }
}
