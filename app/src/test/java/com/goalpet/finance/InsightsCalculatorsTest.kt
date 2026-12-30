package com.goalpet.finance

import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.domain.calculateCategorySlices
import com.goalpet.finance.domain.calculateCategorySlicesForMonth
import com.goalpet.finance.domain.calculateThreeMonthComparison
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class InsightsCalculatorsTest {

    private val utc = ZoneOffset.UTC

    private fun ts(year: Int, month: Int, day: Int = 15): Long =
        LocalDate.of(year, month, day).atTime(10, 0).toInstant(utc).toEpochMilli()

    private fun expense(
        id: String,
        amount: Long,
        group: String,
        timestamp: Long
    ) = TransactionEntity(
        id = id,
        type = TransactionType.EXPENSE,
        amount = amount,
        walletId = "w_spending",
        categoryGroup = group,
        categoryDetail = group,
        timestamp = timestamp
    )

    @Test
    fun categorySlices_aggregatesExpensesOnlyAndSortsDescending() {
        val txs = listOf(
            TransactionEntity(id = "inc1", type = TransactionType.INCOME, amount = 20_000_000L, walletId = "w_main", timestamp = ts(2026, 5)),
            TransactionEntity(id = "tr1", type = TransactionType.TRANSFER, amount = 5_000_000L, fromWalletId = "w_main", toWalletId = "w_spending", timestamp = ts(2026, 5)),
            expense("e1", 500_000L, "Ăn uống", ts(2026, 5, 2)),
            expense("e2", 1_500_000L, "Ăn uống", ts(2026, 5, 10)),
            expense("e3", 1_000_000L, "Nhà ở", ts(2026, 5, 12)),
            expense("e4", 1_000_000L, "", ts(2026, 5, 14))
        )

        val slices = calculateCategorySlices(txs, fallbackGroupName = "Khác")
        assertEquals(3, slices.size)

        // Sorted descending by amount, tie-broken alphabetically ("Khác" < "Nhà ở")
        assertEquals("Ăn uống", slices[0].categoryGroup)
        assertEquals(2_000_000L, slices[0].amount)
        assertEquals(50.0f, slices[0].percentage, 0.01f)

        assertEquals("Khác", slices[1].categoryGroup)
        assertEquals(1_000_000L, slices[1].amount)
        assertEquals(25.0f, slices[1].percentage, 0.01f)

        assertEquals("Nhà ở", slices[2].categoryGroup)
        assertEquals(1_000_000L, slices[2].amount)
        assertEquals(25.0f, slices[2].percentage, 0.01f)
    }

    @Test
    fun categorySlices_returnsEmptyWhenNoExpenses() {
        val txs = listOf(
            TransactionEntity(id = "inc1", type = TransactionType.INCOME, amount = 10_000_000L, walletId = "w_main", timestamp = ts(2026, 5))
        )
        assertTrue(calculateCategorySlices(txs).isEmpty())
    }

    @Test
    fun categorySlicesForMonth_filtersToTargetMonthOnly() {
        val txs = listOf(
            expense("e1", 400_000L, "Ăn uống", ts(2026, 4, 20)),
            expense("e2", 600_000L, "Nhà ở", ts(2026, 5, 5)),
            expense("e3", 200_000L, "Di chuyển", ts(2026, 5, 18))
        )

        val maySlices = calculateCategorySlicesForMonth(txs, month = YearMonth.of(2026, 5), zoneId = utc)
        assertEquals(2, maySlices.size)
        assertEquals("Nhà ở", maySlices[0].categoryGroup)
        assertEquals(75.0f, maySlices[0].percentage, 0.01f)
        assertEquals("Di chuyển", maySlices[1].categoryGroup)
        assertEquals(25.0f, maySlices[1].percentage, 0.01f)
    }

    @Test
    fun threeMonthComparison_computesDecreaseAverageAndTopChangingCategory() {
        val refMonth = YearMonth.of(2026, 5)
        val txs = listOf(
            // Older than window (should be ignored)
            expense("old", 9_000_000L, "Nhà ở", ts(2026, 1, 10)),
            // Non-expense in current month (should be ignored)
            TransactionEntity(id = "inc", type = TransactionType.INCOME, amount = 30_000_000L, walletId = "w_main", timestamp = ts(2026, 5, 1)),

            // Month -3 (Feb 2026): 3,000,000
            expense("f1", 2_000_000L, "Ăn uống", ts(2026, 2, 10)),
            expense("f2", 1_000_000L, "Nhà ở", ts(2026, 2, 15)),

            // Month -2 (Mar 2026): 4,500,000
            expense("m1", 2_500_000L, "Ăn uống", ts(2026, 3, 10)),
            expense("m2", 1_000_000L, "Nhà ở", ts(2026, 3, 15)),
            expense("m3", 1_000_000L, "Mua sắm", ts(2026, 3, 20)),

            // Month -1 (Apr 2026): 4,500,000
            expense("a1", 3_000_000L, "Ăn uống", ts(2026, 4, 10)),
            expense("a2", 1_500_000L, "Nhà ở", ts(2026, 4, 15)),

            // Current month (May 2026): 3,000,000 vs 3-mo avg 4,000,000 (-25%)
            expense("c1", 1_500_000L, "Ăn uống", ts(2026, 5, 10)), // avg was 2,500,000 -> delta -1,000,000
            expense("c2", 1_100_000L, "Nhà ở", ts(2026, 5, 12)),   // avg was 1,166,667 -> delta -66,667
            expense("c3", 400_000L, "Sức khỏe", ts(2026, 5, 14))   // avg was 0 -> delta +400,000
        )

        val result = calculateThreeMonthComparison(txs, referenceMonth = refMonth, zoneId = utc)

        assertEquals(4, result.months.size)
        assertEquals(YearMonth.of(2026, 2), result.months[0].yearMonth)
        assertEquals(3_000_000L, result.months[0].totalExpense)
        assertFalse(result.months[0].isCurrentMonth)

        assertEquals(YearMonth.of(2026, 3), result.months[1].yearMonth)
        assertEquals(4_500_000L, result.months[1].totalExpense)

        assertEquals(YearMonth.of(2026, 4), result.months[2].yearMonth)
        assertEquals(4_500_000L, result.months[2].totalExpense)

        assertEquals(YearMonth.of(2026, 5), result.months[3].yearMonth)
        assertEquals(3_000_000L, result.months[3].totalExpense)
        assertTrue(result.months[3].isCurrentMonth)

        assertEquals(3_000_000L, result.currentMonthTotal)
        assertEquals(4_000_000L, result.previousThreeMonthAvg)
        assertEquals(-1_000_000L, result.deltaAmount)
        assertNotNull(result.deltaPercent)
        assertEquals(-25.0f, result.deltaPercent!!, 0.01f)

        assertNotNull(result.topChangingCategory)
        assertEquals("Ăn uống", result.topChangingCategory!!.categoryGroup)
        assertEquals(-1_000_000L, result.topChangingCategory!!.deltaAmount)
    }

    @Test
    fun threeMonthComparison_handlesNoPreviousBaselineAndYearBoundary() {
        val refMonth = YearMonth.of(2026, 2)
        val txs = listOf(
            expense("c1", 1_200_000L, "Ăn uống", ts(2026, 2, 5))
        )

        val result = calculateThreeMonthComparison(txs, referenceMonth = refMonth, zoneId = utc)
        assertEquals(
            listOf(
                YearMonth.of(2025, 11),
                YearMonth.of(2025, 12),
                YearMonth.of(2026, 1),
                YearMonth.of(2026, 2)
            ),
            result.months.map { it.yearMonth }
        )
        assertEquals(1_200_000L, result.currentMonthTotal)
        assertEquals(0L, result.previousThreeMonthAvg)
        assertNull(result.deltaPercent)
        assertEquals(1_200_000L, result.deltaAmount)
        assertEquals("Ăn uống", result.topChangingCategory?.categoryGroup)
    }
}
