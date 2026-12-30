package com.meayu.fanfan.ui

import android.provider.Settings
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.meayu.fanfan.ui.theme.AppMotion
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.meayu.fanfan.ui.common.GlassDock
import com.meayu.fanfan.ui.common.GlassDockItem
import com.meayu.fanfan.ui.common.GlassSnackbar
import com.meayu.fanfan.ui.common.GlassTokens
import com.meayu.fanfan.ui.common.LocalDockInset
import com.meayu.fanfan.ui.common.LocalGlassBackdrop
import com.meayu.fanfan.ui.common.glassBackdropSource
import com.meayu.fanfan.ui.common.rememberGlassBackdrop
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
import androidx.compose.runtime.getValue

private data class TabItem(
    val route: String,
    val label: String,
    val icon: @Composable () -> Unit,
)

private val tabs = listOf(
    TabItem("home", Copy.TAB_HOME) { Icon(painterResource(R.drawable.ic_home), contentDescription = Copy.TAB_HOME) },
    TabItem("foods", Copy.TAB_FOODS) { Icon(painterResource(R.drawable.ic_foods), contentDescription = Copy.TAB_FOODS) },
    TabItem("kitchen", Copy.TAB_KITCHEN) { Icon(painterResource(R.drawable.ic_kitchen), contentDescription = Copy.TAB_KITCHEN) },
    TabItem("history", Copy.TAB_HISTORY) { Icon(painterResource(R.drawable.ic_history), contentDescription = Copy.TAB_HISTORY) },
    TabItem("settings", Copy.TAB_SETTINGS) { Icon(painterResource(R.drawable.ic_settings), contentDescription = Copy.TAB_SETTINGS) },
)

val LocalSnackbarHostState = staticCompositionLocalOf<SnackbarHostState> { error("未提供") }

/** 底栏同级页的 Fade Through：旧页先快速淡出，新页延迟一点带轻微缩放淡入，避免两层叠着闪。 */
private fun fadeThroughEnter(ms: Int, delayMs: Int) =
    fadeIn(tween(ms, delayMs, AppMotion.EmphasizedDecelerate)) +
        scaleIn(
            initialScale = AppMotion.TAB_IN_SCALE,
            animationSpec = tween(ms, delayMs, AppMotion.EmphasizedDecelerate),
        )

