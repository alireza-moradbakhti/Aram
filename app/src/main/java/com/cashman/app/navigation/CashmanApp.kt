package com.cashman.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cashman.core.designsystem.component.CashmanBackground
import com.cashman.core.designsystem.component.CashmanBottomBar
import com.cashman.core.designsystem.component.CashmanFab
import com.cashman.core.designsystem.component.CashmanTab
import com.cashman.core.designsystem.component.CashmanToast
import com.cashman.core.designsystem.component.ErrorState
import com.cashman.core.designsystem.icon.CashmanIcons
import com.cashman.core.designsystem.state.UiState
import com.cashman.core.model.UserProfile
import com.cashman.core.network.mock.MockScenario
import com.cashman.feature.budgets.presentation.BudgetsRoute
import com.cashman.feature.dashboard.presentation.DashboardRoute
import com.cashman.feature.goals.presentation.CONTRIBUTE_ROUTE
import com.cashman.feature.goals.presentation.ContributeRoute
import com.cashman.feature.goals.presentation.GOAL_DETAIL_ROUTE
import com.cashman.feature.goals.presentation.GOAL_EDITOR_ROUTE
import com.cashman.feature.goals.presentation.GOAL_ID_ARG
import com.cashman.feature.goals.presentation.GoalDetailRoute
import com.cashman.feature.goals.presentation.GoalEditorRoute
import com.cashman.feature.goals.presentation.GoalsRoute
import com.cashman.feature.goals.presentation.contributeRoute
import com.cashman.feature.goals.presentation.goalDetailRoute
import com.cashman.feature.goals.presentation.goalEditorRoute
import com.cashman.feature.onboarding.presentation.CashmanSplashScreen
import com.cashman.feature.onboarding.presentation.DemoCredentials
import com.cashman.feature.onboarding.presentation.EntryRoute
import com.cashman.feature.settings.presentation.DebugScenarioOption
import com.cashman.feature.settings.presentation.SettingsRoute
import com.cashman.feature.transactions.presentation.AddTransactionRoute
import com.cashman.feature.transactions.presentation.TRANSACTION_ID_ARG
import com.cashman.feature.transactions.presentation.TransactionsRoute
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val ADD_TRANSACTION_ROUTE = "add-transaction"
private const val EDIT_TRANSACTION_ROUTE = "transaction/{$TRANSACTION_ID_ARG}"
private const val GOALS_ROUTE = "goals"
private const val SPLASH_MILLIS = 650L

@Composable
fun CashmanApp(
    sessionState: UiState<UserProfile>,
    onRetrySession: () -> Unit,
    onSignOut: () -> Unit,
    onUndoDelete: (String) -> Unit = {},
    showDebugActions: Boolean,
    debugScenario: MockScenario? = null,
    onSelectDebugScenario: (MockScenario) -> Unit = {},
    demoCredentials: DemoCredentials? = null,
    modifier: Modifier = Modifier,
) {
    var splashElapsed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!splashElapsed) {
            delay(SPLASH_MILLIS)
            splashElapsed = true
        }
    }

    if (!splashElapsed || sessionState is UiState.Loading) {
        CashmanSplashScreen(modifier = modifier)
        return
    }

    when (sessionState) {
        UiState.Loading -> CashmanSplashScreen(modifier = modifier)

        UiState.Empty -> EntryRoute(
            demoCredentials = demoCredentials,
            modifier = modifier,
        )

        is UiState.Content -> MainScaffold(
            profile = sessionState.data,
            onSignOut = onSignOut,
            onUndoDelete = onUndoDelete,
            showDebugActions = showDebugActions,
            debugScenario = debugScenario,
            onSelectDebugScenario = onSelectDebugScenario,
            modifier = modifier,
        )

        is UiState.Error -> CashmanBackground(modifier = modifier) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ErrorState(
                    error = sessionState.error,
                    onRetry = onRetrySession,
                )
            }
        }
    }
}

private enum class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    Home("home", "Home", CashmanIcons.home),
    Activity("activity", "Activity", CashmanIcons.activity),
    Budgets("budgets", "Budgets", CashmanIcons.budgets),
    Profile("profile", "Profile", CashmanIcons.profile),
}

private val tabs = listOf(
    CashmanTab(MainTab.Home.label, MainTab.Home.icon),
    CashmanTab(MainTab.Activity.label, MainTab.Activity.icon),
    CashmanTab(MainTab.Budgets.label, MainTab.Budgets.icon),
    CashmanTab(MainTab.Profile.label, MainTab.Profile.icon),
)

