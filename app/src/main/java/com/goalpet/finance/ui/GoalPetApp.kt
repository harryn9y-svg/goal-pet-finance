package com.goalpet.finance.ui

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.goalpet.finance.ui.i18n.LocalAppCurrency
import com.goalpet.finance.ui.i18n.LocalAppStrings
import com.goalpet.finance.ui.i18n.stringsFor
import com.goalpet.finance.ui.screens.AddTransactionScreen
import com.goalpet.finance.ui.screens.CreateGoalScreen
import com.goalpet.finance.ui.screens.GoalDetailScreen
import com.goalpet.finance.ui.screens.GoalsHomeScreen
import com.goalpet.finance.ui.screens.InsightsScreen
import com.goalpet.finance.ui.screens.PinLockScreen
import com.goalpet.finance.ui.screens.SettingsScreen
import com.goalpet.finance.ui.screens.TransactionsScreen
import com.goalpet.finance.ui.screens.WalletsScreen

private data class BottomTab(val route: String, val label: String, val emoji: String)

@Composable
fun GoalPetApp(viewModel: FinanceViewModel = viewModel()) {
    val language by viewModel.language.collectAsState()
    val currency by viewModel.currency.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val strings = remember(language) { stringsFor(language) }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalAppCurrency provides currency
    ) {
        if (!isUnlocked) {
            PinLockScreen(viewModel = viewModel)
            return@CompositionLocalProvider
        }

        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: "goals"

        val tabs = remember(strings) {
            listOf(
                BottomTab("goals", strings.tabGoals, "🎯"),
                BottomTab("wallets", strings.tabWallets, "👛"),
                BottomTab("transactions", strings.tabTransactions, "🧾"),
                BottomTab("insights", strings.tabInsights, "📊")
            )
        }
        val showChrome = currentRoute in tabs.map { it.route }

        LaunchedEffect(viewModel) {
            viewModel.events.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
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
                        Text("+", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                }
            },
            bottomBar = {
                if (showChrome) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Text(tab.emoji) },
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
                            onGoalWalletClick = { goalId -> navController.navigate("goal/$goalId") }
                        )
                    }
                    composable("transactions") {
                        TransactionsScreen(viewModel = viewModel)
                    }
                    composable("insights") {
                        InsightsScreen(viewModel = viewModel)
                    }
                    composable("settings") {
                        SettingsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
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
                    composable("add_tx") {
                        AddTransactionScreen(
                            viewModel = viewModel,
                            onDismiss = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
