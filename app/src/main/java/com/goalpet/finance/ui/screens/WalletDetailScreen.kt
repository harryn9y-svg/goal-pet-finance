package com.goalpet.finance.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.data.local.WalletEntity
import com.goalpet.finance.data.local.WalletType
import com.goalpet.finance.domain.formatMoney
import com.goalpet.finance.ui.i18n.LocalAppCurrency
import com.goalpet.finance.ui.theme.LocalAppExtendedColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val walletTxDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun WalletDetailScreen(
    wallet: WalletEntity,
    transactions: List<TransactionEntity>,
    walletNames: Map<String, String>,
    isVi: Boolean,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onArchiveToggle: () -> Unit,
    onQuickTransfer: () -> Unit,
    onQuickAddExpenseOrIncome: () -> Unit
) {
    val currency = LocalAppCurrency.current
    val isCoreWallet = wallet.type == WalletType.MAIN || wallet.type == WalletType.SPENDING

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(wallet.name) { mutableStateOf(wallet.name) }
    var showArchiveConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = onBack,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isVi) "← Quay lại" else "← Back",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = "${wallet.icon} ${wallet.name}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Balance & wallet metadata card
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.heroOnContent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = walletTypeLabel(wallet.type, isVi),
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.heroOnContent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (wallet.isArchived) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ext.heroOnContent.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = if (isVi) "Đã lưu trữ" else "Archived",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.heroOnContent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            renameDraft = wallet.name
                            showRenameDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isVi) "✎ Đổi tên" else "✎ Rename",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.heroOnContent
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isVi) "Số dư hiện tại" else "Current balance",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.heroOnContent.copy(alpha = 0.72f)
                    )
                    Text(
                        text = formatMoney(wallet.balance, currency),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = ext.heroOnContent
                    )
                }

                // Hub-and-Spoke quick action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (wallet.type) {
                        WalletType.MAIN -> {
                            Button(
                                onClick = onQuickAddExpenseOrIncome,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !wallet.isArchived
                            ) {
                                Text(if (isVi) "+ Thu nhập" else "+ Income")
                            }
                            FilledTonalButton(
                                onClick = onQuickTransfer,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !wallet.isArchived
                            ) {
                                Text(if (isVi) "⇄ Chuyển tiền" else "⇄ Transfer")
                            }
                        }
                        WalletType.SPENDING -> {
                            Button(
                                onClick = onQuickAddExpenseOrIncome,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !wallet.isArchived
                            ) {
                                Text(if (isVi) "- Chi tiêu" else "- Expense")
                            }
                            FilledTonalButton(
                                onClick = onQuickTransfer,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !wallet.isArchived
                            ) {
                                Text(if (isVi) "⇄ Chuyển tiền" else "⇄ Transfer")
                            }
                        }
                        else -> {
                            FilledTonalButton(
                                onClick = onQuickTransfer,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !wallet.isArchived
                            ) {
                                Text(if (isVi) "⇄ Chuyển tiền với Ví Chính" else "⇄ Transfer with Main")
                            }
                        }
                    }
                }
            }
        }

        // Management row: Archive / Unarchive
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isCoreWallet) {
                    if (isVi) "Ví cốt lõi luôn hoạt động" else "Core wallet stays active"
                } else if (wallet.isArchived) {
                    if (isVi) "Ví đang được lưu trữ (vẫn giữ lịch sử)" else "Archived wallet (history preserved)"
                } else {
                    if (isVi) "Lưu trữ để ẩn khỏi danh sách ví chính" else "Archive to hide from active wallets"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    if (wallet.isArchived) {
                        onArchiveToggle()
                    } else {
                        showArchiveConfirm = true
                    }
                },
                enabled = !isCoreWallet,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (wallet.isArchived) {
                        if (isVi) "Khôi phục" else "Unarchive"
                    } else {
                        if (isVi) "Lưu trữ" else "Archive"
                    }
                )
            }
        }

        // Framed Scrollable Transactions Section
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
                        text = if (isVi) "Giao dịch của ví" else "Wallet transactions",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${transactions.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                if (transactions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isVi) "Chưa có giao dịch nào trong ví này." else "No transactions in this wallet yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(transactions, key = { it.id }) { tx ->
                            WalletTransactionRow(
                                walletId = wallet.id,
                                tx = tx,
                                walletNames = walletNames,
                                isVi = isVi
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(if (isVi) "Đổi tên ví" else "Rename wallet") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text(if (isVi) "Tên ví mới" else "New wallet name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onRename(trimmed)
                            showRenameDialog = false
                        }
                    },
                    enabled = renameDraft.trim().isNotEmpty()
                ) {
                    Text(if (isVi) "Lưu" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(if (isVi) "Hủy" else "Cancel")
                }
            }
        )
    }

    if (showArchiveConfirm) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text(if (isVi) "Lưu trữ ví này?" else "Archive this wallet?") },
            text = {
                Text(
                    if (isVi) {
                        "Ví sẽ được ẩn khỏi danh sách chính nhưng toàn bộ lịch sử giao dịch vẫn được giữ nguyên. Bạn có thể khôi phục bất cứ lúc nào."
                    } else {
                        "This wallet will be hidden from your active list while preserving all transaction history. You can unarchive it anytime."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    showArchiveConfirm = false
                    onArchiveToggle()
                }) {
                    Text(if (isVi) "Lưu trữ" else "Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text(if (isVi) "Hủy" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun WalletTransactionRow(
    walletId: String,
    tx: TransactionEntity,
    walletNames: Map<String, String>,
    isVi: Boolean
) {
    val currency = LocalAppCurrency.current
    val dateStr = Instant.ofEpochMilli(tx.timestamp)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(walletTxDateFmt)

    val isIncomingTransfer = tx.type == TransactionType.TRANSFER && tx.toWalletId == walletId
    val title = when (tx.type) {
        TransactionType.TRANSFER -> {
            val fromName = walletNames[tx.fromWalletId] ?: ""
            val toName = walletNames[tx.toWalletId] ?: ""
            "⇄ $fromName → $toName"
        }
        else -> tx.categoryDetail.ifBlank { tx.categoryGroup }
    }

    val amountStr = when (tx.type) {
        TransactionType.INCOME -> "+${formatMoney(tx.amount, currency)}"
        TransactionType.EXPENSE -> "-${formatMoney(tx.amount, currency)}"
        TransactionType.TRANSFER -> if (isIncomingTransfer) {
            "+${formatMoney(tx.amount, currency)}"
        } else {
            "-${formatMoney(tx.amount, currency)}"
        }
    }

    val ext = LocalAppExtendedColors.current
    val amountColor = when (tx.type) {
        TransactionType.INCOME -> MaterialTheme.colorScheme.primary
        TransactionType.EXPENSE -> ext.expenseAccent
        TransactionType.TRANSFER -> if (isIncomingTransfer) MaterialTheme.colorScheme.primary else ext.transferAccent
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (tx.type == TransactionType.EXPENSE && !tx.isPlanned) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = if (isVi) "Phát sinh" else "Unexpected",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                val subtitle = buildString {
                    append(dateStr)
                    if (tx.type != TransactionType.TRANSFER && tx.categoryGroup.isNotBlank()) {
                        append(" • ")
                        append(tx.categoryGroup)
                    }
                    if (tx.note.isNotBlank()) {
                        append(" • ")
                        append(tx.note)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = amountStr,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
fun ArchivedWalletsDialog(
    archivedWallets: List<WalletEntity>,
    isVi: Boolean,
    onUnarchive: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val currency = LocalAppCurrency.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isVi) "Ví đã lưu trữ" else "Archived wallets")
        },
        text = {
            if (archivedWallets.isEmpty()) {
                Text(
                    text = if (isVi) "Không có ví nào đang được lưu trữ." else "No archived wallets.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(archivedWallets, key = { it.id }) { wallet ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${wallet.icon} ${wallet.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${walletTypeLabel(wallet.type, isVi)} • ${formatMoney(wallet.balance, currency)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onUnarchive(wallet.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(if (isVi) "Khôi phục" else "Restore")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isVi) "Đóng" else "Close")
            }
        }
    )
}

private fun walletTypeLabel(type: WalletType, isVi: Boolean): String = when (type) {
    WalletType.MAIN -> if (isVi) "Ví Chính (Hub)" else "Main Hub"
    WalletType.SPENDING -> if (isVi) "Ví Chi tiêu" else "Spending"
    WalletType.SAVINGS -> if (isVi) "Ví Tiết kiệm" else "Savings"
    WalletType.INVESTMENT -> if (isVi) "Ví Đầu tư" else "Investment"
    WalletType.CUSTOM -> if (isVi) "Ví Tùy chỉnh" else "Custom"
    WalletType.GOAL -> if (isVi) "Ví Mục tiêu" else "Goal Wallet"
}
