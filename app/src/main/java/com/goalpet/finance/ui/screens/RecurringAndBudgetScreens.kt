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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.domain.formatMoney
import com.goalpet.finance.ui.components.VirtualPetAvatar
import com.goalpet.finance.ui.i18n.LocalAppCurrency
import com.goalpet.finance.ui.theme.LocalAppExtendedColors

data class RecurringItemUi(
    val id: String,
    val type: TransactionType,
    val amount: Long,
    val title: String,
    val subtitle: String,
    val dayOfMonth: Int,
    val isActive: Boolean
)

data class BudgetItemUi(
    val id: String,
    val categoryGroup: String,
    val monthlyLimit: Long,
    val spentThisMonth: Long
)

data class AwarenessOptionUi(
    val id: String,
    val title: String,
    val detail: String
)

data class AwarenessDialogUi(
    val expenseAmount: Long,
    val estimatedDelayDays: Int,
    val goalName: String,
    val petName: String,
    val petSpecies: PetSpecies,
    val options: List<AwarenessOptionUi>
)

@Composable
fun RecurringTransactionsScreen(
    items: List<RecurringItemUi>,
    isVi: Boolean,
    onBack: () -> Unit,
    onToggleActive: (id: String, active: Boolean) -> Unit,
    onRunNow: (id: String) -> Unit,
    onDelete: (id: String) -> Unit,
    onAddRecurring: (type: TransactionType, amount: Long, title: String, dayOfMonth: Int) -> Unit
) {
    val currency = LocalAppCurrency.current
    var showAddDialog by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<RecurringItemUi?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                TextButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(if (isVi) "← Quay lại" else "← Back")
                }
                Text(
                    text = if (isVi) "Giao dịch định kỳ" else "Recurring",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isVi) "+ Thêm" else "+ Add")
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            )
        ) {
            Text(
                text = if (isVi) {
                    "Lưu sẵn lương, tiền nhà hoặc hóa đơn hàng tháng để ghi nhận chỉ với 1 chạm."
                } else {
                    "Save monthly salary, rent, or bills so you can record them in a single tap."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(14.dp)
            )
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isVi) "Chưa có quy tắc định kỳ nào." else "No recurring rules yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isVi) "+ Tạo quy tắc đầu tiên" else "+ Create first rule")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    val amountPrefix = when (item.type) {
                        TransactionType.INCOME -> "+"
                        TransactionType.EXPENSE -> "-"
                        TransactionType.TRANSFER -> "⇄ "
                    }
                    val ext = LocalAppExtendedColors.current
                    val amountColor = when (item.type) {
                        TransactionType.INCOME -> MaterialTheme.colorScheme.primary
                        TransactionType.EXPENSE -> ext.expenseAccent
                        TransactionType.TRANSFER -> ext.transferAccent
                    }
                    val typeLabel = when (item.type) {
                        TransactionType.INCOME -> if (isVi) "Thu nhập" else "Income"
                        TransactionType.EXPENSE -> if (isVi) "Chi tiêu" else "Expense"
                        TransactionType.TRANSFER -> if (isVi) "Chuyển tiền" else "Transfer"
                    }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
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
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = typeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    ) {
                                        Text(
                                            text = if (isVi) "Ngày ${item.dayOfMonth}" else "Day ${item.dayOfMonth}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Switch(
                                    checked = item.isActive,
                                    onCheckedChange = { active -> onToggleActive(item.id, active) }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = "$amountPrefix${formatMoney(item.amount, currency)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = amountColor,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = { onRunNow(item.id) },
                                    enabled = item.isActive,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isVi) "Ghi nhận ngay" else "Run now")
                                }
                                OutlinedButton(
                                    onClick = { itemToDelete = item },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(if (isVi) "Xóa" else "Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddRecurringDialog(
            isVi = isVi,
            onDismiss = { showAddDialog = false },
            onConfirm = { type, amount, title, day ->
                onAddRecurring(type, amount, title, day)
                showAddDialog = false
            }
        )
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text(if (isVi) "Xóa quy tắc định kỳ?" else "Delete recurring rule?") },
            text = {
                Text(
                    if (isVi) {
                        "Xóa \"${target.title}\"? Các giao dịch đã ghi nhận trước đó sẽ không bị ảnh hưởng."
                    } else {
                        "Delete \"${target.title}\"? Previously recorded transactions will remain intact."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDelete(target.id)
                    itemToDelete = null
                }) {
                    Text(if (isVi) "Xóa" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text(if (isVi) "Hủy" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun AddRecurringDialog(
    isVi: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (type: TransactionType, amount: Long, title: String, dayOfMonth: Int) -> Unit
) {
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var dayText by remember { mutableStateOf("1") }

    val parsedAmount = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val parsedDay = (dayText.filter { it.isDigit() }.toIntOrNull() ?: 1).coerceIn(1, 28)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isVi) "Thêm giao dịch định kỳ" else "Add recurring rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = type == TransactionType.EXPENSE,
                        onClick = { type = TransactionType.EXPENSE },
                        label = { Text(if (isVi) "Chi tiêu" else "Expense") }
                    )
                    FilterChip(
                        selected = type == TransactionType.INCOME,
                        onClick = { type = TransactionType.INCOME },
                        label = { Text(if (isVi) "Thu nhập" else "Income") }
                    )
                    FilterChip(
                        selected = type == TransactionType.TRANSFER,
                        onClick = { type = TransactionType.TRANSFER },
                        label = { Text(if (isVi) "Chuyển tiền" else "Transfer") }
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isVi) "Tên (vd: Lương, Tiền nhà, Internet)" else "Title (e.g. Salary, Rent, Bills)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(if (isVi) "Số tiền" else "Amount") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dayText,
                    onValueChange = { dayText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text(if (isVi) "Ngày trong tháng (1 - 28)" else "Day of month (1 - 28)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(type, parsedAmount, title.trim(), parsedDay) },
                enabled = title.trim().isNotEmpty() && parsedAmount > 0L
            ) {
                Text(if (isVi) "Lưu" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isVi) "Hủy" else "Cancel")
            }
        }
    )
}

