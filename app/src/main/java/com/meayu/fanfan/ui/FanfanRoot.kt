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
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavGraph.Companion.findStartDestination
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

val LocalSnackbarHostState = staticCompositionLocalOf<SnackbarHostState> { error("未提供") }

@Composable
fun FanfanRoot() {
    val navController = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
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

    // 顶栏/底栏/「看看菜单」共用一套切页逻辑：先弹回起点再导航，并带上 saveState，
    // 保证每个 tab 在返回栈里只有一条。以前「看看菜单」直接 navigate("foods") 会多压一条
    // foods，再点首页时 popUpTo(start) 把这条弹掉、restoreState 又把旧状态捞回来，
    // 表现就是点了首页没反应、回不到首页。
    val switchTab: (String) -> Unit = { route ->
        if (navController.currentDestination?.route != route) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    CompositionLocalProvider(LocalSnackbarHostState provides snackbar) {
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = {
            SnackbarHost(snackbar) { snackbarData ->
                Snackbar(
                    snackbarData = snackbarData,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                // 底栏用透明容器叠在页面渐变上：以前铺 surfaceContainer 实底再压一条分隔线，
                // 结果卡（同色）和底栏之间夹出一条更亮的页面底色，看起来像"隔了一层白"。
                // 选中态已经靠实心主色药丸表达，不需要再用整条底色划边界。
                NavigationBar(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    tonalElevation = 0.dp,
                ) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { switchTab(tab.route) },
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
                    onBrowseFoods = { switchTab("foods") },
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
                    onGoHome = { switchTab("home") },
                )
            }
            composable("settings") { SettingsScreen() }
        }
    }
    }
}
