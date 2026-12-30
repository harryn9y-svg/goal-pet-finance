package com.goalpet.finance.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goalpet.finance.domain.AppCurrency
import com.goalpet.finance.domain.ExpenseCategorySlice
import com.goalpet.finance.domain.ThreeMonthComparison
import com.goalpet.finance.domain.formatMoney
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Calm, accessible, non-judgmental palette harmonized with GoalPet's Sage & Slate theme. */
val ExpenseCategoryPalette: List<Color> = listOf(
    Color(0xFF1F7A5C), // Sage Green
    Color(0xFF3B6E8C), // Ocean Slate
    Color(0xFFD4882A), // Warm Amber
    Color(0xFF5C6BC0), // Soft Indigo
    Color(0xFF2B8A8A), // Teal Mist
    Color(0xFFC96A6A), // Muted Terracotta
    Color(0xFF6B8E4E), // Olive Moss
    Color(0xFF8A6399)  // Muted Plum
)

/**
 * Pure Jetpack Compose Canvas Donut Chart + color-coded legend for expense category breakdown.
 */
@Composable
fun ExpenseDonutChartSection(
    slices: List<ExpenseCategorySlice>,
    totalAmount: Long,
    currency: AppCurrency,
    isVietnamese: Boolean,
    modifier: Modifier = Modifier
) {
    var playAnim by remember(slices) { mutableStateOf(false) }
    LaunchedEffect(slices) { playAnim = true }
    val sweepProgress by animateFloatAsState(
        targetValue = if (playAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "donutSweep"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val centerLabel = if (isVietnamese) "Tổng chi" else "Total"
    val highestTag = if (isVietnamese) "Cao nhất" else "Highest"
    val lowestTag = if (isVietnamese) "Thấp nhất" else "Lowest"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Donut Chart Canvas with centered total
        Box(
            modifier = Modifier.size(184.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(176.dp)) {
                val strokeWidth = 26.dp.toPx()
                val arcDiameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                val arcSize = Size(arcDiameter, arcDiameter)

                // Background ring
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )

                if (slices.isNotEmpty()) {
                    val gapDegrees = if (slices.size > 1) 2f else 0f
                    var startAngle = -90f
                    slices.forEachIndexed { index, slice ->
                        val rawSweep = (slice.percentage / 100f) * 360f * sweepProgress
                        val sweep = (rawSweep - gapDegrees).coerceAtLeast(if (rawSweep > 0f) 1.2f else 0f)
                        drawArc(
                            color = ExpenseCategoryPalette[index % ExpenseCategoryPalette.size],
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        startAngle += rawSweep
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatCompactMoney(totalAmount, currency, isVietnamese),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Color-coded legend sorted from highest to lowest
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEachIndexed { index, slice ->
                val sliceColor = ExpenseCategoryPalette[index % ExpenseCategoryPalette.size]
                val pctText = when {
                    slice.percentage > 0f && slice.percentage < 1f -> "<1%"
                    else -> "${slice.percentage.roundToInt()}%"
                }
                val badgeText = when {
                    slices.size >= 2 && index == 0 -> highestTag
                    slices.size >= 2 && index == slices.lastIndex -> lowestTag
                    else -> null
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(sliceColor)
                        )
                        Text(
                            text = slice.categoryGroup,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (badgeText != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = sliceColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = sliceColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Text(
                        text = "${formatMoney(slice.amount, currency)} • $pctText",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * 3-Month Expense Comparison card comparing the current month against the previous 3 months
 * with a pure Compose Canvas 4-bar visual chart, 3-month average dashed baseline, delta %, and top changing category.
 */
@Composable
fun ThreeMonthComparisonCard(
    comparison: ThreeMonthComparison,
    currency: AppCurrency,
    isVietnamese: Boolean,
    modifier: Modifier = Modifier
) {
    val title = if (isVietnamese) "So sánh 3 tháng gần nhất" else "3-Month Expense Comparison"
    val subtitle = if (isVietnamese) {
        "Tháng hiện tại so với trung bình 3 tháng trước"
    } else {
        "Current month vs previous 3-month average"
    }
    val thisMonthLabel = if (isVietnamese) "Tháng này" else "This month"
    val avgLabel = if (isVietnamese) "TB 3 tháng trước" else "3-mo average"

    val deltaPctRounded = comparison.deltaPercent?.roundToInt()
    val isLower = comparison.deltaAmount < 0L
    val isHigher = comparison.deltaAmount > 0L

    // Calm, non-judgmental badge colors (Sage for lower, Warm Amber for higher, Neutral for steady)
    val badgeBg = when {
        deltaPctRounded == null -> MaterialTheme.colorScheme.surfaceVariant
        isLower -> MaterialTheme.colorScheme.primaryContainer
        isHigher -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeFg = when {
        deltaPctRounded == null -> MaterialTheme.colorScheme.onSurfaceVariant
        isLower -> MaterialTheme.colorScheme.primary
        isHigher -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val badgeText = when {
        deltaPctRounded == null -> if (isVietnamese) {
            "Chưa có dữ liệu 3 tháng trước để so sánh"
        } else {
            "No prior 3-month baseline yet"
        }
        deltaPctRounded < 0 -> if (isVietnamese) {
            "↓ Giảm ${abs(deltaPctRounded)}% so với TB 3 tháng"
        } else {
            "↓ ${abs(deltaPctRounded)}% lower than 3-mo avg"
        }
        deltaPctRounded > 0 -> if (isVietnamese) {
            "↑ Tăng +${deltaPctRounded}% so với TB 3 tháng"
        } else {
            "↑ +${deltaPctRounded}% higher than 3-mo avg"
        }
        else -> if (isVietnamese) {
            "≈ Ổn định so với TB 3 tháng"
        } else {
            "≈ Steady vs 3-mo average"
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Summary numbers: Current Month vs 3-Month Average
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            thisMonthLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            formatMoney(comparison.currentMonthTotal, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            avgLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            formatMoney(comparison.previousThreeMonthAvg, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Delta % pill
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeBg
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // 4-Bar Visual Comparison Chart
            FourMonthExpenseBarChart(
                comparison = comparison,
                currency = currency,
                isVietnamese = isVietnamese
            )

            // Top changing category insight
            comparison.topChangingCategory?.let { top ->
                val sign = if (top.deltaAmount > 0L) "+" else "-"
                val formattedDelta = formatMoney(abs(top.deltaAmount), currency)
                val shiftText = if (isVietnamese) {
                    "Biến động rõ nhất: ${top.categoryGroup} ($sign$formattedDelta so với TB 3 tháng)"
                } else {
                    "Biggest shift: ${top.categoryGroup} ($sign$formattedDelta vs 3-mo avg)"
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = shiftText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FourMonthExpenseBarChart(
    comparison: ThreeMonthComparison,
    currency: AppCurrency,
    isVietnamese: Boolean
) {
    val months = comparison.months
    if (months.isEmpty()) return

    val maxVal = maxOf(
        months.maxOfOrNull { it.totalExpense } ?: 0L,
        comparison.previousThreeMonthAvg,
        1L
    ).toFloat()

    val pastBarColor = Color(0xFF8AA2B3)
    val currentBarColor = if (comparison.deltaAmount > 0L && comparison.previousThreeMonthAvg > 0L) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val avgLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val baselineColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Compact amount labels above each bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            months.forEach { point ->
                Text(
                    text = if (point.totalExpense == 0L) "0" else formatCompactMoney(point.totalExpense, currency, isVietnamese),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (point.isCurrentMonth) FontWeight.Bold else FontWeight.Normal,
                    color = if (point.isCurrentMonth) currentBarColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Pure Compose Canvas for 4 rounded bars + dashed 3-month average line
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
        ) {
            val chartHeight = size.height - 4.dp.toPx()
            val slotWidth = size.width / months.size
            val barWidth = (slotWidth * 0.44f).coerceAtMost(38.dp.toPx())
            val cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

            // Bottom axis line
            drawLine(
                color = baselineColor,
                start = Offset(0f, chartHeight),
                end = Offset(size.width, chartHeight),
                strokeWidth = 1.dp.toPx()
            )

            // Draw the 4 bars
            months.forEachIndexed { index, point ->
                val ratio = (point.totalExpense / maxVal).coerceIn(0f, 1f)
                val barHeight = if (point.totalExpense > 0L) {
                    (chartHeight * ratio).coerceAtLeast(6.dp.toPx())
                } else {
                    2.dp.toPx()
                }
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val top = chartHeight - barHeight

                drawRoundRect(
                    color = if (point.isCurrentMonth) currentBarColor else pastBarColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = cornerRadius
                )
            }

            // Dashed horizontal reference line for the 3-month average
            if (comparison.previousThreeMonthAvg > 0L) {
                val avgRatio = (comparison.previousThreeMonthAvg / maxVal).coerceIn(0f, 1f)
                val avgY = (chartHeight - chartHeight * avgRatio).coerceIn(2.dp.toPx(), chartHeight - 2.dp.toPx())
                drawLine(
                    color = avgLineColor,
                    start = Offset(0f, avgY),
                    end = Offset(size.width, avgY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }
        }

        // Month labels below each bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            months.forEach { point ->
                val label = formatMonthShort(point.yearMonth, point.isCurrentMonth, isVietnamese)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (point.isCurrentMonth) FontWeight.Bold else FontWeight.Normal,
                    color = if (point.isCurrentMonth) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Subtle dashed-line legend note when baseline exists
        if (comparison.previousThreeMonthAvg > 0L) {
            Text(
                text = if (isVietnamese) {
                    "--- Đường nét đứt: Trung bình 3 tháng trước (${formatMoney(comparison.previousThreeMonthAvg, currency)})"
                } else {
                    "--- Dashed line: 3-month average (${formatMoney(comparison.previousThreeMonthAvg, currency)})"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatMonthShort(ym: YearMonth, isCurrent: Boolean, isVietnamese: Boolean): String {
    if (isCurrent) return if (isVietnamese) "Nay" else "Now"
    return if (isVietnamese) {
        "T${ym.monthValue}"
    } else {
        ym.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
    }
}

private fun formatCompactMoney(amount: Long, currency: AppCurrency, isVietnamese: Boolean): String {
    val absAmt = abs(amount)
    val sign = if (amount < 0L) "-" else ""
    return when {
        currency == AppCurrency.VND && absAmt >= 1_000_000L -> {
            val millions = absAmt / 1_000_000.0
            val text = if (millions >= 10.0) String.format(Locale.US, "%.0f", millions)
            else String.format(Locale.US, "%.1f", millions).removeSuffix(".0")
            val unit = if (isVietnamese) "tr" else "M"
            "$sign$text$unit"
        }
        currency == AppCurrency.VND && absAmt >= 1_000L -> {
            val thousands = (absAmt / 1_000.0).roundToInt()
            "$sign${thousands}k"
        }
        currency != AppCurrency.VND && absAmt >= 1_000_000L -> {
            val millions = absAmt / 1_000_000.0
            val text = String.format(Locale.US, "%.1f", millions).removeSuffix(".0")
            "$sign${currency.symbol}${text}M"
        }
        currency != AppCurrency.VND && absAmt >= 1_000L -> {
            val thousands = absAmt / 1_000.0
            val text = String.format(Locale.US, "%.1f", thousands).removeSuffix(".0")
            "$sign${currency.symbol}${text}k"
        }
        else -> formatMoney(amount, currency)
    }
}
