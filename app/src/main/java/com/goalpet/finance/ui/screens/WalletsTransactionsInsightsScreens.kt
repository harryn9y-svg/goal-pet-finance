package com.goalpet.finance.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import com.goalpet.finance.domain.formatVnd
import com.goalpet.finance.domain.parseQuickTransaction
import com.goalpet.finance.ui.FinanceViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val txDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun WalletsScreen(
    viewModel: FinanceViewModel,
    onGoalWalletClick: (String) -> Unit
) {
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
                Text("Hệ thống ví", style = MaterialTheme.typography.headlineMedium)
                OutlinedButton(onClick = { showCreateWallet = true }, shape = RoundedCornerShape(12.dp)) {
                    Text("+ Thêm ví")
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
                        text = "Tổng tài sản đã ghi nhận (gồm tất cả ví)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = formatVnd(totalAssets),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Dữ liệu tự khai báo cục bộ trên thiết bị • Không đồng bộ ngân hàng",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
        }

        mainWallet?.let { mw ->
            item { Text("Ví trung tâm (Hub)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item(key = mw.id) {
                WalletRowCard(
                    wallet = mw,
                    subtitle = "Nhận mọi thu nhập & điều phối ví nhỏ",
                    onClick = { selectedWallet = mw }
                )
            }
        }

        item { Text("Ví nhỏ & Ví tùy chỉnh", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(subWallets, key = { it.id }) { w ->
            WalletRowCard(
                wallet = w,
                subtitle = "Chỉ chuyển tiền qua lại với Ví chính",
                onClick = { selectedWallet = w }
            )
        }

        if (goalWallets.isNotEmpty()) {
            item { Text("Goal Wallets (${goalWallets.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(goalWallets, key = { it.id }) { gw ->
                val goal = goals.find { it.walletId == gw.id }
                WalletRowCard(
                    wallet = gw,
                    subtitle = "Ví riêng của mục tiêu • Đã tính trong Tổng tài sản",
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
            title = { Text("Tạo ví tùy chỉnh") },
            text = {
                OutlinedTextField(
                    value = newWalletName,
                    onValueChange = { newWalletName = it },
                    label = { Text("Tên ví (VD: Quỹ học tập)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createCustomWallet(newWalletName, "💼") {
                        newWalletName = ""
                        showCreateWallet = false
                    }
                }) { Text("Tạo ví") }
            },
            dismissButton = { TextButton(onClick = { showCreateWallet = false }) { Text("Hủy") } }
        )
    }

    selectedWallet?.let { w ->
        AlertDialog(
            onDismissRequest = { selectedWallet = null },
            title = { Text("${w.icon} ${w.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Số dư hiện tại: ${formatVnd(w.balance)}", style = MaterialTheme.typography.titleMedium)
                    Text("Loại ví: ${w.type.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (w.type != WalletType.MAIN && w.type != WalletType.SPENDING) {
                        Text(
                            "Ví đã có giao dịch chỉ được Lưu trữ (Archive), không xóa cứng để giữ nguyên lịch sử.",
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
                    }) { Text("Lưu trữ ví") }
                }
            },
            dismissButton = { TextButton(onClick = { selectedWallet = null }) { Text("Đóng") } }
        )
    }
}

@Composable
private fun WalletRowCard(wallet: WalletEntity, subtitle: String, onClick: () -> Unit) {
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
                text = formatVnd(wallet.balance),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (wallet.type == WalletType.GOAL) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun TransactionsScreen(viewModel: FinanceViewModel) {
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text("Lịch sử giao dịch", style = MaterialTheme.typography.headlineMedium) }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Tìm danh mục, ghi chú...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "Tất cả",
                    "EXPENSE" to "Chi tiêu",
                    "INCOME" to "Thu nhập",
                    "TRANSFER" to "Chuyển ví",
                    "UNEXPECTED" to "Ngoài dự kiến"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Tổng Thu", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("+${formatVnd(totalIncome)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Tổng Chi (trừ Transfer)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("-${formatVnd(totalExpense)}", style = MaterialTheme.typography.titleMedium, color = Color(0xFF3B5B76))
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = "Chưa có giao dịch nào khớp bộ lọc. Chạm nút (+) bên dưới để ghi nhận nhanh!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                TransactionRowItem(
                    tx = tx,
                    walletNames = walletNames,
                    onClick = { txToDelete = tx }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    txToDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            title = { Text("Xóa giao dịch này?") },
            text = {
                Text("Hệ thống sẽ tự động hoàn tác số dư ví liên quan (chặn xóa nếu làm âm số dư ví).")
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteTransaction(tx.id)
                    txToDelete = null
                }) { Text("Xóa giao dịch") }
            },
            dismissButton = { TextButton(onClick = { txToDelete = null }) { Text("Đóng") } }
        )
    }
}

@Composable
private fun TransactionRowItem(
    tx: TransactionEntity,
    walletNames: Map<String, String>,
    onClick: () -> Unit
) {
    val dateStr = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).toLocalDate().format(txDateFmt)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp)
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
                                "Ngoài dự kiến",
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
                TransactionType.INCOME -> "+${formatVnd(tx.amount)}"
                TransactionType.EXPENSE -> "-${formatVnd(tx.amount)}"
                TransactionType.TRANSFER -> "⇄ ${formatVnd(tx.amount)}"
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
    val transactions by viewModel.transactions.collectAsState()
    val goals by viewModel.goals.collectAsState()

    val totalIncome = remember(transactions) { transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount } }
    val totalExpense = remember(transactions) { transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount } }
    val unexpectedTotal = remember(transactions) {
        transactions.filter { it.type == TransactionType.EXPENSE && !it.isPlanned }.sumOf { it.amount }
    }
    val byGroup = remember(transactions) {
        transactions.filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryGroup.ifBlank { "Khác" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Phân tích & Dự báo", style = MaterialTheme.typography.headlineMedium) }

        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dòng tiền đã ghi nhận", style = MaterialTheme.typography.titleMedium)
                    val maxVal = maxOf(totalIncome, totalExpense, 1L).toFloat()
                    Text("Thu nhập: +${formatVnd(totalIncome)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    LinearProgressIndicator(
                        progress = { (totalIncome / maxVal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
                    )
                    Text("Chi tiêu: -${formatVnd(totalExpense)}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF3B5B76))
                    LinearProgressIndicator(
                        progress = { (totalExpense / maxVal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                        color = Color(0xFF3B5B76)
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Chi tiêu ngoài dự kiến (Unexpected)", style = MaterialTheme.typography.titleMedium)
                    Text(formatVnd(unexpectedTotal), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Khoản chi ngoài dự kiến không đồng nghĩa với chi tiêu xấu — được tách riêng để bạn dễ điều chỉnh kế hoạch nếu cần.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (byGroup.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Tỷ trọng chi tiêu theo nhóm", style = MaterialTheme.typography.titleMedium)
                        val expBase = maxOf(totalExpense, 1L).toFloat()
                        byGroup.forEach { (group, amt) ->
                            val ratio = (amt / expBase).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(group, style = MaterialTheme.typography.bodyMedium)
                                    Text("${formatVnd(amt)} (${(ratio * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tiến độ Savings Goals", style = MaterialTheme.typography.titleMedium)
                    val active = goals.filter { it.status == GoalStatus.ACTIVE }
                    if (active.isEmpty()) {
                        Text("Chưa có mục tiêu đang hoạt động.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        active.forEach { g ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${g.icon} ${g.name}", style = MaterialTheme.typography.bodyMedium)
                                Text("${g.displayProgressPercent}% • ${formatVnd(g.currentBalance)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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
            TextButton(onClick = onDismiss) { Text("Đóng") }
            Text("Thêm giao dịch nhanh", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(48.dp))
        }

        // Natural Language Quick Entry
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("✨ Nhập nhanh bằng ngôn ngữ tự nhiên", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
                    placeholder = { Text("VD: ăn sáng 35k, cà phê 45k, lương 18tr") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                parsed?.let { p ->
                    Text(
                        text = if (p.isUncertain) "Vui lòng kiểm tra lại số tiền / danh mục bên dưới trước khi lưu."
                        else "✓ Suy luận: ${p.type.name} • ${p.amount?.let(::formatVnd) ?: "?"} • ${p.categoryGroup} → ${p.categoryDetail}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (p.isUncertain) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Transaction Type Selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                TransactionType.EXPENSE to "Chi tiêu",
                TransactionType.INCOME to "Thu nhập",
                TransactionType.TRANSFER to "Chuyển ví"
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
            label = { Text("Số tiền (VNĐ) *") },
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
                    label = { Text("Chi tiết danh mục (VD: Ăn sáng, Xăng, Thuốc)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = isPlanned,
                        onClick = { isPlanned = true },
                        label = { Text("Đã dự tính (Planned)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isPlanned,
                        onClick = { isPlanned = false },
                        label = { Text("Ngoài dự kiến") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Mặc định trừ từ Ví Tiêu dùng (không ảnh hưởng Goal Wallets).", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Text("Tất cả thu nhập đều được ghi nhận vào Ví chính (Main Wallet).", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            TransactionType.TRANSFER -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = transferFromMain,
                        onClick = { transferFromMain = true },
                        label = { Text("Ví chính → Ví nhỏ") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !transferFromMain,
                        onClick = { transferFromMain = false },
                        label = { Text("Ví nhỏ → Ví chính") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Chọn ví nhỏ / Goal Wallet:", style = MaterialTheme.typography.labelMedium)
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
            label = { Text("Ghi chú") },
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
            Text("Lưu giao dịch")
        }
    }
}
