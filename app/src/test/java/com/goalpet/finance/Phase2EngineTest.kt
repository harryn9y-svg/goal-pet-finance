package com.goalpet.finance

import com.goalpet.finance.data.local.AppDatabase
import com.goalpet.finance.data.local.GoalStatus
import com.goalpet.finance.data.local.GoalWithBalance
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.domain.RecoveryOptionType
import com.goalpet.finance.domain.calculateGoalForecast
import com.goalpet.finance.domain.evaluateUnexpectedExpenseImpact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class Phase2EngineTest {

    private fun sampleGoal(
        id: String = "goal_1",
        name: String = "Mua MacBook Pro",
        targetAmount: Long = 20_000_000L,
        currentBalance: Long = 8_000_000L,
        startEpochDay: Long = 20_000L,
        deadlineEpochDay: Long? = 20_180L,
        status: GoalStatus = GoalStatus.ACTIVE,
        walletId: String = "gw_1",
        petName: String = "Mochi"
    ) = GoalWithBalance(
        id = id,
        name = name,
        description = "",
        reason = "Work upgrade",
        icon = "💻",
        targetAmount = targetAmount,
        deadlineEpochDay = deadlineEpochDay,
        startEpochDay = startEpochDay,
        status = status,
        walletId = walletId,
        petSpecies = PetSpecies.MOCHI,
        petName = petName,
        highestStageUnlocked = 1,
        createdAt = 1000L,
        completedAt = null,
        currentBalance = currentBalance
    )

    private fun epochDayToMillis(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay)
            .atTime(12, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    @Test
    fun unexpectedExpense_ignoresSmallCoffeeOrSnack() {
        val today = 20_000L
        val goal = sampleGoal(
            targetAmount = 20_000_000L,
            currentBalance = 8_000_000L,
            deadlineEpochDay = today + 180L // required ~2M/month, 15% = 300k
        )

        val insight = evaluateUnexpectedExpenseImpact(
            expenseAmount = 45_000L,
            spendingBalanceAfter = 2_000_000L,
            activeGoals = listOf(goal),
            todayEpochDay = today
        )

        assertNull(insight)
    }

    @Test
    fun unexpectedExpense_ignoresWhenNoActiveGoalsWithRemainingAmount() {
        val today = 20_000L
        val completedGoal = sampleGoal(
            targetAmount = 10_000_000L,
            currentBalance = 10_000_000L,
            status = GoalStatus.COMPLETED
        )

        val insight = evaluateUnexpectedExpenseImpact(
            expenseAmount = 1_500_000L,
            spendingBalanceAfter = 500_000L,
            activeGoals = listOf(completedGoal),
            todayEpochDay = today
        )

        assertNull(insight)
    }

    @Test
    fun unexpectedExpense_triggersOnSignificantExpenseWithThreeRecoveryOptions() {
        val today = 20_000L
        val primaryGoal = sampleGoal(
            id = "g_macbook",
            name = "Mua MacBook Pro",
            targetAmount = 20_000_000L,
            currentBalance = 8_000_000L,
            deadlineEpochDay = today + 180L,
            petName = "Mochi"
        )
        val laterGoal = sampleGoal(
            id = "g_japan",
            name = "Du lịch Nhật Bản",
            targetAmount = 16_000_000L,
            currentBalance = 2_000_000L,
            deadlineEpochDay = today + 300L,
            petName = "Kitsune"
        )

        val insight = evaluateUnexpectedExpenseImpact(
            expenseAmount = 1_200_000L,
            spendingBalanceAfter = 1_800_000L,
            activeGoals = listOf(laterGoal, primaryGoal),
            todayEpochDay = today
        )

        assertNotNull(insight)
        assertEquals("g_macbook", insight!!.affectedGoalId)
        assertEquals("Mua MacBook Pro", insight.affectedGoalName)
        assertEquals("Mochi", insight.petName)
        assertEquals(1_200_000L, insight.expenseAmount)
        assertTrue(insight.estimatedDelayDays >= 1L)
        assertEquals(3, insight.options.size)

        val types = insight.options.map { it.type }
        assertEquals(
            listOf(
                RecoveryOptionType.BOOST_MONTHLY_SAVINGS,
                RecoveryOptionType.EXTEND_DEADLINE,
                RecoveryOptionType.KEEP_CURRENT_PLAN
            ),
            types
        )

        val boost = insight.options[0]
        assertTrue(boost.suggestedMonthlyDelta > 0L)
        assertEquals(0L, boost.suggestedExtraDays)

        val extend = insight.options[1]
        assertEquals(0L, extend.suggestedMonthlyDelta)
        assertEquals(insight.estimatedDelayDays, extend.suggestedExtraDays)

        val keep = insight.options[2]
        assertEquals(0L, keep.suggestedMonthlyDelta)
        assertEquals(0L, keep.suggestedExtraDays)
    }

    @Test
    fun goalForecast_computesOnTrackWhenDepositPaceExceedsDeadline() {
        val start = 20_000L
        val today = start + 60L // 2 months elapsed
        val goal = sampleGoal(
            targetAmount = 15_000_000L,
            currentBalance = 6_000_000L, // remaining 9M
            startEpochDay = start,
            deadlineEpochDay = today + 120L, // 4 months left
            walletId = "gw_forecast"
        )

        // 6M deposited across 2 months -> avg 3M/month -> 3 months left (90 days) <= 120 days
        val txs = listOf(
            TransactionEntity(
                id = "tx_1",
                type = TransactionType.TRANSFER,
                amount = 3_000_000L,
                fromWalletId = AppDatabase.MAIN_WALLET_ID,
                toWalletId = "gw_forecast",
                timestamp = epochDayToMillis(start + 15L)
            ),
            TransactionEntity(
                id = "tx_2",
                type = TransactionType.TRANSFER,
                amount = 3_000_000L,
                fromWalletId = AppDatabase.MAIN_WALLET_ID,
                toWalletId = "gw_forecast",
                timestamp = epochDayToMillis(start + 45L)
            )
        )

        val forecast = calculateGoalForecast(goal, txs, todayEpochDay = today)

        assertEquals(goal.id, forecast.goalId)
        assertEquals(3_000_000L, forecast.avgMonthlyDeposit)
        assertNotNull(forecast.estimatedMonthsLeft)
        assertEquals(3.0, forecast.estimatedMonthsLeft!!, 0.01)
        assertEquals(today + 90L, forecast.projectedCompletionEpochDay)
        assertTrue(forecast.isOnTrack)
    }

    @Test
    fun goalForecast_marksOffTrackWhenNoDepositsAndRemainingBalance() {
        val today = 20_060L
        val goal = sampleGoal(
            targetAmount = 10_000_000L,
            currentBalance = 0L,
            startEpochDay = 20_000L,
            deadlineEpochDay = today + 90L,
            walletId = "gw_empty"
        )

        val forecast = calculateGoalForecast(goal, emptyList(), todayEpochDay = today)

        assertEquals(0L, forecast.avgMonthlyDeposit)
        assertNull(forecast.estimatedMonthsLeft)
        assertNull(forecast.projectedCompletionEpochDay)
        assertFalse(forecast.isOnTrack)
    }

    @Test
    fun goalForecast_handlesAlreadyCompletedGoal() {
        val today = 20_100L
        val goal = sampleGoal(
            targetAmount = 10_000_000L,
            currentBalance = 10_000_000L,
            startEpochDay = 20_000L,
            deadlineEpochDay = today + 30L,
            status = GoalStatus.COMPLETED,
            walletId = "gw_done"
        )

        val forecast = calculateGoalForecast(goal, emptyList(), todayEpochDay = today)

        assertEquals(0.0, forecast.estimatedMonthsLeft!!, 0.001)
        assertEquals(today, forecast.projectedCompletionEpochDay)
        assertTrue(forecast.isOnTrack)
    }
}
