package com.goalpet.finance.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.goalpet.finance.MainActivity
import com.goalpet.finance.WidgetLaunchRequest
import com.goalpet.finance.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.goalpet.finance.data.AppThemeMode
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.ui.components.AppIconType
import com.goalpet.finance.ui.components.ThemeAdaptiveIcon
import com.goalpet.finance.ui.i18n.AppLanguage
import com.goalpet.finance.ui.i18n.LocalAppCurrency
import com.goalpet.finance.ui.i18n.LocalAppStrings
import com.goalpet.finance.ui.i18n.stringsFor
import com.goalpet.finance.ui.screens.AddTransactionScreen
import com.goalpet.finance.ui.screens.AwarenessDialogUi
import com.goalpet.finance.ui.screens.AwarenessOptionUi
import com.goalpet.finance.ui.screens.BudgetItemUi
import com.goalpet.finance.ui.screens.CategoryManagementScreen
import com.goalpet.finance.ui.screens.CreateGoalScreen
import com.goalpet.finance.ui.screens.GoalDetailScreen
import com.goalpet.finance.ui.screens.GoalsHomeScreen
import com.goalpet.finance.ui.screens.InsightsScreen
import com.goalpet.finance.ui.screens.OnboardingScreen
import com.goalpet.finance.ui.screens.OptionalBudgetsScreen
import com.goalpet.finance.ui.screens.PinLockScreen
import com.goalpet.finance.ui.screens.ProactiveAwarenessDialog
import com.goalpet.finance.ui.screens.RecurringItemUi
import com.goalpet.finance.ui.screens.RecurringTransactionsScreen
import com.goalpet.finance.ui.screens.SettingsScreen
import com.goalpet.finance.ui.screens.TransactionsScreen
import com.goalpet.finance.ui.screens.WalletDetailScreen
import com.goalpet.finance.ui.screens.WalletsScreen
import com.goalpet.finance.ui.theme.GoalPetFinanceTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

private data class BottomTab(val route: String, val label: String, val iconType: AppIconType)