@Composable
private fun MainScaffold(
    profile: UserProfile,
    onSignOut: () -> Unit,
    onUndoDelete: (String) -> Unit,
    showDebugActions: Boolean,
    debugScenario: MockScenario?,
    onSelectDebugScenario: (MockScenario) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isAddRoute = currentDestination?.route == ADD_TRANSACTION_ROUTE
    val hideChrome = isAddRoute || currentDestination?.route == EDIT_TRANSACTION_ROUTE ||
        currentDestination?.route == GOAL_EDITOR_ROUTE ||
        currentDestination?.route == CONTRIBUTE_ROUTE ||
        currentDestination?.route == GOALS_ROUTE ||
        currentDestination?.route == GOAL_DETAIL_ROUTE
    val currentTab = MainTab.entries.firstOrNull { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    } ?: MainTab.Home

    fun navigateTo(tab: MainTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    CashmanBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    CashmanToast(
                        message = data.visuals.message,
                        actionLabel = data.visuals.actionLabel,
                        onAction = { data.performAction() },
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    )
                }
            },
            bottomBar = {
                if (!hideChrome) {
                    Box(Modifier.navigationBarsPadding()) {
                        CashmanBottomBar(
                            tabs = tabs,
                            selectedIndex = currentTab.ordinal,
                            onSelect = { index -> navigateTo(MainTab.entries[index]) },
                        )
                    }
                }
            },
            floatingActionButton = {
                if ((currentTab == MainTab.Home || currentTab == MainTab.Activity) && !hideChrome) {
                    CashmanFab(
                        onClick = { navController.navigate(ADD_TRANSACTION_ROUTE) },
                        contentDescription = "Add transaction",
                    )
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = MainTab.Home.route,
                modifier = Modifier.padding(innerPadding),
            ) {
                composable(MainTab.Home.route) {
                    DashboardRoute(
                        displayName = profile.displayName,
                        onSeeAll = { navigateTo(MainTab.Activity) },
                        onExplainSafeToSpend = {},
                        onAddTransaction = { navController.navigate(ADD_TRANSACTION_ROUTE) },
                        onOpenGoals = { navController.navigate(GOALS_ROUTE) },
                    )
                }
                composable(MainTab.Activity.route) {
                    TransactionsRoute(
                        onAddTransaction = { navController.navigate(ADD_TRANSACTION_ROUTE) },
                        onOpenTransaction = { id ->
                            navController.navigate("transaction/$id")
                        },
                    )
                }
                composable(MainTab.Budgets.route) {
                    BudgetsRoute(
                        onCreateBudget = {
                            scope.launch { snackbarHostState.showSnackbar("Budget editor coming soon") }
                        },
                        onOpenBudget = {
                            scope.launch { snackbarHostState.showSnackbar("Budget editor coming soon") }
                        },
                        onOpenSettings = {
                            scope.launch { snackbarHostState.showSnackbar("Budget settings coming soon") }
                        },
                    )
                }
                composable(MainTab.Profile.route) {
                    SettingsRoute(
                        displayName = profile.displayName,
                        showDebugActions = showDebugActions,
                        debugScenarios = if (debugScenario == null) {
                            emptyList()
                        } else {
                            MockScenario.entries.map { scenario ->
                                DebugScenarioOption(
                                    id = scenario.name,
                                    label = scenario.label,
                                    isFailure = scenario.isFailure,
                                )
                            }
                        },
                        activeDebugScenarioId = debugScenario?.name,
                        onSelectDebugScenario = { id ->
                            MockScenario.entries
                                .firstOrNull { it.name == id }
                                ?.let(onSelectDebugScenario)
                        },
                        onSignOut = onSignOut,
                    )
                }
                composable(ADD_TRANSACTION_ROUTE) {
                    AddTransactionRoute(
                        onClose = { navController.popBackStack() },
                        onSaved = {
                            navController.popBackStack()
                            navigateTo(MainTab.Activity)
                            scope.launch { snackbarHostState.showSnackbar("Transaction saved") }
                        },
                    )
                }
                composable(
                    route = EDIT_TRANSACTION_ROUTE,
                    arguments = listOf(
                        navArgument(TRANSACTION_ID_ARG) { type = NavType.StringType },
                    ),
                ) {
                    AddTransactionRoute(
                        onClose = { navController.popBackStack() },
                        onSaved = {
                            navController.popBackStack()
                            navigateTo(MainTab.Activity)
                            scope.launch { snackbarHostState.showSnackbar("Changes saved") }
                        },
                        onDeleted = { id ->
                            navController.popBackStack()
                            navigateTo(MainTab.Activity)
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Transaction deleted",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Long,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onUndoDelete(id)
                                }
                            }
                        },
                    )
                }
                composable(GOALS_ROUTE) {
                    GoalsRoute(
                        onBack = { navController.popBackStack() },
                        onCreateGoal = { navController.navigate(goalEditorRoute()) },
                        onOpenGoal = { id -> navController.navigate(goalDetailRoute(id)) },
                    )
                }
                composable(
                    route = GOAL_DETAIL_ROUTE,
                    arguments = listOf(
                        navArgument(GOAL_ID_ARG) { type = NavType.StringType },
                    ),
                ) {
                    GoalDetailRoute(
                        onBack = { navController.popBackStack() },
                        onAddMoney = { id -> navController.navigate(contributeRoute(id)) },
                        onEdit = { id -> navController.navigate(goalEditorRoute(id)) },
                    )
                }
                composable(
                    route = GOAL_EDITOR_ROUTE,
                    arguments = listOf(
                        navArgument(GOAL_ID_ARG) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) {
                    GoalEditorRoute(
                        onClose = { navController.popBackStack() },
                        onSaved = {
                            navController.popBackStack()
                            scope.launch { snackbarHostState.showSnackbar("Goal saved") }
                        },
                        onArchived = {
                            navController.popBackStack()
                            scope.launch { snackbarHostState.showSnackbar("Goal archived") }
                        },
                    )
                }
                composable(
                    route = CONTRIBUTE_ROUTE,
                    arguments = listOf(
                        navArgument(GOAL_ID_ARG) { type = NavType.StringType },
                    ),
                ) {
                    ContributeRoute(
                        onClose = { navController.popBackStack() },
                        onAdded = {
                            navController.popBackStack()
                            scope.launch { snackbarHostState.showSnackbar("Added to goal") }
                        },
                    )
                }
            }
        }
    }
}
