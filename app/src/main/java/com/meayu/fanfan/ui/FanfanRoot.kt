package com.meayu.fanfan.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.ui.foods.FoodEditScreen
import com.meayu.fanfan.ui.kitchen.KitchenEditScreen
import com.meayu.fanfan.ui.kitchen.KitchenScreen
import com.meayu.fanfan.ui.foods.FoodsScreen
import com.meayu.fanfan.ui.history.HistoryScreen
import com.meayu.fanfan.ui.home.HomeScreen
import com.meayu.fanfan.ui.settings.SettingsScreen

private data class TabItem(
    val route: String,
    val label: String,
    val icon: @Composable () -> Unit,
)

private val tabs = listOf(
    TabItem("home", Copy.TAB_HOME) { Icon(Icons.Filled.Home, contentDescription = null) },
    TabItem("foods", Copy.TAB_FOODS) { Icon(Icons.Filled.List, contentDescription = null) },
    // 核心图标库里没有做饭图标，小厨房用 emoji 当图标，不为这一个图标拉 extended 图标库。
    TabItem("kitchen", Copy.TAB_KITCHEN) { Text("🍳", fontSize = 24.sp) },
    TabItem("history", Copy.TAB_HISTORY) { Icon(Icons.Filled.DateRange, contentDescription = null) },
    TabItem("settings", Copy.TAB_SETTINGS) { Icon(Icons.Filled.Settings, contentDescription = null) },
)

@Composable
fun FanfanRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute?.startsWith("foodEdit") != true && currentRoute?.startsWith("kitchenEdit") != true

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
            ) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = tab.icon,
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
            }
        },
    ) { inner ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(inner),
        ) {
            composable("home") { HomeScreen(onAddFood = { navController.navigate("foodEdit?foodId=-1") }) }
            composable("foods") {
                FoodsScreen(
                    onEdit = { id -> navController.navigate("foodEdit?foodId=$id") },
                    onAdd = { navController.navigate("foodEdit?foodId=-1") },
                )
            }
            composable(
                route = "foodEdit?foodId={foodId}",
                arguments = listOf(
                    navArgument("foodId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) { entry ->
                val foodId = entry.arguments?.getLong("foodId") ?: -1L
                FoodEditScreen(
                    foodId = foodId,
                    onBack = { navController.popBackStack() },
                )
            }
            composable("kitchen") {
                KitchenScreen(
                    onEdit = { id -> navController.navigate("kitchenEdit?dishId=$id") },
                    onAdd = { navController.navigate("kitchenEdit?dishId=-1") },
                )
            }
            composable(
                route = "kitchenEdit?dishId={dishId}",
                arguments = listOf(
                    navArgument("dishId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) { entry ->
                val dishId = entry.arguments?.getLong("dishId") ?: -1L
                KitchenEditScreen(
                    dishId = dishId,
                    onBack = { navController.popBackStack() },
                )
            }
            composable("history") {
                HistoryScreen(
                    onFoodClick = { id -> navController.navigate("foodEdit?foodId=$id") },
                )
            }
            composable("settings") { SettingsScreen() }
        }
    }
}
