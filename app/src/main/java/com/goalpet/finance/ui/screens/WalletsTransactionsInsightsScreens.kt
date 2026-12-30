package com.goalpet.finance.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goalpet.finance.data.local.AppDatabase
import com.goalpet.finance.data.local.GoalStatus
import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.data.local.WalletEntity
import com.goalpet.finance.data.local.WalletType
import com.goalpet.finance.domain.calculateCategorySlices
import com.goalpet.finance.domain.calculateCategorySlicesForMonth
import com.goalpet.finance.domain.calculateThreeMonthComparison
import com.goalpet.finance.domain.formatMoney
import com.goalpet.finance.domain.parseQuickTransaction
import com.goalpet.finance.ui.FinanceViewModel
import com.goalpet.finance.ui.components.ExpenseDonutChartSection
import com.goalpet.finance.ui.components.ThreeMonthComparisonCard
import com.goalpet.finance.ui.i18n.AppLanguage
import com.goalpet.finance.ui.i18n.LocalAppCurrency
import com.goalpet.finance.ui.i18n.LocalAppStrings
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val txDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun WalletsScreen(
    viewModel: FinanceViewModel,
    onGoalWalletClick: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val wallets by viewModel.wallets.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val totalAssets by viewModel.totalAssets.collectAsState()

    val activeWallets = remember(wallets) { wallets.filter { !it.isArchived } }
    val mainWallet = activeWallets.find { it.type == WalletType.MAIN }
    val subWallets = activeWallets.filter {
        it.type in listOf(WalletType.SPENDING, WalletType.SAVINGS, WalletType.INVESTMENT, WalletType.CUSTOM)
    }
    val goalWallets = activeWallets.filter { it.type == WalletType.GOAL }

    var showCreateWallet by remember { mutableStateOf(false) }
    var newWalletName by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf<WalletEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.walletsTitle, style = MaterialTheme.typography.headlineMedium)
                OutlinedButton(onClick = { showCreateWallet = true }, shape = RoundedCornerShape(12.dp)) {
                    Text(s.addWalletBtn)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF14211D))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = s.totalAssetsTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = formatMoney(totalAssets, currency),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = s.localDataDisclaimer,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
        }

        mainWallet?.let { mw ->
            item { Text(s.mainHubSection, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item(key = mw.id) {
                WalletRowCard(
                    wallet = mw,
                    subtitle = s.mainHubSubtitle,
                    onClick = { selectedWallet = mw }
                )
            }
        }

        item { Text(s.subWalletsSection, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(subWallets, key = { it.id }) { w ->
            WalletRowCard(
                wallet = w,
                subtitle = s.subWalletSubtitle,
                onClick = { selectedWallet = w }
            )
        }

        if (goalWallets.isNotEmpty()) {
            item { Text("${s.goalWalletsSection} (${goalWallets.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(goalWallets, key = { it.id }) { gw ->
                val goal = goals.find { it.walletId == gw.id }
                WalletRowCard(
                    wallet = gw,
                    subtitle = s.goalWalletSubtitle,
                    onClick = {
                        if (goal != null) onGoalWalletClick(goal.id) else selectedWallet = gw
                    }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showCreateWallet) {
        AlertDialog(
            onDismissRequest = { showCreateWallet = false },
            title = { Text(s.createCustomWalletTitle) },
            text = {
                OutlinedTextField(
                    value = newWalletName,
                    onValueChange = { newWalletName = it },
                    label = { Text(s.walletNameLabel) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createCustomWallet(newWalletName, "💼") {
                        newWalletName = ""
                        showCreateWallet = false
                    }
                }) { Text(s.createWalletAction) }
            },
            dismissButton = { TextButton(onClick = { showCreateWallet = false }) { Text(s.cancel) } }
        )
    }

    selectedWallet?.let { w ->
        AlertDialog(
            onDismissRequest = { selectedWallet = null },
            title = { Text("${w.icon} ${w.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${s.currentBalanceLabel}: ${formatMoney(w.balance, currency)}", style = MaterialTheme.typography.titleMedium)
                    Text("${s.walletTypeLabel}: ${w.type.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (w.type != WalletType.MAIN && w.type != WalletType.SPENDING) {
                        Text(
                            s.archiveWalletNote,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                if (w.type != WalletType.MAIN && w.type != WalletType.SPENDING) {
                    OutlinedButton(onClick = {
                        viewModel.archiveWallet(w.id) { selectedWallet = null }
                    }) { Text(s.archiveWalletBtn) }
                }
            },
            dismissButton = { TextButton(onClick = { selectedWallet = null }) { Text(s.close) } }
        )
    }
}

@Composable
private fun WalletRowCard(wallet: WalletEntity, subtitle: String, onClick: () -> Unit) {
    val currency = LocalAppCurrency.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${wallet.icon} ${wallet.name}", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = formatMoney(wallet.balance, currency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (wallet.type == WalletType.GOAL) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Transactions screen with fixed top header (search, filters, summary)
 * and a dedicated framed scrollable section for the transaction list.
 */
@Composable
fun TransactionsScreen(viewModel: FinanceViewModel) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val transactions by viewModel.transactions.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val walletNames = remember(wallets) { wallets.associate { it.id to it.name } }

    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var txToDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val filtered = remember(transactions, searchQuery, filter) {
        transactions.filter { tx ->
            val matchType = when (filter) {
                "INCOME" -> tx.type == TransactionType.INCOME
                "EXPENSE" -> tx.type == TransactionType.EXPENSE
                "TRANSFER" -> tx.type == TransactionType.TRANSFER
                "UNEXPECTED" -> tx.type == TransactionType.EXPENSE && !tx.isPlanned
                else -> true
            }
            val matchQuery = searchQuery.isBlank() ||
                tx.categoryDetail.contains(searchQuery, ignoreCase = true) ||
                tx.categoryGroup.contains(searchQuery, ignoreCase = true) ||
                tx.note.contains(searchQuery, ignoreCase = true)
            matchType && matchQuery
        }
    }

    val totalIncome = remember(transactions) { transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount } }
    val totalExpense = remember(transactions) { transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Fixed Header
        Text(s.transactionsTitle, style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(s.searchPlaceholder) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to s.filterAll,
                "EXPENSE" to s.filterExpense,
                "INCOME" to s.filterIncome,
                "TRANSFER" to s.filterTransfer,
                "UNEXPECTED" to s.filterUnexpected
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
                    label = { Text(label) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(s.totalIncomeLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("+${formatMoney(totalIncome, currency)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(s.totalExpenseLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("-${formatMoney(totalExpense, currency)}", style = MaterialTheme.typography.titleMedium, color = Color(0xFF3B5B76))
                }
            }
        }

        // Framed Scrollable Transaction List Section (inner scroll only, does not scroll the whole screen)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.transactionsSectionTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${filtered.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = s.emptyTransactions,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 76.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { tx ->
                            TransactionRowItem(
                                tx = tx,
                                walletNames = walletNames,
                                onClick = { txToDelete = tx }
                            )
                        }
                    }
                }
            }
        }
    }

    txToDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            title = { Text(s.deleteTxTitle) },
            text = { Text(s.deleteTxMessage) },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteTransaction(tx.id)
                    txToDelete = null
                }) { Text(s.deleteTxConfirm) }
            },
            dismissButton = { TextButton(onClick = { txToDelete = null }) { Text(s.close) } }
        )
    }
}