@Composable
fun OptionalBudgetsScreen(
    budgets: List<BudgetItemUi>,
    availableGroups: List<String>,
    isVi: Boolean,
    onBack: () -> Unit,
    onSaveBudget: (categoryGroup: String, monthlyLimit: Long) -> Unit,
    onDeleteBudget: (id: String) -> Unit
) {
    val currency = LocalAppCurrency.current
    var showEditor by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetItemUi?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                TextButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(if (isVi) "← Quay lại" else "← Back")
                }
                Text(
                    text = if (isVi) "Ngân sách mềm" else "Soft Budgets",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = {
                    editingBudget = null
                    showEditor = true
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isVi) "+ Thêm" else "+ Add")
            }
        }

        // Calm, non-judgmental intro banner
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            )
        ) {
            Text(
                text = if (isVi) {
                    "Ngân sách hoàn toàn tùy chọn — chỉ là mốc tham khảo nhẹ nhàng giúp bạn nhìn rõ nhịp chi tiêu trong tháng."
                } else {
                    "Budgets are completely optional — a gentle guide to help you notice your monthly spending rhythm."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(14.dp)
            )
        }

        if (budgets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isVi) "Chưa đặt mốc ngân sách nào." else "No soft budgets set yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = {
                            editingBudget = null
                            showEditor = true
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isVi) "+ Đặt mốc đầu tiên" else "+ Set first guide")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(budgets, key = { it.id }) { budget ->
                    val ratio = if (budget.monthlyLimit <= 0L) 0f
                    else (budget.spentThisMonth.toFloat() / budget.monthlyLimit.toFloat())
                    val clampedProgress = ratio.coerceIn(0f, 1f)
                    val percent = (ratio * 100f).toInt()
                    val isNearOrOver = ratio >= 0.8f
                    val isOver = ratio > 1.0f

                    // Calm theme-aware tones — never shaming red
                    val barColor = if (isNearOrOver) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    val trackColor = if (isNearOrOver) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
                    val badgeTextColor = if (isNearOrOver) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = budget.categoryGroup,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = trackColor
                                ) {
                                    Text(
                                        text = "$percent%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = badgeTextColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { clampedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = barColor,
                                trackColor = trackColor
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isVi) {
                                        "Đã chi ${formatMoney(budget.spentThisMonth, currency)} / ${formatMoney(budget.monthlyLimit, currency)}"
                                    } else {
                                        "Spent ${formatMoney(budget.spentThisMonth, currency)} / ${formatMoney(budget.monthlyLimit, currency)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = {
                                            editingBudget = budget
                                            showEditor = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(if (isVi) "Sửa" else "Edit")
                                    }
                                    TextButton(
                                        onClick = { onDeleteBudget(budget.id) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(if (isVi) "Xóa" else "Remove")
                                    }
                                }
                            }

                            if (isOver) {
                                Text(
                                    text = if (isVi) {
                                        "Đã vượt nhẹ mốc dự kiến — bạn có thể điều chỉnh lại cho phù hợp với tháng này nhé."
                                    } else {
                                        "Slightly above your guide — feel free to adjust it to fit this month."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        BudgetEditorDialog(
            initial = editingBudget,
            availableGroups = availableGroups,
            isVi = isVi,
            onDismiss = { showEditor = false },
            onConfirm = { group, limit ->
                onSaveBudget(group, limit)
                showEditor = false
            }
        )
    }
}

@Composable
private fun BudgetEditorDialog(
    initial: BudgetItemUi?,
    availableGroups: List<String>,
    isVi: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (categoryGroup: String, monthlyLimit: Long) -> Unit
) {
    var group by remember(initial) {
        mutableStateOf(initial?.categoryGroup ?: availableGroups.firstOrNull().orEmpty())
    }
    var limitText by remember(initial) {
        mutableStateOf(initial?.monthlyLimit?.takeIf { it > 0L }?.toString().orEmpty())
    }
    val parsedLimit = limitText.filter { it.isDigit() }.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) {
                    if (isVi) "Thêm ngân sách mềm" else "Add soft budget"
                } else {
                    if (isVi) "Chỉnh sửa ngân sách" else "Edit soft budget"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (initial == null && availableGroups.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableGroups.forEach { g ->
                            FilterChip(
                                selected = group == g,
                                onClick = { group = g },
                                label = { Text(g) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    enabled = initial == null,
                    label = { Text(if (isVi) "Nhóm chi tiêu" else "Category group") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(if (isVi) "Mốc dự kiến hàng tháng" else "Monthly guide amount") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(group.trim(), parsedLimit) },
                enabled = group.trim().isNotEmpty() && parsedLimit > 0L
            ) {
                Text(if (isVi) "Lưu" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isVi) "Hủy" else "Cancel")
            }
        }
    )
}

@Composable
fun ProactiveAwarenessDialog(
    data: AwarenessDialogUi,
    isVi: Boolean,
    onSelectOption: (optionId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val currency = LocalAppCurrency.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VirtualPetAvatar(
                    species = data.petSpecies,
                    stage = 2,
                    size = 72.dp,
                    interactive = true
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (isVi) "${data.petName} nhắn nhỏ" else "A gentle note from ${data.petName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = if (isVi) "Khoản phát sinh vừa ghi nhận" else "Unexpected expense logged",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isVi) {
                        "Khoản ${formatMoney(data.expenseAmount, currency)} có thể làm mục tiêu \"${data.goalName}\" chậm khoảng ${data.estimatedDelayDays} ngày. Không sao cả — mình chọn cách điều chỉnh nhẹ nhàng nhé:"
                    } else {
                        "This ${formatMoney(data.expenseAmount, currency)} expense may shift \"${data.goalName}\" by about ${data.estimatedDelayDays} days. Totally okay — pick a calm way forward:"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(2.dp))

                data.options.forEach { option ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectOption(option.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = option.detail,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isVi) "Để sau" else "Maybe later")
            }
        }
    )
}
