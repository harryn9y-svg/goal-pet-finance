package com.goalpet.finance.domain

import com.goalpet.finance.data.local.GoalStatus
import com.goalpet.finance.data.local.GoalWithBalance
import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

enum class RecoveryOptionType {
    BOOST_MONTHLY_SAVINGS,
    EXTEND_DEADLINE,
    KEEP_CURRENT_PLAN
}

data class RecoveryOption(
    val type: RecoveryOptionType,
    val titleVi: String,
    val titleEn: String,
    val detailVi: String,
    val detailEn: String,
    val suggestedMonthlyDelta: Long = 0L,
    val suggestedExtraDays: Long = 0L
)

data class UnexpectedExpenseInsight(
    val expenseAmount: Long,
    val estimatedDelayDays: Long,
    val affectedGoalId: String,
    val affectedGoalName: String,
    val petName: String,
    val options: List<RecoveryOption>
)

data class GoalForecast(
    val goalId: String,
    val avgMonthlyDeposit: Long,
    val estimatedMonthsLeft: Double?,
    val projectedCompletionEpochDay: Long?,
    val isOnTrack: Boolean
)

/**
 * Evaluates whether an unexpected expense meaningfully impacts the user's primary active goal.
 *
 * Non-judgmental & low-noise:
 * - Only triggers when [expenseAmount] is >= 300,000đ OR >= 15% of the primary goal's required
 *   monthly savings AND there is at least one ACTIVE goal with remainingAmount > 0.
 * - Never alerts on tiny coffee/snack purchases.
 * - Always returns 3 respectful, actionable recovery options.
 */
fun evaluateUnexpectedExpenseImpact(
    expenseAmount: Long,
    spendingBalanceAfter: Long,
    activeGoals: List<GoalWithBalance>,
    todayEpochDay: Long = LocalDate.now().toEpochDay()
): UnexpectedExpenseInsight? {
    if (expenseAmount <= 0L) return null

    val eligibleGoals = activeGoals.filter {
        it.status == GoalStatus.ACTIVE && it.remainingAmount > 0L
    }
    if (eligibleGoals.isEmpty()) return null

    // Pick primary active goal: earliest deadline first, then earliest created
    val primary = eligibleGoals.minWith(
        compareBy<GoalWithBalance>(
            { it.deadlineEpochDay == null },
            { it.deadlineEpochDay ?: Long.MAX_VALUE },
            { it.createdAt }
        )
    )

    val savingsPlan = calculateSavingsPlan(
        targetAmount = primary.targetAmount,
        currentBalance = primary.currentBalance,
        deadlineEpochDay = primary.deadlineEpochDay,
        todayEpochDay = todayEpochDay
    )

    val monthlyRequired = savingsPlan?.perMonth ?: 0L
    val meetsAbsoluteThreshold = expenseAmount >= 300_000L
    val meetsRelativeThreshold = monthlyRequired > 0L &&
        expenseAmount >= ceil(monthlyRequired * 0.15).toLong()

    if (!meetsAbsoluteThreshold && !meetsRelativeThreshold) {
        return null
    }

    val dailyPace = when {
        savingsPlan != null && savingsPlan.perDay > 0L -> savingsPlan.perDay
        else -> max(1L, primary.targetAmount / 180L)
    }

    val estimatedDelayDays = max(1L, ceil(expenseAmount.toDouble() / dailyPace.toDouble()).toLong())

    // Spread recovery gently over 1..3 remaining months
    val monthsToSpread = savingsPlan?.let {
        max(1.0, min(3.0, it.daysRemaining.toDouble() / 30.0))
    } ?: 3.0
    val suggestedMonthlyDelta = ceil(expenseAmount.toDouble() / monthsToSpread).toLong()

    val formattedDelta = formatVnd(suggestedMonthlyDelta)
    val spreadMonthsRounded = max(1, ceil(monthsToSpread).toInt())

    val boostOption = RecoveryOption(
        type = RecoveryOptionType.BOOST_MONTHLY_SAVINGS,
        titleVi = "Tăng nhẹ tiết kiệm +$formattedDelta/tháng",
        titleEn = "Boost savings by +$formattedDelta/month",
        detailVi = "Chia đều trong $spreadMonthsRounded tháng tới để giữ nguyên ngày hoàn thành mục tiêu \"${primary.name}\".",
        detailEn = "Spread evenly over the next $spreadMonthsRounded month(s) to keep \"${primary.name}\" on its original deadline.",
        suggestedMonthlyDelta = suggestedMonthlyDelta,
        suggestedExtraDays = 0L
    )

    val extendOption = RecoveryOption(
        type = RecoveryOptionType.EXTEND_DEADLINE,
        titleVi = "Nới nhẹ hạn thêm +$estimatedDelayDays ngày",
        titleEn = "Extend deadline by +$estimatedDelayDays days",
        detailVi = "Giữ nguyên mức tiết kiệm hàng tháng thoải mái, không tạo áp lực cho ngân sách hiện tại.",
        detailEn = "Keep your monthly savings pace comfortable without adding pressure to your budget.",
        suggestedMonthlyDelta = 0L,
        suggestedExtraDays = estimatedDelayDays
    )

    val keepDetailVi = if (spendingBalanceAfter > 0L) {
        "Ví mục tiêu & tiến độ của ${primary.petName} vẫn an toàn. Bạn vẫn còn ${formatVnd(spendingBalanceAfter)} trong ví Tiêu dùng."
    } else {
        "Ví mục tiêu & tiến độ của ${primary.petName} vẫn nguyên vẹn. Bạn có thể tự cân đối lại ở kỳ thu nhập tới."
    }
    val keepDetailEn = if (spendingBalanceAfter > 0L) {
        "Your Goal Wallet and ${primary.petName}'s progress remain untouched, with ${formatVnd(spendingBalanceAfter)} left in Spending."
    } else {
        "Your Goal Wallet and ${primary.petName}'s progress remain untouched. You can rebalance on your next payday."
    }

    val keepOption = RecoveryOption(
        type = RecoveryOptionType.KEEP_CURRENT_PLAN,
        titleVi = "Giữ nguyên kế hoạch hiện tại",
        titleEn = "Keep current plan",
        detailVi = keepDetailVi,
        detailEn = keepDetailEn,
        suggestedMonthlyDelta = 0L,
        suggestedExtraDays = 0L
    )

    return UnexpectedExpenseInsight(
        expenseAmount = expenseAmount,
        estimatedDelayDays = estimatedDelayDays,
        affectedGoalId = primary.id,
        affectedGoalName = primary.name,
        petName = primary.petName,
        options = listOf(boostOption, extendOption, keepOption)
    )
}

