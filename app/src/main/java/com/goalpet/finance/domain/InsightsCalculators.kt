package com.goalpet.finance.domain

import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.TransactionType
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToLong

data class ExpenseCategorySlice(
    val categoryGroup: String,
    val amount: Long,
    /** Percentage of total expenses in range 0f..100f. */
    val percentage: Float
)

data class MonthlyExpensePoint(
    val yearMonth: YearMonth,
    val totalExpense: Long,
    val isCurrentMonth: Boolean
)

data class CategoryDelta(
    val categoryGroup: String,
    val currentMonthAmount: Long,
    val previousThreeMonthAvg: Long,
    /** Signed difference: currentMonthAmount - previousThreeMonthAvg. */
    val deltaAmount: Long
)

data class ThreeMonthComparison(
    /** Ordered chronologically: [Month -3, Month -2, Month -1, Current Month]. */
    val months: List<MonthlyExpensePoint>,
    val currentMonthTotal: Long,
    val previousThreeMonthAvg: Long,
    /** Percentage change vs previous 3-month average; null if previous 3-month average is 0. */
    val deltaPercent: Float?,
    /** Signed difference: currentMonthTotal - previousThreeMonthAvg. */
    val deltaAmount: Long,
    /** Category with the largest absolute shift vs its 3-month average; null if no shift. */
    val topChangingCategory: CategoryDelta?
)

/**
 * Aggregates expense transactions into sorted category slices for pie/donut visualization.
 */
fun calculateCategorySlices(
    transactions: List<TransactionEntity>,
    fallbackGroupName: String = "Khác"
): List<ExpenseCategorySlice> {
    val expenses = transactions.filter { it.type == TransactionType.EXPENSE && it.amount > 0L }
    if (expenses.isEmpty()) return emptyList()

    val total = expenses.sumOf { it.amount }
    if (total <= 0L) return emptyList()

    return expenses
        .groupBy { it.categoryGroup.trim().ifBlank { fallbackGroupName } }
        .map { (group, list) ->
            val sum = list.sumOf { it.amount }
            val pct = ((sum.toDouble() / total.toDouble()) * 100.0).toFloat()
            ExpenseCategorySlice(
                categoryGroup = group,
                amount = sum,
                percentage = pct
            )
        }
        .sortedWith(compareByDescending<ExpenseCategorySlice> { it.amount }.thenBy { it.categoryGroup })
}

/**
 * Aggregates expense transactions belonging to a single [month] into sorted category slices.
 */
fun calculateCategorySlicesForMonth(
    transactions: List<TransactionEntity>,
    month: YearMonth = YearMonth.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    fallbackGroupName: String = "Khác"
): List<ExpenseCategorySlice> {
    val monthExpenses = transactions.filter { tx ->
        tx.type == TransactionType.EXPENSE &&
            tx.amount > 0L &&
            YearMonth.from(Instant.ofEpochMilli(tx.timestamp).atZone(zoneId)) == month
    }
    return calculateCategorySlices(monthExpenses, fallbackGroupName)
}

/**
 * Compares [referenceMonth]'s total expenses and per-category spending against the previous 3 months.
 */
fun calculateThreeMonthComparison(
    transactions: List<TransactionEntity>,
    referenceMonth: YearMonth = YearMonth.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    fallbackGroupName: String = "Khác"
): ThreeMonthComparison {
    val windowMonths = listOf(
        referenceMonth.minusMonths(3),
        referenceMonth.minusMonths(2),
        referenceMonth.minusMonths(1),
        referenceMonth
    )
    val previousMonths = windowMonths.take(3).toSet()
    val windowSet = windowMonths.toSet()

    val totalsByMonth = mutableMapOf<YearMonth, Long>()
    val currentByCategory = mutableMapOf<String, Long>()
    val prevByCategory = mutableMapOf<String, Long>()

    for (tx in transactions) {
        if (tx.type != TransactionType.EXPENSE || tx.amount <= 0L) continue
        val ym = YearMonth.from(Instant.ofEpochMilli(tx.timestamp).atZone(zoneId))
        if (ym !in windowSet) continue

        totalsByMonth[ym] = (totalsByMonth[ym] ?: 0L) + tx.amount
        val group = tx.categoryGroup.trim().ifBlank { fallbackGroupName }
        if (ym == referenceMonth) {
            currentByCategory[group] = (currentByCategory[group] ?: 0L) + tx.amount
        } else if (ym in previousMonths) {
            prevByCategory[group] = (prevByCategory[group] ?: 0L) + tx.amount
        }
    }

    val points = windowMonths.map { ym ->
        MonthlyExpensePoint(
            yearMonth = ym,
            totalExpense = totalsByMonth[ym] ?: 0L,
            isCurrentMonth = ym == referenceMonth
        )
    }

    val currentTotal = totalsByMonth[referenceMonth] ?: 0L
    val prevTotal = windowMonths.take(3).sumOf { totalsByMonth[it] ?: 0L }
    val prevAvg = (prevTotal.toDouble() / 3.0).roundToLong()

    val deltaAmount = currentTotal - prevAvg
    val deltaPercent: Float? = if (prevAvg > 0L) {
        ((deltaAmount.toDouble() / prevAvg.toDouble()) * 100.0).toFloat()
    } else {
        null
    }

    val allCategories = (currentByCategory.keys + prevByCategory.keys)
    val topChanging = allCategories
        .map { group ->
            val cur = currentByCategory[group] ?: 0L
            val prevCatAvg = ((prevByCategory[group] ?: 0L).toDouble() / 3.0).roundToLong()
            CategoryDelta(
                categoryGroup = group,
                currentMonthAmount = cur,
                previousThreeMonthAvg = prevCatAvg,
                deltaAmount = cur - prevCatAvg
            )
        }
        .filter { it.deltaAmount != 0L }
        .sortedWith(
            compareByDescending<CategoryDelta> { abs(it.deltaAmount) }
                .thenByDescending { it.currentMonthAmount }
                .thenBy { it.categoryGroup }
        )
        .firstOrNull()

    return ThreeMonthComparison(
        months = points,
        currentMonthTotal = currentTotal,
        previousThreeMonthAvg = prevAvg,
        deltaPercent = deltaPercent,
        deltaAmount = deltaAmount,
        topChangingCategory = topChanging
    )
}
