package com.household.budget.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.household.budget.ui.add.AddTransactionScreen
import com.household.budget.ui.add.AddTransactionViewModel
import com.household.budget.ui.category.CategoryManageScreen
import com.household.budget.ui.category.CategoryManageViewModel
import com.household.budget.ui.home.HomeScreen
import com.household.budget.ui.home.HomeViewModel
import com.household.budget.ui.recurring.RecurringScreen
import com.household.budget.ui.recurring.RecurringViewModel
import com.household.budget.ui.settings.SettingsScreen
import com.household.budget.ui.settings.SettingsViewModel
import com.household.budget.ui.stats.StatsScreen
import com.household.budget.ui.stats.StatsViewModel

sealed class Screen(val route: String, val label: String, val icon: ImageVector? = null) {
    data object Home : Screen("home", "홈", Icons.Default.Home)
    data object Stats : Screen("stats", "통계", Icons.Default.PieChart)
    data object Settings : Screen("settings", "설정", Icons.Default.Settings)
    data object Add : Screen("add", "추가")
    data object Recurring : Screen("recurring", "반복 거래")
    data object Categories : Screen("categories", "분류 관리")
}

private val bottomNavItems = listOf(Screen.Home, Screen.Stats, Screen.Settings)

@Composable
fun HouseholdBudgetNavGraph(
    homeViewModelFactory: HomeViewModel.Factory,
    addViewModelFactory: AddTransactionViewModel.Factory,
    statsViewModelFactory: StatsViewModel.Factory,
    settingsViewModelFactory: SettingsViewModel.Factory,
    recurringViewModelFactory: RecurringViewModel.Factory,
    categoryManageViewModelFactory: CategoryManageViewModel.Factory
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentDestination?.route in bottomNavItems.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = {
                                screen.icon?.let { Icon(it, contentDescription = screen.label) }
                            },
                            label = { Text(screen.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showBottomBar) {
                FloatingActionButton(
                    onClick = { navController.navigate(Screen.Add.route) }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "거래 추가")
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(viewModel = viewModel(factory = homeViewModelFactory))
            }
            composable(Screen.Stats.route) {
                StatsScreen(viewModel = viewModel(factory = statsViewModelFactory))
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateToRecurring = { navController.navigate(Screen.Recurring.route) },
                    onNavigateToCategories = { navController.navigate(Screen.Categories.route) },
                    viewModel = viewModel(factory = settingsViewModelFactory)
                )
            }
            composable(Screen.Add.route) {
                AddTransactionScreen(
                    onNavigateBack = { navController.popBackStack() },
                    viewModel = viewModel(factory = addViewModelFactory)
                )
            }
            composable(Screen.Recurring.route) {
                RecurringScreen(
                    onNavigateBack = { navController.popBackStack() },
                    viewModel = viewModel(factory = recurringViewModelFactory)
                )
            }
            composable(Screen.Categories.route) {
                CategoryManageScreen(
                    onNavigateBack = { navController.popBackStack() },
                    viewModel = viewModel(factory = categoryManageViewModelFactory)
                )
            }
        }
    }
}