@Composable
private fun TransactionRowItem(
    tx: TransactionEntity,
    walletNames: Map<String, String>,
    onClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val dateStr = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).toLocalDate().format(txDateFmt)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val title = when (tx.type) {
                    TransactionType.TRANSFER -> "⇄ ${walletNames[tx.fromWalletId] ?: ""} → ${walletNames[tx.toWalletId] ?: ""}"
                    else -> tx.categoryDetail.ifBlank { tx.categoryGroup }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (tx.type == TransactionType.EXPENSE && !tx.isPlanned) {
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                s.unexpectedBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                val subtitle = buildString {
                    append(dateStr)
                    if (tx.type != TransactionType.TRANSFER) {
                        append(" • ")
                        append(tx.categoryGroup)
                        walletNames[tx.walletId]?.let { append(" • $it") }
                    }
                    if (tx.note.isNotBlank()) append(" • ${tx.note}")
                }
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val amountStr = when (tx.type) {
                TransactionType.INCOME -> "+${formatMoney(tx.amount, currency)}"
                TransactionType.EXPENSE -> "-${formatMoney(tx.amount, currency)}"
                TransactionType.TRANSFER -> "⇄ ${formatMoney(tx.amount, currency)}"
            }
            val amountColor = when (tx.type) {
                TransactionType.INCOME -> MaterialTheme.colorScheme.primary
                TransactionType.EXPENSE -> Color(0xFF3B5B76)
                TransactionType.TRANSFER -> Color(0xFF5C6BC0)
            }
            Text(amountStr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = amountColor)
        }
    }
}

