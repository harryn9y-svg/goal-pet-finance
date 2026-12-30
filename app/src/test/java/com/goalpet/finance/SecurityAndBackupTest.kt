package com.goalpet.finance

import com.goalpet.finance.data.AppPreferences
import com.goalpet.finance.data.AppThemeMode
import com.goalpet.finance.data.BackupPayload
import com.goalpet.finance.data.LocalBackupManager
import com.goalpet.finance.data.local.BudgetEntity
import com.goalpet.finance.data.local.CategoryEntity
import com.goalpet.finance.data.local.GoalEntity
import com.goalpet.finance.data.local.GoalStatus
import com.goalpet.finance.data.local.PetMilestoneEntity
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.data.local.RecurringTransactionEntity
import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.data.local.WalletEntity
import com.goalpet.finance.data.local.WalletType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndBackupTest {

    @Test
    fun generateRecoveryCode_matchesFormatAndExcludesAmbiguousCharacters() {
        val pattern = Regex("^[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$")
        val ambiguous = setOf('0', 'O', '1', 'I')
        val samples = (1..50).map { AppPreferences.generateRecoveryCode() }

        samples.forEach { code ->
            assertEquals(14, code.length)
            assertTrue("Code $code did not match expected Base32 format", pattern.matches(code))
            assertFalse(code.any { it in ambiguous })
        }
        assertTrue("Generated codes should be unique", samples.toSet().size > 45)
    }

    @Test
    fun normalizeRecoveryCode_stripsHyphensWhitespaceAndUppercases() {
        assertEquals("ABCD2345EFGH", AppPreferences.normalizeRecoveryCode("abcd-2345-efgh"))
        assertEquals("ABCD2345EFGH", AppPreferences.normalizeRecoveryCode("  ab cd - 2345\t- efgh \n "))
        assertEquals("", AppPreferences.normalizeRecoveryCode("  ---  "))
    }

    @Test
    fun hashPin_isDeterministicAndSaltSensitive() {
        val hash1 = AppPreferences.hashPin("1234", "saltA")
        val hash2 = AppPreferences.hashPin("1234", "saltA")
        val hashDiffSalt = AppPreferences.hashPin("1234", "saltB")
        val hashDiffPin = AppPreferences.hashPin("5678", "saltA")

        assertEquals(64, hash1.length)
        assertTrue(hash1.all { it in '0'..'9' || it in 'a'..'f' })
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, hashDiffSalt)
        assertNotEquals(hash1, hashDiffPin)
    }

    @Test
    fun appThemeMode_fromCodeHandlesAllValuesAndFallback() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromCode("system"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromCode("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromCode("dark"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromCode(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromCode("unknown"))
    }

    @Test
    fun localBackupManager_roundTripsFullPayload() {
        val original = BackupPayload(
            wallets = listOf(
                WalletEntity(
                    id = "w_main",
                    name = "Ví chính",
                    type = WalletType.MAIN,
                    balance = 15_000_000L,
                    icon = "🏦",
                    isArchived = false,
                    createdAt = 1_700_000_000_000L
                ),
                WalletEntity(
                    id = "w_goal_1",
                    name = "Goal: MacBook",
                    type = WalletType.GOAL,
                    balance = 5_000_000L,
                    icon = "💻",
                    isArchived = false,
                    createdAt = 1_700_000_100_000L
                )
            ),
            goals = listOf(
                GoalEntity(
                    id = "g_1",
                    name = "MacBook Pro",
                    description = "Work upgrade",
                    reason = "Faster builds",
                    icon = "💻",
                    targetAmount = 40_000_000L,
                    deadlineEpochDay = 20_500L,
                    startEpochDay = 20_100L,
                    status = GoalStatus.ACTIVE,
                    walletId = "w_goal_1",
                    petSpecies = PetSpecies.KITSUNE,
                    petName = "Yuki",
                    highestStageUnlocked = 2,
                    createdAt = 1_700_000_100_000L,
                    completedAt = null
                )
            ),
            transactions = listOf(
                TransactionEntity(
                    id = "tx_1",
                    type = TransactionType.INCOME,
                    amount = 20_000_000L,
                    walletId = "w_main",
                    fromWalletId = null,
                    toWalletId = null,
                    categoryGroup = "Thu nhập",
                    categoryDetail = "Lương",
                    isPlanned = true,
                    note = "Tháng 12",
                    timestamp = 1_700_000_200_000L
                ),
                TransactionEntity(
                    id = "tx_2",
                    type = TransactionType.TRANSFER,
                    amount = 5_000_000L,
                    walletId = null,
                    fromWalletId = "w_main",
                    toWalletId = "w_goal_1",
                    categoryGroup = "Transfer",
                    categoryDetail = "Goal Deposit",
                    isPlanned = true,
                    note = "Nạp mục tiêu",
                    timestamp = 1_700_000_300_000L
                )
            ),
            categories = listOf(
                CategoryEntity(
                    id = "cat_1",
                    groupName = "Ăn uống",
                    detailName = "Cà phê",
                    isIncome = false,
                    isHidden = false,
                    sortOrder = 3
                )
            ),
            milestones = listOf(
                PetMilestoneEntity(
                    id = "ms_1",
                    goalId = "g_1",
                    code = "PCT_25",
                    label = "Đạt 25% mục tiêu",
                    achievedAt = 1_700_000_400_000L
                )
            ),
            schemaVersion = LocalBackupManager.SCHEMA_VERSION,
            exportedAt = 1_700_000_500_000L
        )

        val json = LocalBackupManager.toJson(original)
        val restored = LocalBackupManager.fromJson(json)

        assertEquals(original, restored)
        assertNull(restored.goals.first().completedAt)
        assertNull(restored.transactions.first().fromWalletId)
        assertNull(restored.transactions[1].walletId)
    }

    @Test
    fun localBackupManager_roundTripsRecurringAndBudgetsAndReadsV1Json() {
        val recurring = listOf(
            RecurringTransactionEntity(
                id = "rec_1",
                type = TransactionType.EXPENSE,
                amount = 4_500_000L,
                walletId = "w_spending",
                fromWalletId = null,
                toWalletId = null,
                categoryGroup = "Nhà ở",
                categoryDetail = "Tiền thuê nhà",
                note = "Thuê trọ hàng tháng",
                dayOfMonth = 5,
                isActive = true,
                lastExecutedEpochDay = 20_105L,
                createdAt = 1_700_000_600_000L
            ),
            RecurringTransactionEntity(
                id = "rec_2",
                type = TransactionType.TRANSFER,
                amount = 2_000_000L,
                walletId = null,
                fromWalletId = "w_main",
                toWalletId = "w_savings",
                categoryGroup = "",
                categoryDetail = "",
                note = "Tiết kiệm định kỳ",
                dayOfMonth = 15,
                isActive = false,
                lastExecutedEpochDay = null,
                createdAt = 1_700_000_700_000L
            )
        )
        val budgets = listOf(
            BudgetEntity(
                id = "bdg_1",
                categoryGroup = "Ăn uống",
                monthlyLimit = 3_000_000L,
                isActive = true,
                createdAt = 1_700_000_800_000L
            ),
            BudgetEntity(
                id = "bdg_2",
                categoryGroup = "Giải trí",
                monthlyLimit = 1_000_000L,
                isActive = false,
                createdAt = 1_700_000_900_000L
            )
        )

        val json = LocalBackupManager.toJson(
            wallets = emptyList(),
            goals = emptyList(),
            transactions = emptyList(),
            categories = emptyList(),
            milestones = emptyList(),
            recurringTransactions = recurring,
            budgets = budgets,
            exportedAt = 1_700_001_000_000L
        )
        val restored = LocalBackupManager.fromJson(json)

        assertEquals(2, restored.schemaVersion)
        assertEquals(recurring, restored.recurringTransactions)
        assertEquals(budgets, restored.budgets)
        assertNull(restored.recurringTransactions[0].fromWalletId)
        assertNull(restored.recurringTransactions[1].walletId)
        assertNull(restored.recurringTransactions[1].lastExecutedEpochDay)

        val v1Json = """
            {
              "schemaVersion": 1,
              "exportedAt": 1700000000000,
              "wallets": [
                {"id": "w_main", "name": "Ví chính", "type": "MAIN", "balance": 1000000, "icon": "🏦", "isArchived": false, "createdAt": 1700000000000}
              ],
              "goals": [],
              "transactions": [],
              "categories": [],
              "milestones": []
            }
        """.trimIndent()
        val restoredV1 = LocalBackupManager.fromJson(v1Json)

        assertEquals(1, restoredV1.schemaVersion)
        assertEquals(1, restoredV1.wallets.size)
        assertTrue(restoredV1.recurringTransactions.isEmpty())
        assertTrue(restoredV1.budgets.isEmpty())
    }

    @Test
    fun localBackupManager_resilientToMissingOptionalFields() {
        val restored = LocalBackupManager.fromJson("{}")

        assertEquals(LocalBackupManager.SCHEMA_VERSION, restored.schemaVersion)
        assertTrue(restored.wallets.isEmpty())
        assertTrue(restored.goals.isEmpty())
        assertTrue(restored.transactions.isEmpty())
        assertTrue(restored.categories.isEmpty())
        assertTrue(restored.milestones.isEmpty())
        assertTrue(restored.recurringTransactions.isEmpty())
        assertTrue(restored.budgets.isEmpty())
    }
}
