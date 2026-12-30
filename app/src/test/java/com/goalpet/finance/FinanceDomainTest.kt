package com.goalpet.finance

import com.goalpet.finance.data.local.AppDatabase
import com.goalpet.finance.data.local.GoalStatus
import com.goalpet.finance.data.local.GoalWithBalance
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.domain.calculateSavingsPlan
import com.goalpet.finance.domain.parseQuickTransaction
import com.goalpet.finance.domain.petStageForPercent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceDomainTest {

    @Test
    fun savingsPlan_matchesProductBriefExample() {
        val today = 20_000L
        val plan = calculateSavingsPlan(
            targetAmount = 25_000_000L,
            currentBalance = 5_000_000L,
            deadlineEpochDay = today + 300L,
            todayEpochDay = today
        )
        assertNotNull(plan)
        assertEquals(20_000_000L, plan!!.remainingAmount)
        assertEquals(2_000_000L, plan.perMonth)
        assertTrue(plan.perWeek > 0L)
        assertTrue(plan.perDay > 0L)
    }

    @Test
    fun savingsPlan_returnsNullWhenNoDeadline() {
        assertNull(calculateSavingsPlan(10_000_000L, 2_000_000L, null))
    }

    @Test
    fun goalProgress_capsDisplayAt100ButPreservesExactBalance() {
        val goal = GoalWithBalance(
            id = "g1",
            name = "Laptop",
            description = "",
            reason = "",
            icon = "💻",
            targetAmount = 20_000_000L,
            deadlineEpochDay = null,
            startEpochDay = 20_000L,
            status = GoalStatus.COMPLETED,
            walletId = "gw_1",
            petSpecies = PetSpecies.MOCHI,
            petName = "Mochi",
            highestStageUnlocked = 4,
            createdAt = 0L,
            completedAt = 1L,
            currentBalance = 22_500_000L
        )
        assertEquals(100, goal.displayProgressPercent)
        assertEquals(0L, goal.remainingAmount)
        assertTrue(goal.isOverTarget)
        assertEquals(22_500_000L, goal.currentBalance)
    }

    @Test
    fun petStages_followMilestonesAccurately() {
        assertEquals(0, petStageForPercent(0))
        assertEquals(0, petStageForPercent(24))
        assertEquals(1, petStageForPercent(25))
        assertEquals(2, petStageForPercent(50))
        assertEquals(3, petStageForPercent(75))
        assertEquals(4, petStageForPercent(100))
        assertEquals(4, petStageForPercent(140))
    }

    @Test
    fun quickParser_parsesBreakfast10k() {
        val parsed = parseQuickTransaction("ăn sáng 10k")
        assertNotNull(parsed)
        assertEquals(TransactionType.EXPENSE, parsed!!.type)
        assertEquals(10_000L, parsed.amount)
        assertEquals(AppDatabase.SPENDING_WALLET_ID, parsed.walletId)
        assertEquals("Ăn uống", parsed.categoryGroup)
        assertEquals("Ăn sáng", parsed.categoryDetail)
        assertFalse(parsed.isUncertain)
    }

    @Test
    fun quickParser_parsesSalaryToMainWallet() {
        val parsed = parseQuickTransaction("lương 18tr")
        assertNotNull(parsed)
        assertEquals(TransactionType.INCOME, parsed!!.type)
        assertEquals(18_000_000L, parsed.amount)
        assertEquals(AppDatabase.MAIN_WALLET_ID, parsed.walletId)
        assertFalse(parsed.isUncertain)
    }

    @Test
    fun quickParser_flagsAmbiguousInputAsUncertain() {
        val parsed = parseQuickTransaction("mua đồ 200k")
        assertNotNull(parsed)
        assertEquals(200_000L, parsed!!.amount)
        assertTrue(parsed.isUncertain)
    }

    @Test
    fun currencyFormatter_supportsMultipleCurrencies() {
        assertEquals("12.500đ", com.goalpet.finance.domain.formatMoney(12_500L, com.goalpet.finance.domain.AppCurrency.VND))
        assertEquals("$1,250", com.goalpet.finance.domain.formatMoney(1_250L, com.goalpet.finance.domain.AppCurrency.USD))
        assertEquals("€900", com.goalpet.finance.domain.formatMoney(900L, com.goalpet.finance.domain.AppCurrency.EUR))
        assertEquals("¥50,000", com.goalpet.finance.domain.formatMoney(50_000L, com.goalpet.finance.domain.AppCurrency.JPY))
    }

    @Test
    fun pinHashing_isDeterministicWithSameSaltAndDiffersOtherwise() {
        val h1 = com.goalpet.finance.data.AppPreferences.hashPin("1234", "saltA")
        val h2 = com.goalpet.finance.data.AppPreferences.hashPin("1234", "saltA")
        val h3 = com.goalpet.finance.data.AppPreferences.hashPin("4321", "saltA")
        val h4 = com.goalpet.finance.data.AppPreferences.hashPin("1234", "saltB")
        assertEquals(h1, h2)
        assertFalse(h1 == h3)
        assertFalse(h1 == h4)
    }
}