@Composable
fun GoalPetApp(
    viewModel: FinanceViewModel = viewModel(),
    widgetLaunchRequestFlow: StateFlow<WidgetLaunchRequest?> = remember { MutableStateFlow(null) },
    onConsumeWidgetRequest: () -> Unit = {}
) {
    val language by viewModel.language.collectAsState()
    val currency by viewModel.currency.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val visualStyle by viewModel.visualStyle.collectAsState()
    val isOnboardingDone by viewModel.isOnboardingDone.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val allCategories by viewModel.allCategories.collectAsState()
    val recurringList by viewModel.recurringTransactions.collectAsState()
    val budgetList by viewModel.budgets.collectAsState()
    val pendingAwareness by viewModel.pendingAwarenessInsight.collectAsState()

    val strings = remember(language) { stringsFor(language) }
    val isVi = language == AppLanguage.VI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    // Wire auto-lock when app goes to background
    DisposableEffect(context, viewModel) {
        val mainActivity = context as? MainActivity
        mainActivity?.onAppBackgrounded = { viewModel.lockIfPinEnabled() }
        onDispose {
            mainActivity?.onAppBackgrounded = null
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        (context as? MainActivity)?.suppressNextAutoLock = false
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    snackbarHostState.showSnackbar(
                        if (isVi) "Đã xuất bản sao lưu JSON thành công." else "JSON backup exported successfully."
                    )
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(
                        if (isVi) "Không thể xuất sao lưu: ${e.message}" else "Export failed: ${e.message}"
                    )
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        (context as? MainActivity)?.suppressNextAutoLock = false
        if (uri != null) {
            scope.launch {
                try {
                    val json = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }
                    if (json != null) viewModel.importBackupJson(json)
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(
                        if (isVi) "Không thể đọc tệp sao lưu: ${e.message}" else "Import failed: ${e.message}"
                    )
                }
            }
        }
    }

    GoalPetFinanceTheme(darkTheme = darkTheme, visualStyle = visualStyle) {
        CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalAppCurrency provides currency
        ) {
            if (!isUnlocked) {
                PinLockScreen(
                    viewModel = viewModel,
                    onVerifyPinWithRateLimit = viewModel::verifyPinWithRateLimit,
                    onVerifyRecoveryCode = viewModel::verifyRecoveryCode,
                    onResetPinWithRecoveryCode = viewModel::resetPinWithRecoveryCode,
                    onForgotPinResetData = viewModel::emergencyResetAllData
                )
                return@CompositionLocalProvider
            }

            if (!isOnboardingDone) {
                OnboardingScreen(
                    onComplete = { mainBal, spendBal, saveBal, invBal, firstGoal ->
                        viewModel.completeOnboarding(mainBal, spendBal, saveBal, invBal, firstGoal)
                    },
                    onSkip = { viewModel.skipOnboarding() }
                )
                return@CompositionLocalProvider
            }

            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route ?: "goals"

            val tabs = remember(strings) {
                listOf(
                    BottomTab("goals", strings.tabGoals, AppIconType.GOALS),
                    BottomTab("wallets", strings.tabWallets, AppIconType.WALLETS),
                    BottomTab("transactions", strings.tabTransactions, AppIconType.TRANSACTIONS),
                    BottomTab("insights", strings.tabInsights, AppIconType.INSIGHTS)
                )
            }
            val showChrome = currentRoute in tabs.map { it.route }

            LaunchedEffect(viewModel) {
                viewModel.events.collect { message ->
                    snackbarHostState.showSnackbar(message)
                }
            }

            val pendingWidgetRequest by widgetLaunchRequestFlow.collectAsState()
            LaunchedEffect(pendingWidgetRequest?.token, backStackEntry != null) {
                val req = pendingWidgetRequest ?: return@LaunchedEffect
                if (backStackEntry == null) return@LaunchedEffect
                runCatching {
                    when (req.action) {
                        WidgetUpdater.ACTION_QUICK_VOICE -> {
                            navController.navigate("add_tx?autoVoice=true") { launchSingleTop = true }
                        }
                        WidgetUpdater.ACTION_QUICK_ADD -> {
                            navController.navigate("add_tx") { launchSingleTop = true }
                        }
                        WidgetUpdater.ACTION_OPEN_GOAL -> {
                            val targetId = req.goalId
                            if (!targetId.isNullOrBlank()) {
                                navController.navigate("goal/$targetId") { launchSingleTop = true }
                            }
                        }
                        WidgetUpdater.ACTION_OPEN_HOME -> {
                            navController.navigate("goals") { launchSingleTop = true }
                        }
                    }
                }
                onConsumeWidgetRequest()
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (showChrome) {
                        FloatingActionButton(
                            onClick = { navController.navigate("add_tx") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            ThemeAdaptiveIcon(
                                type = AppIconType.PLUS,
                                selected = true,
                                size = 24.dp,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                },
                bottomBar = {
                    if (showChrome) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            tabs.forEach { tab ->
                                val isSelected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        ThemeAdaptiveIcon(
                                            type = tab.iconType,
                                            selected = isSelected,
                                            size = 24.dp
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(navController = navController, startDestination = "goals") {
                        composable("goals") {
                            GoalsHomeScreen(
                                viewModel = viewModel,
                                onGoalClick = { id -> navController.navigate("goal/$id") },
                                onCreateGoalClick = { navController.navigate("create_goal") },
                                onSettingsClick = { navController.navigate("settings") }
                            )
                        }
                        composable("wallets") {
                            WalletsScreen(
                                viewModel = viewModel,
                                onGoalWalletClick = { goalId -> navController.navigate("goal/$goalId") },
                                onWalletClick = { walletId -> navController.navigate("wallet/$walletId") }
                            )
                        }
                        composable("wallet/{walletId}") { entry ->
                            val walletId = entry.arguments?.getString("walletId") ?: return@composable
                            val wallet = wallets.find { it.id == walletId }
                            val walletTxs by viewModel.observeWalletTransactions(walletId).collectAsState(initial = emptyList())
                            val walletNames = remember(wallets) { wallets.associate { it.id to it.name } }
                            if (wallet != null) {
                                WalletDetailScreen(
                                    wallet = wallet,
                                    transactions = walletTxs,
                                    walletNames = walletNames,
                                    isVi = isVi,
                                    onBack = { navController.popBackStack() },
                                    onRename = { newName -> viewModel.renameWallet(wallet.id, newName) },
                                    onArchiveToggle = {
                                        if (wallet.isArchived) {
                                            viewModel.unarchiveWallet(wallet.id)
                                        } else {
                                            viewModel.archiveWallet(wallet.id) { navController.popBackStack() }
                                        }
                                    },
                                    onQuickTransfer = { navController.navigate("add_tx") },
                                    onQuickAddExpenseOrIncome = { navController.navigate("add_tx") }
                                )
                            }
                        }
                        composable("transactions") {
                            TransactionsScreen(
                                viewModel = viewModel,
                                onEditTransaction = { txId -> navController.navigate("add_tx?editTxId=$txId") }
                            )
                        }
                        composable("insights") {
                            InsightsScreen(
                                viewModel = viewModel,
                                onOpenBudgets = { navController.navigate("budgets") },
                                onOpenRecurring = { navController.navigate("recurring") }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                themeMode = themeMode,
                                onThemeModeChange = viewModel::setThemeMode,
                                visualStyle = visualStyle,
                                onVisualStyleChange = viewModel::setVisualStyle,
                                onSavePinWithRecovery = viewModel::saveNewPinWithRecovery,
                                onRegenerateRecoveryCode = viewModel::regenerateRecoveryCode,
                                onExportBackup = {
                                    (context as? MainActivity)?.suppressNextAutoLock = true
                                    exportLauncher.launch("goalpet-backup.json")
                                },
                                onImportBackup = {
                                    (context as? MainActivity)?.suppressNextAutoLock = true
                                    importLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onOpenCategories = { navController.navigate("categories") },
                                onOpenRecurring = { navController.navigate("recurring") },
                                onOpenBudgets = { navController.navigate("budgets") }
                            )
                        }
                        composable("categories") {
                            CategoryManagementScreen(
                                categories = allCategories,
                                isVi = isVi,
                                onBack = { navController.popBackStack() },
                                onAddCategory = { grp, det, isInc -> viewModel.addCategory(grp, det, isInc) },
                                onUpdateCategory = { id, grp, det -> viewModel.updateCategory(id, grp, det) },
                                onDeleteCategory = { id -> viewModel.deleteCategory(id) },
                                onToggleHide = { id, hidden -> viewModel.toggleHideCategory(id, hidden) }
                            )
                        }
                        composable("recurring") {
                            val uiItems = remember(recurringList) {
                                recurringList.map { r ->
                                    RecurringItemUi(
                                        id = r.id,
                                        type = r.type,
                                        amount = r.amount,
                                        title = r.categoryDetail.ifBlank { r.categoryGroup.ifBlank { r.type.name } },
                                        subtitle = r.note.ifBlank { r.categoryGroup },
                                        dayOfMonth = r.dayOfMonth,
                                        isActive = r.isActive
                                    )
                                }
                            }
                            RecurringTransactionsScreen(
                                items = uiItems,
                                isVi = isVi,
                                onBack = { navController.popBackStack() },
                                onToggleActive = { id, active -> viewModel.toggleRecurring(id, active) },
                                onRunNow = { id -> viewModel.executeRecurringNow(id) },
                                onDelete = { id -> viewModel.deleteRecurring(id) },
                                onAddRecurring = { type, amount, title, day ->
                                    viewModel.addRecurring(type, amount, title, title, title, day)
                                }
                            )
                        }
                        composable("budgets") {
                            val currentYm = remember { YearMonth.now() }
                            val spentByGroup = remember(transactions, currentYm) {
                                val zone = ZoneId.systemDefault()
                                transactions
                                    .filter { it.type == TransactionType.EXPENSE }
                                    .filter { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) == currentYm }
                                    .groupBy { it.categoryGroup.ifBlank { "Khác" } }
                                    .mapValues { (_, list) -> list.sumOf { it.amount } }
                            }
                            val budgetUi = remember(budgetList, spentByGroup) {
                                budgetList.map { b ->
                                    BudgetItemUi(
                                        id = b.id,
                                        categoryGroup = b.categoryGroup,
                                        monthlyLimit = b.monthlyLimit,
                                        spentThisMonth = spentByGroup[b.categoryGroup] ?: 0L
                                    )
                                }
                            }
                            val availableGroups = remember(allCategories) {
                                allCategories.filter { !it.isIncome }.map { it.groupName }.distinct()
                                    .ifEmpty { listOf("Ăn uống", "Di chuyển", "Nhà ở", "Mua sắm", "Giải trí", "Sức khỏe", "Giáo dục") }
                            }
                            OptionalBudgetsScreen(
                                budgets = budgetUi,
                                availableGroups = availableGroups,
                                isVi = isVi,
                                onBack = { navController.popBackStack() },
                                onSaveBudget = { grp, lim -> viewModel.upsertBudget(grp, lim) },
                                onDeleteBudget = { id -> viewModel.deleteBudget(id) }
                            )
                        }
                        composable("goal/{goalId}") { entry ->
                            val goalId = entry.arguments?.getString("goalId") ?: return@composable
                            GoalDetailScreen(
                                goalId = goalId,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("create_goal") {
                            CreateGoalScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = "add_tx?editTxId={editTxId}&autoVoice={autoVoice}",
                            arguments = listOf(
                                navArgument("editTxId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                },
                                navArgument("autoVoice") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                }
                            )
                        ) { entry ->
                            val editTxId = entry.arguments?.getString("editTxId")
                            val autoVoice = entry.arguments?.getBoolean("autoVoice") ?: false
                            AddTransactionScreen(
                                viewModel = viewModel,
                                editTxId = editTxId,
                                autoStartVoice = autoVoice,
                                onDismiss = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }

            // Phase 2: Proactive Financial Awareness Dialog
            pendingAwareness?.let { insight ->
                val affectedGoal = goals.find { it.id == insight.affectedGoalId }
                val uiData = AwarenessDialogUi(
                    expenseAmount = insight.expenseAmount,
                    estimatedDelayDays = insight.estimatedDelayDays.toInt(),
                    goalName = insight.affectedGoalName,
                    petName = insight.petName,
                    petSpecies = affectedGoal?.petSpecies ?: PetSpecies.MOCHI,
                    options = insight.options.mapIndexed { idx, opt ->
                        AwarenessOptionUi(
                            id = idx.toString(),
                            title = if (isVi) opt.titleVi else opt.titleEn,
                            detail = if (isVi) opt.detailVi else opt.detailEn
                        )
                    }
                )
                ProactiveAwarenessDialog(
                    data = uiData,
                    isVi = isVi,
                    onSelectOption = { optId ->
                        val chosen = insight.options.getOrNull(optId.toIntOrNull() ?: -1)
                        if (chosen != null) viewModel.applyRecoveryOption(chosen)
                        else viewModel.dismissAwarenessInsight()
                    },
                    onDismiss = { viewModel.dismissAwarenessInsight() }
                )
            }
        }
    }
}