@Composable
fun InsightsScreen(viewModel: FinanceViewModel) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val language by viewModel.language.collectAsState()
    val isVi = language == AppLanguage.VI
    val transactions by viewModel.transactions.collectAsState()
    val goals by viewModel.goals.collectAsState()

    val fallbackGroup = if (isVi) "Khác" else "Other"
    val currentMonth = remember { YearMonth.now() }
    var pieScopeThisMonth by remember { mutableStateOf(false) }

    val totalIncome = remember(transactions) {
        transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }
    val totalExpense = remember(transactions) {
        transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }
    val unexpectedTotal = remember(transactions) {
        transactions.filter { it.type == TransactionType.EXPENSE && !it.isPlanned }.sumOf { it.amount }
    }
    val categorySlices = remember(transactions, pieScopeThisMonth, fallbackGroup, currentMonth) {
        if (pieScopeThisMonth) {
            calculateCategorySlicesForMonth(transactions, month = currentMonth, fallbackGroupName = fallbackGroup)
        } else {
            calculateCategorySlices(transactions, fallbackGroupName = fallbackGroup)
        }
    }
    val pieTotal = remember(categorySlices) { categorySlices.sumOf { it.amount } }
    val threeMonthComparison = remember(transactions, fallbackGroup, currentMonth) {
        calculateThreeMonthComparison(
            transactions = transactions,
            referenceMonth = currentMonth,
            fallbackGroupName = fallbackGroup
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text(s.insightsTitle, style = MaterialTheme.typography.headlineMedium) }

        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.cashflowTitle, style = MaterialTheme.typography.titleMedium)
                    val maxVal = maxOf(totalIncome, totalExpense, 1L).toFloat()
                    Text("${s.incomePrefix}: +${formatMoney(totalIncome, currency)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    LinearProgressIndicator(
                        progress = { (totalIncome / maxVal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
                    )
                    Text("${s.expensePrefix}: -${formatMoney(totalExpense, currency)}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF3B5B76))
                    LinearProgressIndicator(
                        progress = { (totalExpense / maxVal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                        color = Color(0xFF3B5B76)
                    )
                }
            }
        }

        // 3-Month Expense Comparison (Current Month vs Previous 3 Months)
        item {
            ThreeMonthComparisonCard(
                comparison = threeMonthComparison,
                currency = currency,
                isVietnamese = isVi
            )
        }

        // Expense Breakdown Donut/Pie Chart + Color-coded Legend
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.categoryBreakdownTitle,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = pieScopeThisMonth,
                                onClick = { pieScopeThisMonth = true },
                                label = { Text(if (isVi) "Tháng này" else "This mo") }
                            )
                            FilterChip(
                                selected = !pieScopeThisMonth,
                                onClick = { pieScopeThisMonth = false },
                                label = { Text(if (isVi) "Tất cả" else "All") }
                            )
                        }
                    }

                    if (categorySlices.isEmpty()) {
                        Text(
                            text = if (isVi) "Chưa có khoản chi tiêu nào trong giai đoạn này."
                            else "No expenses recorded for this period yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        ExpenseDonutChartSection(
                            slices = categorySlices,
                            totalAmount = pieTotal,
                            currency = currency,
                            isVietnamese = isVi
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.unexpectedCardTitle, style = MaterialTheme.typography.titleMedium)
                    Text(formatMoney(unexpectedTotal, currency), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        s.unexpectedCardDesc,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.goalsProgressTitle, style = MaterialTheme.typography.titleMedium)
                    val active = goals.filter { it.status == GoalStatus.ACTIVE }
                    if (active.isEmpty()) {
                        Text(s.noActiveGoals, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        active.forEach { g ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${g.icon} ${g.name}", style = MaterialTheme.typography.bodyMedium)
                                Text("${g.displayProgressPercent}% • ${formatMoney(g.currentBalance, currency)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
fun AddTransactionScreen(
    viewModel: FinanceViewModel,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val wallets by viewModel.wallets.collectAsState()
    val activeWallets = remember(wallets) { wallets.filter { !it.isArchived } }
    val nonMainWallets = remember(activeWallets) { activeWallets.filter { it.id != AppDatabase.MAIN_WALLET_ID } }

    var quickInput by remember { mutableStateOf("") }
    var txType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var categoryGroup by remember { mutableStateOf("Ăn uống") }
    var categoryDetail by remember { mutableStateOf("Ăn sáng") }
    var isPlanned by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    var transferFromMain by remember { mutableStateOf(true) }
    var selectedSubWalletId by remember(nonMainWallets) {
        mutableStateOf(nonMainWallets.firstOrNull()?.id ?: AppDatabase.SPENDING_WALLET_ID)
    }

    val parsed = remember(quickInput) { parseQuickTransaction(quickInput) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) { Text(s.close) }
            Text(s.addTxTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(48.dp))
        }

        // Natural Language Quick Entry
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.quickNlpTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = quickInput,
                    onValueChange = { input ->
                        quickInput = input
                        parseQuickTransaction(input)?.let { p ->
                            txType = p.type
                            p.amount?.let { amountText = it.toString() }
                            categoryGroup = p.categoryGroup
                            if (p.categoryDetail.isNotBlank()) categoryDetail = p.categoryDetail
                            note = p.note
                        }
                    },
                    placeholder = { Text(s.quickNlpPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                parsed?.let { p ->
                    Text(
                        text = if (p.isUncertain) s.quickNlpUncertain
                        else "${s.quickNlpParsedPrefix}: ${p.type.name} • ${p.amount?.let { formatMoney(it, currency) } ?: "?"} • ${p.categoryGroup} → ${p.categoryDetail}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (p.isUncertain) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                TransactionType.EXPENSE to s.filterExpense,
                TransactionType.INCOME to s.filterIncome,
                TransactionType.TRANSFER to s.filterTransfer
            ).forEach { (type, label) ->
                FilterChip(
                    selected = txType == type,
                    onClick = { txType = type },
                    label = { Text(label) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter(Char::isDigit) },
            label = { Text("${s.amountVndLabel} (${currency.code}) *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        when (txType) {
            TransactionType.EXPENSE -> {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Ăn uống", "Di chuyển", "Nhà ở", "Mua sắm", "Giải trí", "Sức khỏe", "Giáo dục").forEach { g ->
                        FilterChip(
                            selected = categoryGroup == g,
                            onClick = { categoryGroup = g },
                            label = { Text(g) }
                        )
                    }
                }
                OutlinedTextField(
                    value = categoryDetail,
                    onValueChange = { categoryDetail = it },
                    label = { Text(s.categoryDetailLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = isPlanned,
                        onClick = { isPlanned = true },
                        label = { Text(s.plannedChip) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isPlanned,
                        onClick = { isPlanned = false },
                        label = { Text(s.unexpectedChip) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(s.expenseWalletHint, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            TransactionType.INCOME -> {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Lương", "Thưởng", "Freelance", "Thu nhập khác").forEach { inc ->
                        FilterChip(
                            selected = categoryDetail == inc,
                            onClick = { categoryDetail = inc },
                            label = { Text(inc) }
                        )
                    }
                }
                Text(s.incomeWalletHint, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            TransactionType.TRANSFER -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = transferFromMain,
                        onClick = { transferFromMain = true },
                        label = { Text(s.mainToSub) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !transferFromMain,
                        onClick = { transferFromMain = false },
                        label = { Text(s.subToMain) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(s.pickSubWalletLabel, style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    nonMainWallets.forEach { w ->
                        FilterChip(
                            selected = selectedSubWalletId == w.id,
                            onClick = { selectedSubWalletId = w.id },
                            label = { Text("${w.icon} ${w.name}") }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(s.noteLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val amt = amountText.toLongOrNull() ?: 0L
                when (txType) {
                    TransactionType.INCOME -> viewModel.recordIncome(amt, categoryDetail, note, onDismiss)
                    TransactionType.EXPENSE -> viewModel.recordExpense(
                        amount = amt,
                        walletId = AppDatabase.SPENDING_WALLET_ID,
                        group = categoryGroup,
                        detail = categoryDetail,
                        isPlanned = isPlanned,
                        note = note,
                        onSuccess = onDismiss
                    )
                    TransactionType.TRANSFER -> {
                        val fromId = if (transferFromMain) AppDatabase.MAIN_WALLET_ID else selectedSubWalletId
                        val toId = if (transferFromMain) selectedSubWalletId else AppDatabase.MAIN_WALLET_ID
                        viewModel.recordTransfer(amt, fromId, toId, note, onDismiss)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(s.saveTxBtn)
        }
    }
}