/**
 * Forecasts goal completion based on actual net deposit pace over the recent 90-day window
 * (or since goal start, floored at 30 days to avoid unrealistic spikes on day 1).
 */
fun calculateGoalForecast(
    goal: GoalWithBalance,
    transactions: List<TransactionEntity>,
    todayEpochDay: Long = LocalDate.now().toEpochDay()
): GoalForecast {
    val zone = ZoneId.systemDefault()
    val windowStartDay = max(goal.startEpochDay, todayEpochDay - 90L)
    val daysElapsed = max(30L, todayEpochDay - windowStartDay)
    val monthsElapsed = daysElapsed.toDouble() / 30.0

    var netDeposits = 0L
    for (tx in transactions) {
        if (tx.type != TransactionType.TRANSFER) continue
        val isDeposit = tx.toWalletId == goal.walletId
        val isWithdrawal = tx.fromWalletId == goal.walletId
        if (!isDeposit && !isWithdrawal) continue

        val txEpochDay = Instant.ofEpochMilli(tx.timestamp).atZone(zone).toLocalDate().toEpochDay()
        if (txEpochDay in windowStartDay..todayEpochDay) {
            netDeposits += if (isDeposit) tx.amount else -tx.amount
        }
    }

    val avgMonthlyDeposit = if (netDeposits > 0L) {
        (netDeposits.toDouble() / monthsElapsed).roundToLong().coerceAtLeast(1L)
    } else {
        0L
    }

    if (goal.remainingAmount == 0L) {
        return GoalForecast(
            goalId = goal.id,
            avgMonthlyDeposit = avgMonthlyDeposit,
            estimatedMonthsLeft = 0.0,
            projectedCompletionEpochDay = todayEpochDay,
            isOnTrack = true
        )
    }

    if (avgMonthlyDeposit <= 0L) {
        return GoalForecast(
            goalId = goal.id,
            avgMonthlyDeposit = 0L,
            estimatedMonthsLeft = null,
            projectedCompletionEpochDay = null,
            isOnTrack = false
        )
    }

    val estimatedMonthsLeft = goal.remainingAmount.toDouble() / avgMonthlyDeposit.toDouble()
    val estimatedDaysLeft = max(1L, ceil(estimatedMonthsLeft * 30.0).toLong())
    val projectedCompletionEpochDay = todayEpochDay + estimatedDaysLeft
    val isOnTrack = goal.deadlineEpochDay?.let { projectedCompletionEpochDay <= it } ?: true

    return GoalForecast(
        goalId = goal.id,
        avgMonthlyDeposit = avgMonthlyDeposit,
        estimatedMonthsLeft = estimatedMonthsLeft,
        projectedCompletionEpochDay = projectedCompletionEpochDay,
        isOnTrack = isOnTrack
    )
}
