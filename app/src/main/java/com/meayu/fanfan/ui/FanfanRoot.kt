package com.meayu.fanfan.ui

import android.provider.Settings
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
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
import com.meayu.fanfan.R

private data class TabItem(
    val route: String,
    val label: String,
    val icon: @Composable () -> Unit,
)

private val tabs = listOf(
    TabItem("home", Copy.TAB_HOME) { Icon(Icons.Filled.Home, contentDescription = Copy.TAB_HOME) },
    TabItem("foods", Copy.TAB_FOODS) { Icon(Icons.Filled.List, contentDescription = Copy.TAB_FOODS) },
    TabItem("kitchen", Copy.TAB_KITCHEN) { Icon(painterResource(R.drawable.ic_kitchen), contentDescription = Copy.TAB_KITCHEN) },
    TabItem("history", Copy.TAB_HISTORY) { Icon(Icons.Filled.DateRange, contentDescription = Copy.TAB_HISTORY) },
    TabItem("settings", Copy.TAB_SETTINGS) { Icon(Icons.Filled.Settings, contentDescription = Copy.TAB_SETTINGS) },
)

@Composable
fun FanfanRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val context = LocalContext.current
    val animatorScale = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }
    val enterMs = if (animatorScale == 0f) 0 else com.meayu.fanfan.ui.theme.AppMotion.QUICK_MS
    val exitMs = if (animatorScale == 0f) 0 else com.meayu.fanfan.ui.theme.AppMotion.QUICK_MS
    val pushMs = if (animatorScale == 0f) 0 else com.meayu.fanfan.ui.theme.AppMotion.PUSH_MS

    val showBottomBar = currentRoute?.startsWith("foodEdit") != true && currentRoute?.startsWith("kitchenEdit") != true

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            if (showBottomBar) {
                // 底部导航以前是 64dp 强制压缩 + 全透明：指示器被挤扁，图标和文字几乎贴着
                // 内容滚过去，深色下更像悬空。现在回到 M3 的 80dp 高度，容器用
                // surfaceContainer 实底，顶部加一条 1dp 分隔线，选中态才有"一个条"的边界。
                Column {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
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
                                icon = { tab.icon() },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    // 选中态用实心主色药丸：primaryContainer 和导航条容器
                                    // 都是浅容器色，浅色下对比度只有 1.0x，等于没高亮。
                                    // 图标用 onPrimary 反白，标签保留主色，强调面积仍 ≤5%。
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { inner ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(inner),
            enterTransition = { fadeIn(tween(enterMs)) },
            exitTransition = { fadeOut(tween(exitMs)) },
            popEnterTransition = { fadeIn(tween(enterMs)) },
            popExitTransition = { fadeOut(tween(exitMs)) },
        ) {
            composable("home") {
                HomeScreen(
                    onAddFood = { navController.navigate("foodEdit?foodId=-1") },
                    onBrowseFoods = { navController.navigate("foods") { launchSingleTop = true } },
                )
            }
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
                enterTransition = { slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(pushMs)) + fadeIn(tween(enterMs)) },
                exitTransition = { slideOutHorizontally(targetOffsetX = { -it / 4 }, animationSpec = tween(pushMs)) + fadeOut(tween(exitMs)) },
                popEnterTransition = { slideInHorizontally(initialOffsetX = { -it / 4 }, animationSpec = tween(pushMs)) + fadeIn(tween(enterMs)) },
                popExitTransition = { slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(pushMs)) + fadeOut(tween(exitMs)) },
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
                enterTransition = { slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(pushMs)) + fadeIn(tween(enterMs)) },
                exitTransition = { slideOutHorizontally(targetOffsetX = { -it / 4 }, animationSpec = tween(pushMs)) + fadeOut(tween(exitMs)) },
                popEnterTransition = { slideInHorizontally(initialOffsetX = { -it / 4 }, animationSpec = tween(pushMs)) + fadeIn(tween(enterMs)) },
                popExitTransition = { slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(pushMs)) + fadeOut(tween(exitMs)) },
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
                    onGoHome = { navController.navigate("home") { launchSingleTop = true } },
                )
            }
            composable("settings") { SettingsScreen() }
        }
    }
}
