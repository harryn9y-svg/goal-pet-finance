package com.goalpet.finance.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.goalpet.finance.domain.calculateGoalForecast
import com.goalpet.finance.domain.calculateThreeMonthComparison
import com.goalpet.finance.domain.formatMoney
import com.goalpet.finance.domain.parseQuickTransaction
import com.goalpet.finance.domain.petStageForPercent
import com.goalpet.finance.ui.FinanceViewModel
import com.goalpet.finance.ui.components.AppIconType
import com.goalpet.finance.ui.components.ExpenseDonutChartSection
import com.goalpet.finance.ui.components.ThemeAdaptiveIcon
import com.goalpet.finance.ui.components.ThreeMonthComparisonCard
import com.goalpet.finance.ui.components.VirtualPetAvatar
import com.goalpet.finance.ui.i18n.AppLanguage
import com.goalpet.finance.ui.i18n.LocalAppCurrency
import com.goalpet.finance.ui.i18n.LocalAppStrings
import com.goalpet.finance.ui.theme.LocalAppExtendedColors
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val txDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun WalletsScreen(
    viewModel: FinanceViewModel,
    onGoalWalletClick: (String) -> Unit,
    onWalletClick: (String) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val language by viewModel.language.collectAsState()
    val isVi = language == AppLanguage.VI
    val wallets by viewModel.wallets.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val totalAssets by viewModel.totalAssets.collectAsState()

    val activeWallets = remember(wallets) { wallets.filter { !it.isArchived } }
    val archivedWallets = remember(wallets) { wallets.filter { it.isArchived && it.type != WalletType.GOAL } }
    val mainWallet = activeWallets.find { it.type == WalletType.MAIN }
    val subWallets = activeWallets.filter {
        it.type in listOf(WalletType.SPENDING, WalletType.SAVINGS, WalletType.INVESTMENT, WalletType.CUSTOM)
    }
    val goalWallets = activeWallets.filter { it.type == WalletType.GOAL }

    var showCreateWallet by remember { mutableStateOf(false) }
    var newWalletName by remember { mutableStateOf("") }
    var showArchivedDialog by remember { mutableStateOf(false) }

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
            val ext = LocalAppExtendedColors.current
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(ext.cardBorderWidth, ext.cardBorderColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd)))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = s.totalAssetsTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.heroOnContent.copy(alpha = 0.8f)
                    )
                    Text(
                        text = formatMoney(totalAssets, currency),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = ext.heroOnContent
                    )
                    Text(
                        text = s.localDataDisclaimer,
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.heroOnContent.copy(alpha = 0.7f)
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
                    onClick = { onWalletClick(mw.id) }
                )
            }
        }

        item { Text(s.subWalletsSection, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(subWallets, key = { it.id }) { w ->
            WalletRowCard(
                wallet = w,
                subtitle = s.subWalletSubtitle,
                onClick = { onWalletClick(w.id) }
            )
        }

        if (goalWallets.isNotEmpty()) {
            item { Text("${s.goalWalletsSection} (${goalWallets.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(goalWallets, key = { it.id }) { gw ->
                val goal = goals.find { it.walletId == gw.id }
                val petStage = goal?.let { maxOf(it.highestStageUnlocked, petStageForPercent(it.displayProgressPercent)) }
                WalletRowCard(
                    wallet = gw,
                    subtitle = s.goalWalletSubtitle,
                    petStage = petStage,
                    onClick = {
                        if (goal != null) onGoalWalletClick(goal.id) else onWalletClick(gw.id)
                    }
                )
            }
        }

        if (archivedWallets.isNotEmpty()) {
            item {
                TextButton(onClick = { showArchivedDialog = true }) {
                    Text(
                        if (isVi) "Xem ví đã lưu trữ (${archivedWallets.size})"
                        else "View archived wallets (${archivedWallets.size})"
                    )
                }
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

    if (showArchivedDialog) {
        ArchivedWalletsDialog(
            archivedWallets = archivedWallets,
            isVi = isVi,
            onUnarchive = { id -> viewModel.unarchiveWallet(id) },
            onDismiss = { showArchivedDialog = false }
        )
    }
}

@Composable
private fun WalletRowCard(
    wallet: WalletEntity,
    subtitle: String,
    petStage: Int? = null,
    onClick: () -> Unit
) {
    val currency = LocalAppCurrency.current
    val ext = LocalAppExtendedColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(ext.cardBorderWidth, ext.cardBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (petStage != null) {
                VirtualPetAvatar(stage = petStage, size = 38.dp)
            }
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
 * and a dedicated framed scrollable section grouped by date with Edit & Delete actions.
 */
@Composable
fun TransactionsScreen(
    viewModel: FinanceViewModel,
    onEditTransaction: (String) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val transactions by viewModel.transactions.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val walletNames = remember(wallets) { wallets.associate { it.id to it.name } }

    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var selectedTx by remember { mutableStateOf<TransactionEntity?>(null) }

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

    val groupedByDate = remember(filtered) {
        val zone = ZoneId.systemDefault()
        filtered.groupBy { tx ->
            Instant.ofEpochMilli(tx.timestamp).atZone(zone).toLocalDate().format(txDateFmt)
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
                    Text("-${formatMoney(totalExpense, currency)}", style = MaterialTheme.typography.titleMedium, color = LocalAppExtendedColors.current.expenseAccent)
                }
            }
        }

        // Framed Scrollable Transaction List Section (inner scroll only, grouped by date)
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
                        groupedByDate.forEach { (dateLabel, txsForDate) ->
                            item(key = "hdr_$dateLabel") {
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                            items(txsForDate, key = { it.id }) { tx ->
                                TransactionRowItem(
                                    tx = tx,
                                    walletNames = walletNames,
                                    onClick = { selectedTx = tx }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { selectedTx = null },
            title = { Text(if (s.isEnglish) "Transaction Actions" else "Thao tác giao dịch") },
            text = { Text(s.deleteTxMessage) },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val id = tx.id
                        selectedTx = null
                        onEditTransaction(id)
                    }) {
                        Text(if (s.isEnglish) "Edit" else "Sửa")
                    }
                    Button(onClick = {
                        viewModel.deleteTransaction(tx.id)
                        selectedTx = null
                    }) { Text(s.deleteTxConfirm) }
                }
            },
            dismissButton = { TextButton(onClick = { selectedTx = null }) { Text(s.close) } }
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
            val ext = LocalAppExtendedColors.current
            val amountStr = when (tx.type) {
                TransactionType.INCOME -> "+${formatMoney(tx.amount, currency)}"
                TransactionType.EXPENSE -> "-${formatMoney(tx.amount, currency)}"
                TransactionType.TRANSFER -> "⇄ ${formatMoney(tx.amount, currency)}"
            }
            val amountColor = when (tx.type) {
                TransactionType.INCOME -> MaterialTheme.colorScheme.primary
                TransactionType.EXPENSE -> ext.expenseAccent
                TransactionType.TRANSFER -> ext.transferAccent
            }
            Text(amountStr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = amountColor)
        }
    }
}

@Composable
fun InsightsScreen(
    viewModel: FinanceViewModel,
    onOpenBudgets: () -> Unit = {},
    onOpenRecurring: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val ext = LocalAppExtendedColors.current
    val language by viewModel.language.collectAsState()
    val isVi = language == AppLanguage.VI
    val transactions by viewModel.transactions.collectAsState()
    val goals by viewModel.goals.collectAsState()

    var currentMonthOnly by remember { mutableStateOf(true) }
    val currentMonth = remember { YearMonth.now() }

    val totalIncome = remember(transactions) { transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount } }
    val totalExpense = remember(transactions) { transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount } }
    val unexpectedTotal = remember(transactions) {
        transactions.filter { it.type == TransactionType.EXPENSE && !it.isPlanned }.sumOf { it.amount }
    }
    val categorySlices = remember(transactions, currentMonthOnly, currentMonth) {
        if (currentMonthOnly) {
            calculateCategorySlicesForMonth(transactions, currentMonth)
        } else {
            calculateCategorySlices(transactions)
        }
    }
    val threeMonthComparison = remember(transactions, currentMonth) {
        calculateThreeMonthComparison(transactions, currentMonth)
    }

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
                Text(s.insightsTitle, style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Phase-2 Quick Tools Strip (Optional Budgets + Recurring) with Theme-Adaptive Icons
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onOpenBudgets,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    ThemeAdaptiveIcon(type = AppIconType.BUDGET, selected = false, size = 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isVi) "Ngân sách mềm" else "Soft Budgets", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenRecurring,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    ThemeAdaptiveIcon(type = AppIconType.RECURRING, selected = false, size = 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isVi) "Định kỳ" else "Recurring", maxLines = 1)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(ext.cardBorderWidth, ext.cardBorderColor)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.cashflowTitle, style = MaterialTheme.typography.titleMedium)
                    val maxVal = maxOf(totalIncome, totalExpense, 1L).toFloat()
                    Text("${s.incomePrefix}: +${formatMoney(totalIncome, currency)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    LinearProgressIndicator(
                        progress = { (totalIncome / maxVal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
                    )
                    Text("${s.expensePrefix}: -${formatMoney(totalExpense, currency)}", style = MaterialTheme.typography.labelMedium, color = ext.expenseAccent)
                    LinearProgressIndicator(
                        progress = { (totalExpense / maxVal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                        color = ext.expenseAccent
                    )
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                selected = currentMonthOnly,
                                onClick = { currentMonthOnly = true },
                                label = { Text(if (isVi) "Tháng này" else "This month") }
                            )
                            FilterChip(
                                selected = !currentMonthOnly,
                                onClick = { currentMonthOnly = false },
                                label = { Text(if (isVi) "Tất cả" else "All") }
                            )
                        }
                    }
                    ExpenseDonutChartSection(
                        slices = categorySlices,
                        totalAmount = categorySlices.sumOf { it.amount },
                        currency = currency,
                        isVietnamese = isVi
                    )
                }
            }
        }

        item {
            ThreeMonthComparisonCard(
                comparison = threeMonthComparison,
                currency = currency,
                isVietnamese = isVi
            )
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

        // Goal Progress & Completion Forecast
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.goalsProgressTitle, style = MaterialTheme.typography.titleMedium)
                    val active = goals.filter { it.status == GoalStatus.ACTIVE }
                    if (active.isEmpty()) {
                        Text(s.noActiveGoals, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        active.forEach { g ->
                            val forecast = remember(g, transactions) { calculateGoalForecast(g, transactions) }
                            val forecastLabel = forecast.projectedCompletionEpochDay?.let { epoch ->
                                val d = LocalDate.ofEpochDay(epoch).format(txDateFmt)
                                if (isVi) "Dự kiến: $d" else "Est.: $d"
                            } ?: if (isVi) "Chưa đủ dữ liệu nạp" else "No pace data yet"
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${g.icon} ${g.name}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("${g.displayProgressPercent}% • ${formatMoney(g.currentBalance, currency)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(forecastLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    editTxId: String? = null,
    autoStartVoice: Boolean = false,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val wallets by viewModel.wallets.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val dbCategories by viewModel.categories.collectAsState()

    val existingTx = remember(editTxId, transactions) { editTxId?.let { id -> transactions.find { it.id == id } } }
    val isEditMode = existingTx != null

    val activeWallets = remember(wallets) { wallets.filter { !it.isArchived } }
    val expenseWallets = remember(activeWallets) { activeWallets.filter { it.type != WalletType.GOAL } }
    val nonMainWallets = remember(activeWallets) { activeWallets.filter { it.id != AppDatabase.MAIN_WALLET_ID } }

    val expenseGroups = remember(dbCategories) {
        val base = dbCategories.filter { !it.isIncome }.map { it.groupName }.distinct()
            .ifEmpty { listOf("Ăn uống", "Di chuyển", "Nhà ở", "Mua sắm", "Giải trí", "Sức khỏe", "Giáo dục") }
        if ("Khác" in base) base else base + "Khác"
    }
    val incomeDetails = remember(dbCategories) {
        dbCategories.filter { it.isIncome }.map { it.detailName }.distinct()
            .ifEmpty { listOf("Lương", "Thưởng", "Freelance", "Thu nhập khác") }
    }

    var quickInput by remember { mutableStateOf("") }
    var txType by remember { mutableStateOf(existingTx?.type ?: TransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf(existingTx?.amount?.toString() ?: "") }
    var selectedExpenseWalletId by remember { mutableStateOf(existingTx?.walletId ?: AppDatabase.SPENDING_WALLET_ID) }
    var categoryGroup by remember { mutableStateOf(existingTx?.categoryGroup?.ifBlank { expenseGroups.first() } ?: expenseGroups.first()) }
    var categoryDetail by remember { mutableStateOf(existingTx?.categoryDetail ?: "Ăn sáng") }
    var isPlanned by remember { mutableStateOf(existingTx?.isPlanned ?: true) }
    var note by remember { mutableStateOf(existingTx?.note ?: "") }
    var selectedDaysAgo by remember(editTxId) { mutableStateOf<Int?>(if (isEditMode) null else 0) }
    var transferFromMain by remember { mutableStateOf(existingTx?.fromWalletId == null || existingTx.fromWalletId == AppDatabase.MAIN_WALLET_ID) }
    var selectedSubWalletId by remember(editTxId) {
        val initialSub = when {
            existingTx == null -> nonMainWallets.firstOrNull()?.id ?: AppDatabase.SPENDING_WALLET_ID
            existingTx.fromWalletId == AppDatabase.MAIN_WALLET_ID -> existingTx.toWalletId ?: AppDatabase.SPENDING_WALLET_ID
            else -> existingTx.fromWalletId ?: AppDatabase.SPENDING_WALLET_ID
        }
        mutableStateOf(initialSub)
    }

    LaunchedEffect(existingTx?.id) {
        existingTx?.let { tx ->
            txType = tx.type
            amountText = tx.amount.toString()
            if (tx.walletId != null) selectedExpenseWalletId = tx.walletId
            if (tx.categoryGroup.isNotBlank()) categoryGroup = tx.categoryGroup
            if (tx.categoryDetail.isNotBlank()) categoryDetail = tx.categoryDetail
            isPlanned = tx.isPlanned
            note = tx.note
            transferFromMain = tx.fromWalletId == AppDatabase.MAIN_WALLET_ID
            val sub = if (transferFromMain) tx.toWalletId else tx.fromWalletId
            if (sub != null) selectedSubWalletId = sub
        }
    }

    val parsedList = remember(quickInput, activeWallets, dbCategories) {
        com.goalpet.finance.domain.parseQuickTransactionList(quickInput, activeWallets, dbCategories)
    }
    val parsed = parsedList.firstOrNull()
    val isBatchMode = parsedList.size >= 2
    var deselectedIndices by remember(quickInput) { mutableStateOf(emptySet<Int>()) }
    var unplannedOverrideIndices by remember(quickInput) { mutableStateOf(emptyMap<Int, Boolean>()) }
    var appendNextVoice by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current
    var voiceError by remember { mutableStateOf<String?>(null) }
    val canResolveSpeech = remember(context) {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).resolveActivity(context.packageManager) != null
    }

    fun applyQuickInput(input: String) {
        quickInput = input
        voiceError = null
        val list = com.goalpet.finance.domain.parseQuickTransactionList(input, activeWallets, dbCategories)
        if (list.size == 1) {
            val p = list.first()
            txType = p.type
            p.amount?.let { amountText = it.toString() }
            if (p.type == TransactionType.TRANSFER) {
                transferFromMain = (p.fromWalletId == null || p.fromWalletId == AppDatabase.MAIN_WALLET_ID)
                val subId = if (transferFromMain) p.toWalletId else p.fromWalletId
                if (subId != null && nonMainWallets.any { it.id == subId }) {
                    selectedSubWalletId = subId
                }
            } else {
                categoryGroup = p.categoryGroup
                categoryDetail = p.categoryDetail
                isPlanned = p.isPlanned
            }
            note = p.note
        }
    }

    fun findMainActivity(ctx: android.content.Context): com.goalpet.finance.MainActivity? {
        var current: android.content.Context? = ctx
        while (current is android.content.ContextWrapper) {
            if (current is com.goalpet.finance.MainActivity) return current
            current = current.baseContext
        }
        return current as? com.goalpet.finance.MainActivity
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        findMainActivity(context)?.suppressNextAutoLock = false
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                val combined = if (appendNextVoice && quickInput.isNotBlank()) {
                    "${quickInput.trim()}, $spoken"
                } else {
                    spoken
                }
                appendNextVoice = false
                applyQuickInput(combined)
            }
        } else {
            appendNextVoice = false
        }
    }

    fun launchSpeech(append: Boolean) {
        voiceError = null
        appendNextVoice = append
        val langTag = if (s.isEnglish) "en-US" else "vi-VN"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 900L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 700L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1000L)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (s.isEnglish) "Say 1 item or a list: \"coffee 5, lunch 12, gas 40\""
                else "Đọc 1 món hoặc cả list: \"ăn sáng 35 nghìn, cà phê 45 nghìn, xăng 80 nghìn\""
            )
        }
        val mainActivity = findMainActivity(context)
        try {
            if (!canResolveSpeech) {
                appendNextVoice = false
                voiceError = if (s.isEnglish) {
                    "Speech recognition app (Google / Speech Services) is not installed on this device."
                } else {
                    "Thiết bị chưa cài đặt hoặc chưa bật dịch vụ nhận diện giọng nói (Google)."
                }
                return
            }
            mainActivity?.suppressNextAutoLock = true
            voiceLauncher.launch(intent)
        } catch (e: Throwable) {
            mainActivity?.suppressNextAutoLock = false
            appendNextVoice = false
            voiceError = if (s.isEnglish) {
                "Unable to start voice input (${e.javaClass.simpleName}). You can type directly above."
            } else {
                "Không thể mở micro nhận diện giọng nói (${e.javaClass.simpleName}). Bạn có thể gõ trực tiếp ở ô trên."
            }
        }
    }

    var didAutoStartVoice by remember(autoStartVoice) { mutableStateOf(false) }
    LaunchedEffect(autoStartVoice) {
        if (autoStartVoice && !isEditMode && !didAutoStartVoice) {
            didAutoStartVoice = true
            kotlinx.coroutines.delay(50)
            launchSpeech(append = false)
        }
    }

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
            Text(
                text = if (isEditMode) (if (s.isEnglish) "Edit Transaction" else "Sửa giao dịch") else s.addTxTitle,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.width(48.dp))
        }

        // Natural Language Quick Entry + Single / Batch Voice Input (shown when creating new)
        if (!isEditMode) {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.quickNlpTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (s.isEnglish) "Speak 1 item or a list" else "Đọc 1 món hoặc cả list",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = quickInput,
                            onValueChange = { applyQuickInput(it) },
                            placeholder = { Text(s.quickNlpPlaceholder) },
                            maxLines = 3,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = { launchSpeech(append = false) },
                            modifier = Modifier.size(52.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ThemeAdaptiveIcon(
                                    type = AppIconType.MIC,
                                    selected = true,
                                    size = 24.dp,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    voiceError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (isBatchMode) {
                        val effectiveList = parsedList.mapIndexed { idx, item ->
                            val planned = unplannedOverrideIndices[idx] ?: item.isPlanned
                            if (planned == item.isPlanned) item else item.copy(isPlanned = planned)
                        }
                        val selectedItems = effectiveList.filterIndexed { idx, item ->
                            idx !in deselectedIndices && (item.amount ?: 0L) > 0L
                        }
                        val ext = LocalAppExtendedColors.current
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (s.isEnglish) "Detected list (${parsedList.size} items)"
                                else "Đã tách danh sách (${parsedList.size} giao dịch)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = { launchSpeech(append = true) }) {
                                Text(if (s.isEnglish) "+ Speak more" else "+ Đọc thêm")
                            }
                        }
                        effectiveList.forEachIndexed { idx, item ->
                            val checked = idx !in deselectedIndices
                            val isInc = item.type == TransactionType.INCOME
                            val isTrf = item.type == TransactionType.TRANSFER
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        deselectedIndices = if (checked) deselectedIndices + idx else deselectedIndices - idx
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    androidx.compose.material3.Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            deselectedIndices = if (isChecked) deselectedIndices - idx else deselectedIndices + idx
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.categoryDetail.ifBlank { item.note },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.categoryGroup} • ${item.note}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val prefix = when {
                                            isInc -> "+"
                                            isTrf -> "⇄"
                                            else -> "-"
                                        }
                                        Text(
                                            text = item.amount?.let { "$prefix${formatMoney(it, currency)}" } ?: "?",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isInc -> MaterialTheme.colorScheme.primary
                                                isTrf -> MaterialTheme.colorScheme.secondary
                                                else -> ext.expenseAccent
                                            }
                                        )
                                        if (item.type == TransactionType.EXPENSE) {
                                            Surface(
                                                onClick = {
                                                    unplannedOverrideIndices = unplannedOverrideIndices + (idx to !item.isPlanned)
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (item.isPlanned) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                } else {
                                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                                                }
                                            ) {
                                                Text(
                                                    text = if (item.isPlanned) {
                                                        if (s.isEnglish) "Planned" else "Dự tính"
                                                    } else {
                                                        if (s.isEnglish) "Unexpected" else "Phát sinh"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (item.isPlanned) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onErrorContainer
                                                    },
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = {
                                val chosenTimestamp = if (selectedDaysAgo == null || selectedDaysAgo == 0) {
                                    System.currentTimeMillis()
                                } else {
                                    LocalDate.now().minusDays(selectedDaysAgo!!.toLong())
                                        .atTime(12, 0)
                                        .atZone(ZoneId.systemDefault())
                                        .toInstant()
                                        .toEpochMilli()
                                }
                                viewModel.recordBatchTransactions(
                                    items = selectedItems,
                                    expenseWalletId = selectedExpenseWalletId,
                                    timestamp = chosenTimestamp,
                                    onSuccess = onDismiss
                                )
                            },
                            enabled = selectedItems.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            val totalSelected = selectedItems.sumOf { it.amount ?: 0L }
                            Text(
                                if (s.isEnglish) "Save all (${selectedItems.size}) • ${formatMoney(totalSelected, currency)}"
                                else "Lưu tất cả (${selectedItems.size}) • ${formatMoney(totalSelected, currency)}"
                            )
                        }
                    } else {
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
            }
        }

        if (!isEditMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    TransactionType.EXPENSE to s.filterExpense,
                    TransactionType.INCOME to s.filterIncome,
                    TransactionType.TRANSFER to s.filterTransfer
                ).forEach { (type, label) ->
                    FilterChip(
                        selected = txType == type,
                        onClick = {
                            txType = type
                            if (type == TransactionType.INCOME && categoryDetail !in incomeDetails) {
                                categoryDetail = incomeDetails.first()
                            } else if (type == TransactionType.EXPENSE && categoryDetail in incomeDetails) {
                                categoryDetail = dbCategories.firstOrNull { !it.isIncome && it.groupName == categoryGroup }?.detailName ?: "Ăn sáng"
                            }
                        },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter(Char::isDigit) },
            label = { Text("${s.amountVndLabel} (${currency.code}) *") },
            supportingText = {
                val parsedAmt = amountText.toLongOrNull() ?: 0L
                if (parsedAmt > 0L) {
                    Text(
                        text = formatMoney(parsedAmt, currency),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Quick Amount Chips (+50k, +100k, +200k, +500k)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(50_000L to "+50k", 100_000L to "+100k", 200_000L to "+200k", 500_000L to "+500k").forEach { (delta, label) ->
                FilterChip(
                    selected = false,
                    onClick = {
                        val current = amountText.toLongOrNull() ?: 0L
                        amountText = (current + delta).toString()
                    },
                    label = { Text(label) }
                )
            }
        }

        // Date Selector Chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                0 to (if (s.isEnglish) "Today" else "Hôm nay"),
                1 to (if (s.isEnglish) "Yesterday" else "Hôm qua"),
                2 to (if (s.isEnglish) "2 days ago" else "2 ngày trước"),
                7 to (if (s.isEnglish) "1 week ago" else "1 tuần trước")
            ).forEach { (d, label) ->
                FilterChip(
                    selected = selectedDaysAgo == d,
                    onClick = { selectedDaysAgo = d },
                    label = { Text(label) }
                )
            }
        }

        when (txType) {
            TransactionType.EXPENSE -> {
                Text(if (s.isEnglish) "Wallet:" else "Ví chi tiêu:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    expenseWallets.forEach { w ->
                        FilterChip(
                            selected = selectedExpenseWalletId == w.id,
                            onClick = { selectedExpenseWalletId = w.id },
                            label = { Text("${w.icon} ${w.name}") }
                        )
                    }
                }
                Text(
                    text = if (s.isEnglish) "Category (Level 1)" else "Danh mục cấp 1 (Nhóm chi tiêu):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    expenseGroups.forEach { g ->
                        FilterChip(
                            selected = categoryGroup == g,
                            onClick = {
                                categoryGroup = g
                                val firstDetail = dbCategories.firstOrNull { !it.isIncome && it.groupName == g }?.detailName
                                if (firstDetail != null) categoryDetail = firstDetail
                            },
                            label = { Text(g) }
                        )
                    }
                }
                val level2Details = remember(dbCategories, categoryGroup) {
                    dbCategories
                        .filter { !it.isIncome && it.groupName == categoryGroup }
                        .map { it.detailName }
                        .distinct()
                }
                if (level2Details.isNotEmpty()) {
                    Text(
                        text = if (s.isEnglish) "Sub-category (Level 2)" else "Danh mục cấp 2 (Chi tiết):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        level2Details.forEach { det ->
                            FilterChip(
                                selected = categoryDetail.equals(det, ignoreCase = true),
                                onClick = { categoryDetail = det },
                                label = { Text(det) }
                            )
                        }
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
                    incomeDetails.forEach { inc ->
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
                val chosenTimestamp = when (val d = selectedDaysAgo) {
                    null -> existingTx?.timestamp ?: System.currentTimeMillis()
                    0 -> System.currentTimeMillis()
                    else -> LocalDate.now().minusDays(d.toLong())
                        .atTime(12, 0)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                }

                if (existingTx != null) {
                    val fromId = if (txType == TransactionType.TRANSFER) {
                        if (transferFromMain) AppDatabase.MAIN_WALLET_ID else selectedSubWalletId
                    } else null
                    val toId = if (txType == TransactionType.TRANSFER) {
                        if (transferFromMain) selectedSubWalletId else AppDatabase.MAIN_WALLET_ID
                    } else null
                    val wId = when (txType) {
                        TransactionType.INCOME -> AppDatabase.MAIN_WALLET_ID
                        TransactionType.EXPENSE -> selectedExpenseWalletId
                        TransactionType.TRANSFER -> null
                    }
                    viewModel.updateTransaction(
                        txId = existingTx.id,
                        newAmount = amt,
                        newWalletId = wId,
                        newFromWalletId = fromId,
                        newToWalletId = toId,
                        newGroup = if (txType == TransactionType.INCOME) "Thu nhập" else categoryGroup,
                        newDetail = categoryDetail,
                        newIsPlanned = isPlanned,
                        newNote = note,
                        newTimestamp = chosenTimestamp,
                        onSuccess = onDismiss
                    )
                } else {
                    when (txType) {
                        TransactionType.INCOME -> viewModel.recordIncome(amt, categoryDetail, note, chosenTimestamp, onDismiss)
                        TransactionType.EXPENSE -> viewModel.recordExpense(
                            amount = amt,
                            walletId = selectedExpenseWalletId,
                            group = categoryGroup,
                            detail = categoryDetail,
                            isPlanned = isPlanned,
                            note = note,
                            timestamp = chosenTimestamp,
                            onSuccess = onDismiss
                        )
                        TransactionType.TRANSFER -> {
                            val fromId = if (transferFromMain) AppDatabase.MAIN_WALLET_ID else selectedSubWalletId
                            val toId = if (transferFromMain) selectedSubWalletId else AppDatabase.MAIN_WALLET_ID
                            viewModel.recordTransfer(amt, fromId, toId, note, chosenTimestamp, onDismiss)
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(if (isEditMode) (if (s.isEnglish) "Save Changes" else "Lưu thay đổi") else s.saveTxBtn)
        }
    }
}