private fun fadeThroughExit(ms: Int) = fadeOut(tween(ms, easing = AppMotion.Standard))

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
    val tabOut = if (animatorScale == 0f) 0 else AppMotion.TAB_OUT_MS
    val tabIn = if (animatorScale == 0f) 0 else AppMotion.TAB_IN_MS
    val tabInDelay = if (animatorScale == 0f) 0 else AppMotion.TAB_IN_DELAY_MS
    val pushIn = if (animatorScale == 0f) 0 else AppMotion.PUSH_ENTER_MS
    val pushOut = if (animatorScale == 0f) 0 else AppMotion.PUSH_EXIT_MS

    val enterTab = fadeThroughEnter(tabIn, tabInDelay)
    val exitTab = fadeThroughExit(tabOut)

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

    // 通知 / 小组件点开时强制回到首页：只切后台餐次不切页，用户停在历史或设置页时会看不到变化。
    LaunchedEffect(Unit) {
        val app = context.applicationContext as com.meayu.fanfan.FanApp
        app.openHome.collect { requested ->
            if (requested) {
                switchTab("home")
                app.openHome.value = false
            }
        }
    }

    // 外部 App 分享文字过来（1.3.4）：打开添加页并预填猜出来的菜名
    LaunchedEffect(Unit) {
        val app = context.applicationContext as com.meayu.fanfan.FanApp
        app.sharedDishName.collect { name ->
            if (!name.isNullOrBlank()) {
                navController.navigate("foodEdit?foodId=-1&prefill=${android.net.Uri.encode(name)}")
                app.sharedDishName.value = null
            }
        }
    }

    val backdrop = rememberGlassBackdrop()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 玻璃条 + 上下内边距 + 系统导航栏 = 被悬浮底栏盖住的高度，各页列表据此留避让
    val dockInset = if (showBottomBar) 74.dp + 10.dp else 0.dp

    CompositionLocalProvider(
        LocalSnackbarHostState provides snackbar,
        LocalDockInset provides dockInset,
    ) {
    Box(Modifier.fillMaxSize()) {
    // 整屏都是玻璃的模糊源：底栏玻璃压在内容上方，源层必须铺满整屏（含底栏背后），
    // 只录内容区的话底栏背后没有可透的东西，玻璃会退化成纯色块。
    CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
    Box(Modifier.fillMaxSize().glassBackdropSource(backdrop)) {
    // 根 Scaffold 不再自己吃 systemBars：各页面自己的 Scaffold 已经按 inset 留了边，
    // 两层各扣一次会让每页顶部多出 ~100dp 空白（1.0.4 实测）。
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { inner ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            enterTransition = { enterTab },
            exitTransition = { exitTab },
            popEnterTransition = { enterTab },
            popExitTransition = { exitTab },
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
                route = "foodEdit?foodId={foodId}&prefill={prefill}",
                arguments = listOf(
                    navArgument("foodId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    // 分享进来的预填菜名（1.3.4），只对新增页（foodId=-1）生效
                    navArgument("prefill") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
                enterTransition = { slideInHorizontally(initialOffsetX = { it / 2 }, animationSpec = tween(pushIn, easing = AppMotion.EmphasizedDecelerate)) + fadeIn(tween(pushIn, easing = AppMotion.EmphasizedDecelerate)) },
                exitTransition = { slideOutHorizontally(targetOffsetX = { -it / 4 }, animationSpec = tween(pushOut, easing = AppMotion.EmphasizedAccelerate)) + fadeOut(tween(pushOut, easing = AppMotion.EmphasizedAccelerate)) },
                popEnterTransition = { slideInHorizontally(initialOffsetX = { -it / 4 }, animationSpec = tween(pushIn, easing = AppMotion.EmphasizedDecelerate)) + fadeIn(tween(pushIn, easing = AppMotion.EmphasizedDecelerate)) },
                popExitTransition = { slideOutHorizontally(targetOffsetX = { it / 2 }, animationSpec = tween(pushOut, easing = AppMotion.EmphasizedAccelerate)) + fadeOut(tween(pushOut, easing = AppMotion.EmphasizedAccelerate)) },
            ) { entry ->
                val foodId = entry.arguments?.getLong("foodId") ?: -1L
                val prefill = entry.arguments?.getString("prefill").orEmpty()
                FoodEditScreen(
                    foodId = foodId,
                    onBack = { navController.popBackStack() },
                    prefillName = prefill,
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
                enterTransition = { slideInHorizontally(initialOffsetX = { it / 2 }, animationSpec = tween(pushIn, easing = AppMotion.EmphasizedDecelerate)) + fadeIn(tween(pushIn, easing = AppMotion.EmphasizedDecelerate)) },
                exitTransition = { slideOutHorizontally(targetOffsetX = { -it / 4 }, animationSpec = tween(pushOut, easing = AppMotion.EmphasizedAccelerate)) + fadeOut(tween(pushOut, easing = AppMotion.EmphasizedAccelerate)) },
                popEnterTransition = { slideInHorizontally(initialOffsetX = { -it / 4 }, animationSpec = tween(pushIn, easing = AppMotion.EmphasizedDecelerate)) + fadeIn(tween(pushIn, easing = AppMotion.EmphasizedDecelerate)) },
                popExitTransition = { slideOutHorizontally(targetOffsetX = { it / 2 }, animationSpec = tween(pushOut, easing = AppMotion.EmphasizedAccelerate)) + fadeOut(tween(pushOut, easing = AppMotion.EmphasizedAccelerate)) },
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
    // 贴纸提示条落在页面顶部，避开底部书签栏，也不压主 CTA
    SnackbarHost(
        hostState = snackbar,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding(),
    ) { snackbarData -> GlassSnackbar(snackbarData) }
    if (showBottomBar) {
        com.meayu.fanfan.ui.common.JournalBookmarkBar(
            currentRoute = currentRoute,
            onSelect = { switchTab(it) },
            tabs = tabs.map { it.route to it.label },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    }
    }
}
