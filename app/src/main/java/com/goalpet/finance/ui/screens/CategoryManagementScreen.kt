package com.goalpet.finance.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goalpet.finance.data.local.CategoryEntity

@Composable
fun CategoryManagementScreen(
    categories: List<CategoryEntity>,
    isVi: Boolean,
    onBack: () -> Unit,
    onAddCategory: (group: String, detail: String, isIncome: Boolean) -> Unit,
    onUpdateCategory: (id: String, group: String, detail: String) -> Unit,
    onDeleteCategory: (id: String) -> Unit,
    onToggleHide: (id: String, hidden: Boolean) -> Unit
) {
    var selectedIsIncome by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val expenseGroups = remember(categories) {
        categories
            .filter { !it.isIncome }
            .sortedWith(compareBy<CategoryEntity> { it.sortOrder }.thenBy { it.groupName }.thenBy { it.detailName })
            .groupBy { it.groupName.ifBlank { if (isVi) "Khác" else "Other" } }
            .toList()
    }

    val incomeCategories = remember(categories) {
        categories
            .filter { it.isIncome }
            .sortedWith(compareBy<CategoryEntity> { it.sortOrder }.thenBy { it.detailName })
    }

    val existingExpenseGroupNames = remember(expenseGroups) { expenseGroups.map { it.first } }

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
                    text = if (isVi) "Danh mục" else "Categories",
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

        // 2-tab switch: Expense vs Income
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CategoryTabPill(
                    label = if (isVi) "Chi tiêu" else "Expense",
                    selected = !selectedIsIncome,
                    onClick = { selectedIsIncome = false },
                    modifier = Modifier.weight(1f)
                )
                CategoryTabPill(
                    label = if (isVi) "Thu nhập" else "Income",
                    selected = selectedIsIncome,
                    onClick = { selectedIsIncome = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text(
            text = if (isVi) {
                "Bật/tắt để hiển thị, hoặc Sửa / Xóa danh mục (giao dịch cũ vẫn được giữ nguyên)."
            } else {
                "Toggle visibility, or Edit / Delete categories (past transactions remain intact)."
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!selectedIsIncome) {
            if (expenseGroups.isEmpty()) {
                EmptyCategoryState(
                    message = if (isVi) "Chưa có danh mục chi tiêu nào." else "No expense categories yet.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(expenseGroups, key = { it.first }) { (groupName, itemsInGroup) ->
                        val visibleCount = itemsInGroup.count { !it.isHidden }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = groupName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "$visibleCount/${itemsInGroup.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                                itemsInGroup.forEachIndexed { idx, cat ->
                                    CategoryToggleRow(
                                        title = cat.detailName.ifBlank { cat.groupName },
                                        subtitle = null,
                                        isHidden = cat.isHidden,
                                        isVi = isVi,
                                        onEdit = { editingCategory = cat },
                                        onDelete = { deletingCategory = cat },
                                        onToggleHide = { hidden -> onToggleHide(cat.id, hidden) }
                                    )
                                    if (idx < itemsInGroup.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (incomeCategories.isEmpty()) {
                EmptyCategoryState(
                    message = if (isVi) "Chưa có danh mục thu nhập nào." else "No income categories yet.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(incomeCategories, key = { it.id }) { cat ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            CategoryToggleRow(
                                title = cat.detailName.ifBlank { cat.groupName },
                                subtitle = cat.groupName.takeIf { it.isNotBlank() && it != cat.detailName },
                                isHidden = cat.isHidden,
                                isVi = isVi,
                                onEdit = { editingCategory = cat },
                                onDelete = { deletingCategory = cat },
                                onToggleHide = { hidden -> onToggleHide(cat.id, hidden) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCategoryDialog(
            initialIsIncome = selectedIsIncome,
            existingExpenseGroups = existingExpenseGroupNames,
            isVi = isVi,
            onDismiss = { showAddDialog = false },
            onConfirm = { group, detail, isIncome ->
                onAddCategory(group, detail, isIncome)
                showAddDialog = false
            }
        )
    }

    editingCategory?.let { cat ->
        EditCategoryDialog(
            category = cat,
            existingExpenseGroups = existingExpenseGroupNames,
            isVi = isVi,
            onDismiss = { editingCategory = null },
            onConfirm = { newGroup, newDetail ->
                onUpdateCategory(cat.id, newGroup, newDetail)
                editingCategory = null
            }
        )
    }

    deletingCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text(if (isVi) "Xóa danh mục?" else "Delete category?") },
            text = {
                Text(
                    if (isVi) {
                        "Xóa \"${cat.detailName}\" (${cat.groupName})? Các giao dịch đã ghi nhận trước đây sẽ không bị ảnh hưởng."
                    } else {
                        "Delete \"${cat.detailName}\" (${cat.groupName})? Existing transactions will not be affected."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDeleteCategory(cat.id)
                    deletingCategory = null
                }) {
                    Text(if (isVi) "Xóa" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) {
                    Text(if (isVi) "Hủy" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun CategoryTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CategoryToggleRow(
    title: String,
    subtitle: String?,
    isHidden: Boolean,
    isVi: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleHide: (hidden: Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isHidden) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isHidden || !subtitle.isNullOrBlank()) {
                val meta = buildString {
                    if (!subtitle.isNullOrBlank()) append(subtitle)
                    if (isHidden) {
                        if (isNotEmpty()) append(" • ")
                        append(if (isVi) "Đang ẩn" else "Hidden")
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TextButton(
                onClick = onEdit,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(if (isVi) "Sửa" else "Edit", style = MaterialTheme.typography.labelMedium)
            }
            TextButton(
                onClick = onDelete,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isVi) "Xóa" else "Del",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Switch(
                checked = !isHidden,
                onCheckedChange = { visible -> onToggleHide(!visible) }
            )
        }
    }
}

@Composable
private fun EditCategoryDialog(
    category: CategoryEntity,
    existingExpenseGroups: List<String>,
    isVi: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (group: String, detail: String) -> Unit
) {
    var group by remember(category.id) { mutableStateOf(category.groupName) }
    var detail by remember(category.id) { mutableStateOf(category.detailName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isVi) "Sửa danh mục" else "Edit category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!category.isIncome && existingExpenseGroups.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingExpenseGroups.forEach { existing ->
                            FilterChip(
                                selected = group == existing,
                                onClick = { group = existing },
                                label = { Text(existing) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    label = {
                        Text(
                            if (category.isIncome) {
                                if (isVi) "Nhóm thu nhập" else "Income group"
                            } else {
                                if (isVi) "Nhóm chi tiêu (Cấp 1)" else "Expense group (Level 1)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = {
                        Text(
                            if (category.isIncome) {
                                if (isVi) "Tên nguồn thu" else "Income name"
                            } else {
                                if (isVi) "Tên chi tiết (Cấp 2)" else "Detail name (Level 2)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val cleanGroup = group.trim()
            val cleanDetail = detail.trim()
            Button(
                onClick = { onConfirm(cleanGroup, cleanDetail) },
                enabled = cleanGroup.isNotEmpty() && cleanDetail.isNotEmpty()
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
private fun EmptyCategoryState(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AddCategoryDialog(
    initialIsIncome: Boolean,
    existingExpenseGroups: List<String>,
    isVi: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (group: String, detail: String, isIncome: Boolean) -> Unit
) {
    var isIncome by remember { mutableStateOf(initialIsIncome) }
    var group by remember {
        mutableStateOf(
            if (initialIsIncome) {
                if (isVi) "Thu nhập" else "Income"
            } else {
                existingExpenseGroups.firstOrNull().orEmpty()
            }
        )
    }
    var detail by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isVi) "Thêm danh mục mới" else "Add category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isIncome,
                        onClick = {
                            isIncome = false
                            if (group == "Thu nhập" || group == "Income") {
                                group = existingExpenseGroups.firstOrNull().orEmpty()
                            }
                        },
                        label = { Text(if (isVi) "Chi tiêu" else "Expense") }
                    )
                    FilterChip(
                        selected = isIncome,
                        onClick = {
                            isIncome = true
                            if (group.isBlank() || group in existingExpenseGroups) {
                                group = if (isVi) "Thu nhập" else "Income"
                            }
                        },
                        label = { Text(if (isVi) "Thu nhập" else "Income") }
                    )
                }

                if (!isIncome && existingExpenseGroups.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingExpenseGroups.forEach { existing ->
                            FilterChip(
                                selected = group == existing,
                                onClick = { group = existing },
                                label = { Text(existing) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    label = {
                        Text(
                            if (isIncome) {
                                if (isVi) "Nhóm thu nhập" else "Income group"
                            } else {
                                if (isVi) "Nhóm chi tiêu (Cấp 1)" else "Expense group (Level 1)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = {
                        Text(
                            if (isIncome) {
                                if (isVi) "Tên nguồn thu (vd: Freelance)" else "Income name (e.g. Freelance)"
                            } else {
                                if (isVi) "Tên chi tiết (Cấp 2, vd: Cà phê)" else "Detail name (Level 2, e.g. Coffee)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val cleanDetail = detail.trim()
            val cleanGroup = group.trim().ifBlank {
                if (isIncome) (if (isVi) "Thu nhập" else "Income") else cleanDetail
            }
            Button(
                onClick = { onConfirm(cleanGroup, cleanDetail, isIncome) },
                enabled = cleanDetail.isNotEmpty() && cleanGroup.isNotEmpty()
            ) {
                Text(if (isVi) "Thêm" else "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isVi) "Hủy" else "Cancel")
            }
        }
    )
}
