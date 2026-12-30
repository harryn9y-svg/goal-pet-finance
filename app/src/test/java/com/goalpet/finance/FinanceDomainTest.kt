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
    fun quickParser_parsesSpokenVietnameseAndEnglishPhrases() {
        val coffee = parseQuickTransaction("cà phê 45 ngàn")
        assertNotNull(coffee)
        assertEquals(TransactionType.EXPENSE, coffee!!.type)
        assertEquals(45_000L, coffee.amount)
        assertEquals("Cà phê", coffee.categoryDetail)
        assertFalse(coffee.isUncertain)

        val bonus = parseQuickTransaction("thưởng 2 triệu rưỡi")
        assertNotNull(bonus)
        assertEquals(TransactionType.INCOME, bonus!!.type)
        assertEquals(2_500_000L, bonus.amount)
        assertEquals("Thưởng", bonus.categoryDetail)
        assertFalse(bonus.isUncertain)

        val enBreakfast = parseQuickTransaction("breakfast 15")
        assertNotNull(enBreakfast)
        assertEquals(TransactionType.EXPENSE, enBreakfast!!.type)
        assertEquals(15L, enBreakfast.amount)
        assertEquals("Ăn sáng", enBreakfast.categoryDetail)
        assertFalse(enBreakfast.isUncertain)
    }

    @Test
    fun quickListParser_splitsMultiItemSpokenListWithoutCommas() {
        val list = com.goalpet.finance.domain.parseQuickTransactionList(
            "ăn sáng 35 nghìn cà phê 45 ngàn và đổ xăng 80k"
        )
        assertEquals(3, list.size)
        assertEquals(35_000L, list[0].amount)
        assertEquals("Ăn sáng", list[0].categoryDetail)
        assertEquals(45_000L, list[1].amount)
        assertEquals("Cà phê", list[1].categoryDetail)
        assertEquals(80_000L, list[2].amount)
        assertEquals("Xăng", list[2].categoryDetail)
    }

    @Test
    fun quickParser_parsesThousandsSeparatedSpokenAmountsConsistently() {
        val fromK = parseQuickTransaction("ăn sáng 15k")
        val fromNghin = parseQuickTransaction("ăn sáng 15 nghìn")
        val fromNgan = parseQuickTransaction("ăn sáng 15 ngàn")
        val fromDotFormatted = parseQuickTransaction("ăn sáng 15.000")
        val fromDotWithDong = parseQuickTransaction("ăn sáng 15.000 đồng")
        val fromCommaFormatted = parseQuickTransaction("ăn sáng 15,000")
        val fromMillionFormatted = parseQuickTransaction("thuê nhà 1.500.000")

        assertEquals(15_000L, fromK?.amount)
        assertEquals(15_000L, fromNghin?.amount)
        assertEquals(15_000L, fromNgan?.amount)
        assertEquals(15_000L, fromDotFormatted?.amount)
        assertEquals(15_000L, fromDotWithDong?.amount)
        assertEquals(15_000L, fromCommaFormatted?.amount)
        assertEquals(1_500_000L, fromMillionFormatted?.amount)

        val multi = com.goalpet.finance.domain.parseQuickTransactionList(
            "ăn sáng 15.000 cà phê 45.000 đổ xăng 100.000"
        )
        assertEquals(3, multi.size)
        assertEquals(15_000L, multi[0].amount)
        assertEquals(45_000L, multi[1].amount)
        assertEquals(100_000L, multi[2].amount)
    }

    @Test
    fun quickParser_parsesVoiceTransfersBetweenMainAndOtherWallets() {
        val customWallets = listOf(
            com.goalpet.finance.data.local.WalletEntity(
                id = AppDatabase.MAIN_WALLET_ID,
                name = "Ví chính",
                type = com.goalpet.finance.data.local.WalletType.MAIN,
                balance = 10_000_000L,
                icon = "🏦",
                createdAt = 0L
            ),
            com.goalpet.finance.data.local.WalletEntity(
                id = AppDatabase.SAVINGS_WALLET_ID,
                name = "Ví Tiết kiệm",
                type = com.goalpet.finance.data.local.WalletType.SAVINGS,
                balance = 1_000_000L,
                icon = "🐷",
                createdAt = 0L
            ),
            com.goalpet.finance.data.local.WalletEntity(
                id = "gw_laptop",
                name = "Quỹ Mua Laptop",
                type = com.goalpet.finance.data.local.WalletType.GOAL,
                balance = 2_000_000L,
                icon = "💻",
                createdAt = 0L
            )
        )

        val mainToSavings = parseQuickTransaction("chuyển 500k từ ví chính sang ví tiết kiệm", customWallets)
        assertNotNull(mainToSavings)
        assertEquals(TransactionType.TRANSFER, mainToSavings!!.type)
        assertEquals(500_000L, mainToSavings.amount)
        assertEquals(AppDatabase.MAIN_WALLET_ID, mainToSavings.fromWalletId)
        assertEquals(AppDatabase.SAVINGS_WALLET_ID, mainToSavings.toWalletId)
        assertFalse(mainToSavings.isUncertain)

        val mainToGoal = parseQuickTransaction("chuyển 1.500.000 từ main sang mua laptop", customWallets)
        assertNotNull(mainToGoal)
        assertEquals(TransactionType.TRANSFER, mainToGoal!!.type)
        assertEquals(1_500_000L, mainToGoal.amount)
        assertEquals(AppDatabase.MAIN_WALLET_ID, mainToGoal.fromWalletId)
        assertEquals("gw_laptop", mainToGoal.toWalletId)
        assertFalse(mainToGoal.isUncertain)

        val withdrawToMain = parseQuickTransaction("rút 300k từ ví tiết kiệm về ví chính", customWallets)
        assertNotNull(withdrawToMain)
        assertEquals(TransactionType.TRANSFER, withdrawToMain!!.type)
        assertEquals(300_000L, withdrawToMain.amount)
        assertEquals(AppDatabase.SAVINGS_WALLET_ID, withdrawToMain.fromWalletId)
        assertEquals(AppDatabase.MAIN_WALLET_ID, withdrawToMain.toWalletId)

        val transportExpense = parseQuickTransaction("di chuyển grab 45.000", customWallets)
        assertNotNull(transportExpense)
        assertEquals(TransactionType.EXPENSE, transportExpense!!.type)
        assertEquals(45_000L, transportExpense.amount)
    }

    @Test
    fun quickParser_parsesCompoundVietnameseShorthandAndUnknownCategoryAndPlannedFlag() {
        val hamsterList = com.goalpet.finance.domain.parseQuickTransactionList("mua hamster hết 1 triệu 2")
        assertEquals(1, hamsterList.size)
        val hamster = hamsterList.first()
        assertEquals(TransactionType.EXPENSE, hamster.type)
        assertEquals(1_200_000L, hamster.amount)
        assertEquals("Khác", hamster.categoryGroup)
        assertEquals("Mua hamster", hamster.categoryDetail)
        assertTrue(hamster.isPlanned)
        assertTrue(hamster.isUncertain)

        assertEquals(1_200_000L, parseQuickTransaction("mua hamster 1tr2")?.amount)
        assertEquals(1_200_000L, parseQuickTransaction("mua hamster 1 triệu 200 nghìn")?.amount)
        assertEquals(1_250_000L, parseQuickTransaction("mua hamster 1 triệu 25")?.amount)
        assertEquals(1_050_000L, parseQuickTransaction("mua hamster 1 triệu 50 nghìn")?.amount)
        assertEquals(15_500L, parseQuickTransaction("ăn sáng 15k5")?.amount)
        assertEquals(15_500L, parseQuickTransaction("ăn sáng 15 nghìn 5")?.amount)
        assertEquals(15_500L, parseQuickTransaction("ăn sáng 15 nghìn 500")?.amount)

        val unexpected = parseQuickTransaction("mua hamster hết 1 triệu 2 ngoài dự kiến")
        assertNotNull(unexpected)
        assertEquals(1_200_000L, unexpected!!.amount)
        assertEquals("Khác", unexpected.categoryGroup)
        assertEquals("Mua hamster", unexpected.categoryDetail)
        assertFalse(unexpected.isPlanned)

        val multiCompound = com.goalpet.finance.domain.parseQuickTransactionList(
            "mua hamster hết 1 triệu 2 cà phê 35k5"
        )
        assertEquals(2, multiCompound.size)
        assertEquals(1_200_000L, multiCompound[0].amount)
        assertEquals(35_500L, multiCompound[1].amount)
    }

    @Test
    fun quickParser_ignoresDigitsInsideProductNamesAndMatchesCustomLevel2Categories() {
        val ps2List = com.goalpet.finance.domain.parseQuickTransactionList("mua ps2 giá 5 nghìn")
        assertEquals(1, ps2List.size)
        val ps2 = ps2List.first()
        assertEquals(5_000L, ps2.amount)
        assertEquals("Khác", ps2.categoryGroup)
        assertEquals("Mua ps2", ps2.categoryDetail)

        val iphoneList = com.goalpet.finance.domain.parseQuickTransactionList("mua iphone 15 giá 20 triệu")
        assertEquals(1, iphoneList.size)
        assertEquals(20_000_000L, iphoneList.first().amount)
        assertEquals("Mua iphone 15", iphoneList.first().categoryDetail)

        val qtyList = com.goalpet.finance.domain.parseQuickTransactionList("bánh mì 2 cái 30k")
        assertEquals(1, qtyList.size)
        assertEquals(30_000L, qtyList.first().amount)

        val customCats = listOf(
            com.goalpet.finance.data.local.CategoryEntity(
                id = "cat_pet_1",
                groupName = "Thú cưng",
                detailName = "Hamster",
                isIncome = false,
                isHidden = false,
                sortOrder = 0
            )
        )
        val matchedCustom = parseQuickTransaction("mua hamster hết 1 triệu 2", categories = customCats)
        assertNotNull(matchedCustom)
        assertEquals(1_200_000L, matchedCustom!!.amount)
        assertEquals("Thú cưng", matchedCustom.categoryGroup)
        assertEquals("Hamster", matchedCustom.categoryDetail)
        assertFalse(matchedCustom.isUncertain)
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
