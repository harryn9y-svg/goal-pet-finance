package com.goalpet.finance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.goalpet.finance.data.local.GoalWithBalance
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.domain.calculateSavingsPlan
import com.goalpet.finance.domain.formatMoney
import com.goalpet.finance.domain.getPetStageMeta
import com.goalpet.finance.domain.getTapLines
import com.goalpet.finance.domain.petStageForPercent
import com.goalpet.finance.ui.FinanceViewModel
import com.goalpet.finance.ui.components.AppIconType
import com.goalpet.finance.ui.components.ThemeAdaptiveIcon
import com.goalpet.finance.ui.components.VirtualPetAvatar
import com.goalpet.finance.ui.i18n.LocalAppCurrency
import com.goalpet.finance.ui.i18n.LocalAppStrings
import com.goalpet.finance.ui.theme.LocalAppExtendedColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun GoalsHomeScreen(
    viewModel: FinanceViewModel,
    onGoalClick: (String) -> Unit,
    onCreateGoalClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val ext = LocalAppExtendedColors.current
    val goals by viewModel.goals.collectAsState()
    val totalGoalAllocated by viewModel.totalGoalAllocated.collectAsState()
    val latestMilestone by viewModel.latestMilestone.collectAsState()
    val activeGoals = remember(goals) { goals.filter { it.status == GoalStatus.ACTIVE || it.status == GoalStatus.PAUSED } }
    val completedGoals = remember(goals) { goals.filter { it.status == GoalStatus.COMPLETED } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.tagline,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = s.goalsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onSettingsClick),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(ext.cardBorderWidth, ext.cardBorderColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ThemeAdaptiveIcon(
                                type = AppIconType.SETTINGS,
                                selected = false,
                                size = 20.dp
                            )
                        }
                    }
                    Button(
                        onClick = onCreateGoalClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(s.createGoalShort)
                    }
                }
            }
        }

        item(key = "hero") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(ext.cardBorderWidth, ext.cardBorderColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(ext.heroStart, ext.heroEnd)
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.totalAllocatedToGoals,
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.heroOnContent.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "${activeGoals.size} ${s.activeCountSuffix}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.heroOnContent
                        )
                    }
                    Text(
                        text = formatMoney(totalGoalAllocated, currency),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = ext.heroOnContent
                    )
                    latestMilestone?.let { ms ->
                        Text(
                            text = "★ ${ms.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.heroOnContent.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (goals.isEmpty()) {
            item(key = "empty") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VirtualPetAvatar(species = PetSpecies.MOCHI, stage = 0, size = 104.dp)
                        Text(
                            text = s.emptyGoalsTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = s.emptyGoalsDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onCreateGoalClick,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(s.createFirstGoal)
                        }
                        OutlinedButton(
                            onClick = { viewModel.seedDemoData() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(s.loadDemoData)
                        }
                    }
                }
            }
        } else {
            if (activeGoals.isNotEmpty()) {
                item(key = "active_label") {
                    Text(
                        text = "${s.activeSection} (${activeGoals.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(activeGoals, key = { it.id }) { goal ->
                    GoalCardItem(goal = goal, onClick = { onGoalClick(goal.id) })
                }
            }

            if (completedGoals.isNotEmpty()) {
                item(key = "completed_label") {
                    Text(
                        text = "${s.completedSection} (${completedGoals.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(completedGoals, key = { it.id }) { goal ->
                    GoalCardItem(goal = goal, onClick = { onGoalClick(goal.id) })
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun GoalCardItem(goal: GoalWithBalance, onClick: () -> Unit) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val displayStage = maxOf(goal.highestStageUnlocked, petStageForPercent(goal.displayProgressPercent))
    val plan = remember(goal.targetAmount, goal.currentBalance, goal.deadlineEpochDay) {
        calculateSavingsPlan(goal.targetAmount, goal.currentBalance, goal.deadlineEpochDay)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VirtualPetAvatar(
                    species = goal.petSpecies,
                    stage = displayStage,
                    size = 64.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${goal.icon} ${goal.name}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (goal.status == GoalStatus.COMPLETED) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ) {
                            Text(
                                text = if (goal.status == GoalStatus.COMPLETED) "👑 100%" else "${goal.displayProgressPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (goal.status == GoalStatus.COMPLETED) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when (goal.status) {
                            GoalStatus.COMPLETED -> "${goal.petName} ${s.petMaturedLabel}"
                            GoalStatus.PAUSED -> "${s.pausedPrefix} • ${s.remainingPrefix} ${formatMoney(goal.remainingAmount, currency)}"
                            else -> "${goal.petName} (Lv.${displayStage + 1}/5) • ${s.remainingPrefix} ${formatMoney(goal.remainingAmount, currency)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LinearProgressIndicator(
                progress = { goal.displayProgressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatMoney(goal.currentBalance, currency)} / ${formatMoney(goal.targetAmount, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (plan != null && goal.status == GoalStatus.ACTIVE && plan.remainingAmount > 0L) {
                    Text(
                        text = "~${formatMoney(plan.perMonth, currency)}${s.perMonthSuffix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun GoalDetailScreen(
    goalId: String,
    viewModel: FinanceViewModel,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val goal by viewModel.observeGoal(goalId).collectAsState(initial = null)
    val milestones by viewModel.observeMilestones(goalId).collectAsState(initial = emptyList())
    val wallets by viewModel.wallets.collectAsState()
    val mainBalance = wallets.find { it.id == AppDatabase.MAIN_WALLET_ID }?.balance ?: 0L

    val currentGoal = goal
    if (currentGoal == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(s.loadingGoal)
        }
        return
    }

    val goalTransactions by viewModel.observeWalletTransactions(currentGoal.walletId).collectAsState(initial = emptyList())
    val currentStage = petStageForPercent(currentGoal.displayProgressPercent)
    val displayStage = maxOf(currentGoal.highestStageUnlocked, currentStage)
    val stageMeta = getPetStageMeta(currentGoal.petSpecies, displayStage, isEnglish = s.isEnglish)
    val plan = remember(currentGoal.targetAmount, currentGoal.currentBalance, currentGoal.deadlineEpochDay) {
        calculateSavingsPlan(currentGoal.targetAmount, currentGoal.currentBalance, currentGoal.deadlineEpochDay)
    }

    var amountText by remember { mutableStateOf("1000000") }
    var tapIndex by remember { mutableIntStateOf(-1) }
    val tapLines = remember(currentGoal.petSpecies, s.isEnglish) { getTapLines(currentGoal.petSpecies, isEnglish = s.isEnglish) }
    val bubbleText = if (tapIndex >= 0) tapLines[tapIndex % tapLines.size] else stageMeta.encouragingLine

    var showEditGoal by remember { mutableStateOf(false) }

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
                TextButton(onClick = onBack) { Text(s.back) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showEditGoal = true }) {
                        Text(if (s.isEnglish) "Edit" else "Sửa")
                    }
                    if (currentGoal.status != GoalStatus.COMPLETED) {
                        TextButton(onClick = { viewModel.togglePauseGoal(currentGoal.id) }) {
                            Text(if (currentGoal.status == GoalStatus.PAUSED) s.resume else s.pause)
                        }
                    } else {
                        Text(s.completedBadge, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        // Interactive Pet Showcase Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = bubbleText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    VirtualPetAvatar(
                        species = currentGoal.petSpecies,
                        stage = displayStage,
                        size = 164.dp,
                        interactive = true,
                        onTap = { tapIndex++ }
                    )
                    Text(
                        text = "${currentGoal.petName} • Lv.${displayStage + 1}/5 (${stageMeta.title})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${s.tapPetHint} • ${stageMeta.unlockReward}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Mystery Next-Stage Preview
        if (displayStage < 4) {
            item {
                val nextMeta = getPetStageMeta(currentGoal.petSpecies, displayStage + 1, isEnglish = s.isEnglish)
                val targetForNext = (currentGoal.targetAmount * nextMeta.thresholdPercent) / 100L
                val neededForNext = (targetForNext - currentGoal.currentBalance).coerceAtLeast(0L)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${s.nextStageTitle} (${nextMeta.thresholdPercent}%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "${s.unlockLabel}: ${nextMeta.title}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = s.saveMoreToUnlock.format(formatMoney(neededForNext, currency), nextMeta.unlockReward),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        VirtualPetAvatar(
                            species = currentGoal.petSpecies,
                            stage = displayStage + 1,
                            size = 64.dp,
                            isSilhouette = true
                        )
                    }
                }
            }
        }

        // Goal Progress & Goal Wallet Card
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${currentGoal.icon} ${currentGoal.name}", style = MaterialTheme.typography.titleMedium)
                    if (currentGoal.reason.isNotBlank()) {
                        Text(
                            text = "“${currentGoal.reason}”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = formatMoney(currentGoal.currentBalance, currency),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { currentGoal.displayProgressPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${s.targetLabel}: ${formatMoney(currentGoal.targetAmount, currency)}", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = if (currentGoal.isOverTarget) "${s.overTargetLabel} (+${formatMoney(currentGoal.currentBalance - currentGoal.targetAmount, currency)})"
                            else "${s.remainingPrefix}: ${formatMoney(currentGoal.remainingAmount, currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    plan?.let { p ->
                        if (p.remainingAmount > 0L) {
                            Text(
                                text = "${s.planPrefix}: ~${formatMoney(p.perMonth, currency)}${s.perMonthSuffix} • ~${formatMoney(p.perWeek, currency)}${s.perWeekSuffix} (${p.daysRemaining} ${s.daysRemainingSuffix})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Deposit / Withdraw via Main Wallet
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.depositWithdrawTitle, style = MaterialTheme.typography.titleMedium)
                        Text("${s.mainWalletShort}: ${formatMoney(mainBalance, currency)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter(Char::isDigit) },
                        label = { Text("${s.amountVndLabel} (${currency.code})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val amt = amountText.toLongOrNull() ?: 0L
                                viewModel.recordTransfer(amt, AppDatabase.MAIN_WALLET_ID, currentGoal.walletId, "${s.mainToGoal}: ${currentGoal.name}")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(s.depositBtn)
                        }
                        OutlinedButton(
                            onClick = {
                                val amt = amountText.toLongOrNull() ?: 0L
                                viewModel.recordTransfer(amt, currentGoal.walletId, AppDatabase.MAIN_WALLET_ID, "${s.goalToMain}: ${currentGoal.name}")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(s.withdrawBtn)
                        }
                    }
                    Text(
                        text = s.nonPunitiveNote.format(currentGoal.petName),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Immutable Milestone History
        item {
            Text("${s.milestoneHistoryTitle.format(currentGoal.petName)} (${milestones.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(milestones, key = { it.id }) { ms ->
            val dateStr = Instant.ofEpochMilli(ms.achievedAt).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter)
            Card(shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("★ ${ms.label}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text(dateStr, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Goal Wallet Transactions
        item {
            Text("${s.goalWalletHistoryTitle} (${goalTransactions.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(goalTransactions, key = { it.id }) { tx ->
            val isDeposit = tx.toWalletId == currentGoal.walletId
            val dateStr = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter)
            Card(shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isDeposit) s.mainToGoal else s.goalToMain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("$dateStr • ${tx.note}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = "${if (isDeposit) "+" else "-"}${formatMoney(tx.amount, currency)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isDeposit) MaterialTheme.colorScheme.primary else Color(0xFF5C6BC0)
                    )
                }
            }
        }

        item { Spacer(Modifier.height(48.dp)) }
    }

    if (showEditGoal) {
        var editName by remember(currentGoal.id) { mutableStateOf(currentGoal.name) }
        var editReason by remember(currentGoal.id) { mutableStateOf(currentGoal.reason) }
        var editTarget by remember(currentGoal.id) { mutableStateOf(currentGoal.targetAmount.toString()) }
        var editPetName by remember(currentGoal.id) { mutableStateOf(currentGoal.petName) }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showEditGoal = false },
            title = { Text(if (s.isEnglish) "Edit Goal" else "Chỉnh sửa mục tiêu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(s.goalNameLabel) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editTarget,
                        onValueChange = { editTarget = it.filter(Char::isDigit) },
                        label = { Text(s.targetAmountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editReason,
                        onValueChange = { editReason = it },
                        label = { Text(s.goalReasonLabel) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editPetName,
                        onValueChange = { editPetName = it },
                        label = { Text(s.petNameLabel) },
                        singleLine = true
                    )
                    if (currentGoal.status != GoalStatus.ARCHIVED) {
                        OutlinedButton(
                            onClick = {
                                viewModel.archiveGoal(currentGoal.id) {
                                    showEditGoal = false
                                    onBack()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (s.isEnglish) "Archive Goal" else "Lưu trữ mục tiêu")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = editTarget.toLongOrNull() ?: currentGoal.targetAmount
                    viewModel.updateGoal(
                        goalId = currentGoal.id,
                        name = editName,
                        reason = editReason,
                        icon = currentGoal.icon,
                        targetAmount = amt,
                        deadlineEpochDay = currentGoal.deadlineEpochDay,
                        petName = editPetName
                    ) { showEditGoal = false }
                }) { Text(if (s.isEnglish) "Save" else "Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showEditGoal = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
fun CreateGoalScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    var name by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("15000000") }
    var monthsText by remember { mutableStateOf("6") }
    var petName by remember { mutableStateOf(if (s.isEnglish) "Peanut" else "Hạt Dẻ") }
    var selectedIcon by remember { mutableStateOf("💻") }

    val targetAmt = targetText.toLongOrNull() ?: 0L
    val months = monthsText.toLongOrNull()?.coerceAtLeast(1L)
    val deadlineEpoch = months?.let { LocalDate.now().plusMonths(it).toEpochDay() }
    val previewPlan = remember(targetAmt, deadlineEpoch) {
        if (targetAmt > 0L) calculateSavingsPlan(targetAmt, 0L, deadlineEpoch) else null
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
            TextButton(onClick = onBack) { Text(s.cancel) }
            Text(s.createGoalTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(48.dp))
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            VirtualPetAvatar(species = PetSpecies.MOCHI, stage = 2, size = 112.dp, interactive = true)
            Text(
                text = if (s.isEnglish) "Your Hamster Companion" else "Bé Hamster đồng hành cùng mục tiêu",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("💻", "✈️", "🏍️", "🛡️", "🎓", "🏠").forEach { ic ->
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selectedIcon == ic) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            width = if (selectedIcon == ic) 1.5.dp else 0.dp,
                            color = if (selectedIcon == ic) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { selectedIcon = ic },
                    contentAlignment = Alignment.Center
                ) { Text(ic) }
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(s.goalNameLabel) },
            placeholder = { Text(s.goalNamePlaceholder) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text(s.goalReasonLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = targetText,
                onValueChange = { targetText = it.filter(Char::isDigit) },
                label = { Text("${s.targetAmountLabel} (${currency.code})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1.4f)
            )
            OutlinedTextField(
                value = monthsText,
                onValueChange = { monthsText = it.filter(Char::isDigit) },
                label = { Text(s.monthsLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.8f)
            )
        }
        OutlinedTextField(
            value = petName,
            onValueChange = { petName = it },
            label = { Text(s.petNameLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        previewPlan?.let { p ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${s.planPrefix}: ~${formatMoney(p.perMonth, currency)}${s.perMonthSuffix} • ~${formatMoney(p.perWeek, currency)}${s.perWeekSuffix}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
        }

        Text(
            text = s.autoWalletNote,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                viewModel.createGoal(
                    name = name,
                    reason = reason,
                    icon = selectedIcon,
                    targetAmount = targetAmt,
                    deadlineEpochDay = deadlineEpoch,
                    petSpecies = PetSpecies.MOCHI,
                    petName = petName,
                    onSuccess = onBack
                )
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(s.createGoalSubmit)
        }
    }
}
