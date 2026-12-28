package com.meayu.fanfan.ui.home

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.ui.common.FanfanCard
import com.meayu.fanfan.ui.common.FoodCoverImage
import com.meayu.fanfan.ui.common.SpicyFlames
import com.meayu.fanfan.ui.theme.AppMotion
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.TakeoutPlatform
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.domain.RatingValue
import com.meayu.fanfan.domain.SpicyLevel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.common.scrollEdgeFade
import com.meayu.fanfan.ui.common.showUndoSnackbar
import com.meayu.fanfan.ui.common.showFeedbackSnackbar

@Composable
fun HomeScreen(vm: HomeViewModel = viewModel(), onAddFood: () -> Unit = {}, onBrowseFoods: () -> Unit = {}) {
    val state by vm.state.collectAsStateWithLifecycle()
    // 提示条统一由根部玻璃宿主渲染，这里只借用宿主状态（撤销入口仍靠返回值判定）
    val snackbar = com.meayu.fanfan.ui.LocalSnackbarHostState.current
    val haptics = LocalHapticFeedback.current
    var sealTargetFood by remember { mutableStateOf<Food?>(null) }

    // 饭点横幅按分钟刷新：App 开着跨过饭点窗口时，最晚 1 分钟内出现，不用等数据库变化。
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            vm.refreshReminder()
        }
    }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        when {
            state.undoSealFood != null -> {
                // 封印撤销：3.5 秒可点「撤销」。
                val result = snackbar.showUndoSnackbar(msg, Copy.UNDO)
                if (result == SnackbarResult.ActionPerformed) vm.undoSeal() else vm.clearUndoSeal()
            }
            state.undoRatingRecordId != null -> {
                // 评价给 3.5 秒反悔窗口：误触“不想再吃”会直接影响推荐权重。
                val result = snackbar.showUndoSnackbar(msg, Copy.UNDO)
                if (result == SnackbarResult.ActionPerformed) vm.undoRating() else vm.clearUndoRating()
            }
            else -> snackbar.showFeedbackSnackbar(msg)
        }
        vm.consumeMessage()
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
    ) { inner ->
        // B-4 整页 verticalScroll → LazyColumn 迁移（修键盘遮挡 + 长列表内存）。
        val lazyState = androidx.compose.foundation.lazy.rememberLazyListState()
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .scrollEdgeFade(enabled = lazyState.firstVisibleItemIndex > 0 || lazyState.firstVisibleItemScrollOffset > 40)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            state = lazyState,
            // 底部避让：内容要能滚到悬浮玻璃底栏下面，最后一项不被条子压住
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                top = 0.dp,
                bottom = 16.dp + com.meayu.fanfan.ui.common.LocalDockInset.current,
            ),
        ) {
            item {
            val today = remember { java.time.LocalDate.now() }
            val weekday = remember(today) {
                Copy.WEEKDAY_LABELS[(today.dayOfWeek.value - 1).coerceIn(0, 6)]
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (state.nickname.isBlank()) Copy.HOME_GREETING_EMPTY else Copy.homeGreeting(state.nickname),
                    style = MaterialTheme.typography.displaySmall,
                )
                Spacer(Modifier.width(10.dp))
                // 手账和纸胶带小点缀：贴在标题右侧空白处，独立成饰、不压字笔画
                com.meayu.fanfan.ui.common.WashiTape()
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = Copy.homeSubtitleLine(
                    Copy.dateLabelText(today.year, today.monthValue, today.dayOfMonth, weekday),
                    Copy.mealLabel(state.mealBit),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            // 餐次与筛选收进同一张控制卡：两排 chip 直接铺在渐变上时分组感很弱，
            // 小标题像散落的说明文字。包进卡片后与结果卡同一层级——先设参数，再出结果。
            // 互斥仍在分组里说清楚：清淡和能吃辣同属口味，点一个另一个自动取消；
            // 「随便」是重置项，用中性色 + 竖线分隔，不再是和三个口味并列的第四种口味。
            FanfanCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    com.meayu.fanfan.ui.common.SectionLabel(Copy.HOME_MEAL_TITLE)
                    Spacer(Modifier.height(4.dp))
                    MealSelector(selected = state.mealBit, onSelect = vm::selectMeal)
                    Spacer(Modifier.height(8.dp))
                    com.meayu.fanfan.ui.common.SectionLabel(Copy.HOME_FILTER_TITLE)
                    Spacer(Modifier.height(4.dp))
                    FilterRow(filters = state.filters, onToggle = vm::toggleFilter)
                }
            }

            // 两个横幅以前各占一张卡，同时出现会把结果区往下顶一截。
            // 现在拼成一张卡：只有一个时只显示那一段，两个都有时中间隔一条线。
            // state 是 by 委托的属性，不能对 state.reminderMeal 做智能转换，先取局部变量。
            val reminderMeal = state.reminderMeal
            val showBackupBanner = state.showBackupBanner && state.phase == HomePhase.IDLE
            val showReminderBanner = reminderMeal != null && state.phase == HomePhase.IDLE
            if (showBackupBanner || showReminderBanner) {
                Spacer(Modifier.height(12.dp))
                FanfanCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(AppShape.MD),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        if (showBackupBanner) {
                            Text(
                                text = if (state.backupOverdueDays > 0) Copy.backupOverdueText(state.backupOverdueDays) else Copy.BACKUP_NEVER_TEXT,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                com.meayu.fanfan.ui.common.GlassButton(
                                    text = Copy.SHARE_LATEST_BACKUP,
                                    onClick = vm::shareLatestBackup,
                                    height = 40.dp,
                                )
                                TextButton(onClick = vm::dismissBackupBanner) { Text(Copy.LATER) }
                            }
                        }
                        if (showBackupBanner && showReminderBanner) {
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(12.dp))
                        }
                        if (showReminderBanner) {
                            Text(
                                text = Copy.reminderText(Copy.mealLabel(reminderMeal)),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                com.meayu.fanfan.ui.common.GlassButton(
                                    text = Copy.reminderDecideText(Copy.mealLabel(reminderMeal)),
                                    onClick = vm::decideReminder,
                                    height = 40.dp,
                                )
                                TextButton(onClick = vm::dismissReminder) { Text(Copy.LATER) }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when (state.phase) {
                HomePhase.IDLE -> IdleHint(
                    hasFoods = state.hasFoods,
                    onAddFood = onAddFood,
                    showStarter = state.showStarter,
                    onImportStarter = vm::importStarter,
                    onSkipStarter = vm::dismissStarter,
                )

                HomePhase.REVEALING -> SignShufflePanel(onSkip = vm::skipReveal)

                HomePhase.REVEALED -> FoodCard(
                    state = state,
                    onSwap = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.swap()
                    },
                    onConfirm = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.confirm()
                    },
                    onFavorite = { state.card?.food?.let(vm::toggleFavorite) },
                    onSeal = { sealTargetFood = state.card?.food },
                    onTakeout = vm::openTakeout,
                )

                HomePhase.CONFIRMED -> ConfirmedPanel(
                    state = state,
                    onRate = { rating ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.rate(rating)
                    },
                    onLater = vm::later,
                )
            }

            if (state.phase == HomePhase.IDLE && state.hasFoods) {
                Spacer(Modifier.height(12.dp))
                com.meayu.fanfan.ui.common.GlassButton(
                    text = Copy.DECIDE_FOR_ME,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.decide()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 54.dp,
                )
                Spacer(Modifier.height(8.dp))
                // 次级入口收成居中小胶囊：不再和「抽一张」抢同一条满宽视觉带。
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    com.meayu.fanfan.ui.common.GlassButton(
                        text = Copy.BROWSE_MENU,
                        onClick = onBrowseFoods,
                        modifier = Modifier.width(132.dp),
                        style = com.meayu.fanfan.ui.common.GlassButtonStyle.Neutral,
                        height = 40.dp,
                    )
                }
            }

            // 底部留白：最后一项（结果卡的外卖按钮、确认页的评价按钮）不要贴着底部导航栏。
            Spacer(Modifier.height(16.dp))
            }
        }
    }

    // 卡片上点"封印"：永久操作，先确认
    if (sealTargetFood != null) {
        com.meayu.fanfan.ui.common.GlassDialog(
            onDismissRequest = { sealTargetFood = null },
            title = { Text(Copy.SEAL_CONFIRM_TITLE) },
            text = { Text(Copy.SEAL_CONFIRM_TEXT) },
            confirmButton = {
                Button(
                    onClick = {
                        sealTargetFood?.let(vm::sealFromCard)
                        sealTargetFood = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text(Copy.SEAL_CONFIRM_OK) }
            },
            dismissButton = {
                TextButton(onClick = { sealTargetFood = null }) { Text(Copy.CANCEL) }
            },
        )
    }

    // 评价"不想再吃"后，再问一次要不要永久封印
    if (state.sealAskFood != null) {
        com.meayu.fanfan.ui.common.GlassDialog(
            onDismissRequest = { vm.answerSeal(false) },
            title = { Text(Copy.SEAL_AFTER_NEVER_TITLE) },
            text = { Text(Copy.SEAL_AFTER_NEVER_TEXT) },
            confirmButton = {
                TextButton(onClick = { vm.answerSeal(true) }) { Text(Copy.SEAL_CONFIRM_OK) }
            },
            dismissButton = {
                TextButton(onClick = { vm.answerSeal(false) }) { Text(Copy.CANCEL) }
            },
        )
    }
}

@Composable
private fun InfoChip(text: String, leading: @Composable (() -> Unit)? = null) {
    androidx.compose.material3.Surface(
        shape = AppShape.Capsule,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            if (leading != null) Spacer(Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun PressFilterChip(selected: Boolean, onClick: () -> Unit, label: String, neutral: Boolean = false) {
    com.meayu.fanfan.ui.common.SelectedChip(
        selected = selected,
        onClick = onClick,
        label = label,
        neutral = neutral,
    )
}

@Composable
private fun MealSelector(selected: Int, onSelect: (Int) -> Unit) {
    val meals = listOf(
        MealBits.BREAKFAST to Copy.MEAL_BREAKFAST,
        MealBits.LUNCH to Copy.MEAL_LUNCH,
        MealBits.DINNER to Copy.MEAL_DINNER,
        MealBits.LATE_NIGHT to Copy.MEAL_LATE_NIGHT,
        MealBits.NONE to Copy.MEAL_ANY,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        meals.forEach { (bit, label) ->
            PressFilterChip(
                selected = selected == bit,
                onClick = { onSelect(bit) },
                label = label,
            )
        }
    }
}

@Composable
private fun FilterRow(filters: com.meayu.fanfan.domain.FilterSelection, onToggle: (FilterChipType) -> Unit) {
    val chips = listOf(
        FilterChipType.LIGHT to Copy.FILTER_LIGHT,
        FilterChipType.SPICY to Copy.FILTER_SPICY,
        FilterChipType.CHEAP to Copy.FILTER_CHEAP,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        chips.forEach { (type, label) ->
            val selected = when (type) {
                FilterChipType.LIGHT -> filters.light
                FilterChipType.SPICY -> filters.spicy
                FilterChipType.CHEAP -> filters.cheap
                FilterChipType.ANY -> false
            }
            PressFilterChip(selected = selected, onClick = { onToggle(type) }, label = label)
        }
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier
                .width(1.dp)
                .height(22.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        Spacer(Modifier.width(4.dp))
        PressFilterChip(
            selected = filters.any,
            onClick = { onToggle(FilterChipType.ANY) },
            label = Copy.FILTER_ANY,
            neutral = true,
        )
    }
}

@Composable
private fun IdleHint(
    hasFoods: Boolean,
    onAddFood: () -> Unit,
    showStarter: Boolean = false,
    onImportStarter: () -> Unit = {},
    onSkipStarter: () -> Unit = {},
) {
    if (hasFoods) {
        // 未抽时的主视觉：三支玻璃签条（中签抽起）占住原先空掉的下半屏；
        // 口号放在签条下面，主 CTA 再往下，整屏只留一个主动作。
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            com.meayu.fanfan.ui.common.SignBarsHero()
            Spacer(Modifier.height(10.dp))
            Text(
                text = Copy.HOME_EMPTY_DECIDE,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    FanfanCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            com.meayu.fanfan.ui.common.SingleStickHero()
            Spacer(Modifier.height(12.dp))
            Text(
                text = Copy.HOME_EMPTY_ADD,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            com.meayu.fanfan.ui.common.GlassButton(text = Copy.GO_ADD, onClick = onAddFood, height = 44.dp)
            if (showStarter) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = Copy.STARTER_DESC,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onImportStarter) { Text(Copy.STARTER_TITLE) }
                TextButton(onClick = onSkipStarter) { Text(Copy.STARTER_SKIP) }
            }
        }
    }
}

@Composable
private fun FoodCard(
    state: HomeUiState,
    onSwap: () -> Unit,
    onConfirm: () -> Unit,
    onFavorite: () -> Unit,
    onSeal: () -> Unit,
    onTakeout: (TakeoutPlatform) -> Unit,
) {
    val card = state.card ?: return
    val food = card.food
    val pop = remember { Animatable(0f) }
    val context = LocalContext.current
    val animatorScale = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    // 一档两用：
    // - 这一轮第一次出结果（swapCount=0）：给足"弹出来"的劲，缩放 + 上浮 + 轻微回弹；
    // - 「换一个」：高频操作，只做一次很轻的淡入上浮。同一段大动画连看十几遍会烦。
    val firstShow = state.swapCount == 0
    val motionEnabled = animatorScale != 0f
    LaunchedEffect(food.id) {
        if (animatorScale == 0f) {
            pop.snapTo(1f)
            return@LaunchedEffect
        }
        if (firstShow) {
            pop.snapTo(0f)
            pop.animateTo(
                1f,
                spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            )
        } else {
            pop.snapTo(0.55f)
            pop.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
    }

    FanfanCard(
        shape = RoundedCornerShape(AppShape.LG),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = pop.value
                if (animatorScale == 0f) {
                    scaleX = 1f
                    scaleY = 1f
                    alpha = 1f
                    translationY = 0f
                } else {
                    // 0.86 起跳、弹簧过冲时略大于 1，这一下"顶"才是弹出来的手感。
                    val s = 0.86f + 0.14f * p.coerceIn(0f, 1.06f)
                    scaleX = s
                    scaleY = s
                    translationY = (1f - p.coerceIn(0f, 1f)) * 32.dp.toPx()
                    alpha = (p * 1.8f).coerceIn(0f, 1f)
                }
            },
    ) {
        Column {
            // 有封面才占这块高度：封面贴卡片顶边，顶角跟着卡片圆角，不留内边距空槽.
            if (!food.coverUri.isNullOrBlank()) {
                FoodCoverImage(
                    coverUri = food.coverUri,
                    name = food.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(topStart = AppShape.LG, topEnd = AppShape.LG))
                        .reveal(pop, 0, motionEnabled),
                    category = food.category,
                    sampleTargetDp = 180.dp,
                )
                Spacer(Modifier.height(16.dp))
            } else {
                Spacer(Modifier.height(24.dp))
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
            // 签面抬头：左侧「这一味」+ 右侧手账印章小贴纸「味签」
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.meayu.fanfan.ui.common.SwirlMark(
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = Copy.RESULT_TASTE_LABEL,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(1.2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                        .graphicsLayer { rotationZ = 6f }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = Copy.HOME_GREETING_EMPTY,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = com.meayu.fanfan.ui.theme.FanfanFonts.Display,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))

            Text(
                text = food.name,
                style = MaterialTheme.typography.displaySmall,
                fontSize = if (food.name.length > 8) 24.sp else 28.sp,
                modifier = Modifier.reveal(pop, 1, motionEnabled),
            )
            Spacer(Modifier.height(10.dp))
            // 元信息从一句话改成 chips：分类/价格/辣度各一格，一眼能扫。
            // 非交互 Surface，避免 AssistChip(enabled=false) 被读作禁用。
            Row(
                modifier = Modifier.reveal(pop, 2, motionEnabled),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InfoChip(
                    if (food.kind == FoodKind.BRAND) "${food.category} · ${Copy.BRAND_LABEL}" else food.category,
                )
                InfoChip(PriceLevel.label(food.priceLevel))
                val spicyLevel = food.spicy
                InfoChip(
                    text = SpicyLevel.label(spicyLevel),
                    leading = { SpicyFlames(level = spicyLevel) },
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = state.reasonText,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.reveal(pop, 3, motionEnabled),
            )

            Spacer(Modifier.height(12.dp))
            state.teaseText?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(18.dp))
            // 主操作独占一行：竖屏下四个控件挤一行会把"就这个"压成两行
            com.meayu.fanfan.ui.common.GlassButton(
                text = Copy.DECIDE_THIS,
                onClick = onConfirm,
                modifier = Modifier
                    .reveal(pop, 5, motionEnabled)
                    .fillMaxWidth(),
                height = 50.dp,
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().reveal(pop, 6, motionEnabled),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                com.meayu.fanfan.ui.common.GlassButton(
                    text = Copy.SWAP_ONE,
                    onClick = onSwap,
                    style = com.meayu.fanfan.ui.common.GlassButtonStyle.Neutral,
                    height = 40.dp,
                )
                Spacer(Modifier.weight(1f))
                // 收藏 / 封印降为图标按钮：和主按钮「就它了」同一行的视觉权重让位；
                // 封印是永久操作，点之前仍弹二次确认，contentDescription 带文案。
                com.meayu.fanfan.ui.common.GlassIconButton(
                    onClick = onFavorite,
                    size = 40.dp,
                    tint = if (food.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Icon(
                        imageVector = if (food.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (food.isFavorite) Copy.FAVORITE_DONE else Copy.FAVORITE,
                        tint = if (food.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                com.meayu.fanfan.ui.common.GlassIconButton(
                    onClick = onSeal,
                    size = 40.dp,
                    tint = MaterialTheme.colorScheme.error,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = Copy.SEAL,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            // 外卖入口（0.9.4 起）：一个“外卖搜一下”不够，三个平台都展开，
            // 各占一格等宽，窄屏也不会被挤掉；确认页不放，只放在结果卡上。
            Text(
                text = Copy.TAKEOUT_TITLE,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().reveal(pop, 7, motionEnabled),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                com.meayu.fanfan.ui.common.GlassButton(
                    text = Copy.TAKEOUT_MEITUAN,
                    onClick = { onTakeout(TakeoutPlatform.MEITUAN) },
                    modifier = Modifier.weight(1f),
                    style = com.meayu.fanfan.ui.common.GlassButtonStyle.Neutral,
                    height = 40.dp,
                    icon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
                com.meayu.fanfan.ui.common.GlassButton(
                    text = Copy.TAKEOUT_JD,
                    onClick = { onTakeout(TakeoutPlatform.JD) },
                    modifier = Modifier.weight(1f),
                    style = com.meayu.fanfan.ui.common.GlassButtonStyle.Neutral,
                    height = 40.dp,
                    icon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
                com.meayu.fanfan.ui.common.GlassButton(
                    text = Copy.TAKEOUT_SHANGOU,
                    onClick = { onTakeout(TakeoutPlatform.SHANGOU) },
                    modifier = Modifier.weight(1f),
                    style = com.meayu.fanfan.ui.common.GlassButtonStyle.Neutral,
                    height = 40.dp,
                    icon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
            }
            Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/**
 * 卡片内部的分段出现：跟外层弹簧共用同一个进度，按 [index] 依次抬起 8dp。
 * 用进度阈值而不是固定延时——外层是 spring，没有确定时长，这样无论弹簧快慢，
 * 段与段之间的先后顺序都不变。读进度写在 graphicsLayer 里，只触发重绘，不触发重组。
 */
private fun Modifier.reveal(anim: Animatable<Float, *>, index: Int, enabled: Boolean): Modifier =
    graphicsLayer {
        if (!enabled) {
            alpha = 1f
            return@graphicsLayer
        }
        val p = anim.value
        val start = 0.10f + index * 0.09f
        val t = ((p - start) / 0.32f).coerceIn(0f, 1f)
        alpha = t
        translationY = (1f - t) * AppMotion.RISE_DP.dp.toPx()
    }

@Composable
private fun ConfirmedPanel(
    state: HomeUiState,
    onRate: (Int) -> Unit,
    onLater: () -> Unit,
) {
    val confirmAnim = remember { Animatable(0f) }
    val context = LocalContext.current
    val confirmScale = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }
    LaunchedEffect(state.confirmedRecordId) {
        if (confirmScale == 0f) {
            confirmAnim.snapTo(1f)
        } else {
            confirmAnim.snapTo(0f)
            confirmAnim.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }
    FanfanCard(modifier = Modifier.fillMaxWidth()) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = confirmAnim.value
                if (confirmScale == 0f) {
                    scaleX = 1f
                    scaleY = 1f
                    alpha = 1f
                } else {
                    val s = 0.95f + 0.05f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
            }
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = Copy.CONFIRMED_TEXT,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        state.confirmedFood?.let { food ->
            if (!food.coverUri.isNullOrBlank()) {
                FoodCoverImage(
                    coverUri = food.coverUri,
                    name = food.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(140.dp)
                        .clip(RoundedCornerShape(AppShape.LG)),
                    category = food.category,
                    sampleTargetDp = 140.dp,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        Text(
            text = state.confirmedFood?.name ?: "",
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = Copy.RATE_PROMPT,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        val tones = com.meayu.fanfan.ui.theme.ratingTones(
            MaterialTheme.colorScheme.background.luminance() < 0.5f,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RatingAction(Copy.RATING_GOOD, tones.good) { onRate(RatingValue.GOOD) }
            RatingAction(Copy.RATING_SOSO, tones.soso) { onRate(RatingValue.SOSO) }
            RatingAction(Copy.RATING_NEVER, tones.never) { onRate(RatingValue.NEVER) }
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onLater) { Text(Copy.LATER) }
        Spacer(Modifier.height(8.dp))
        // 下半屏留白要有构图：放一支抽中的签条（紧凑版）收尾
        com.meayu.fanfan.ui.common.SingleStickHero()
    }
    }
}

/** 抽签等待态：签条轻晃 + 漩涡转动，点一下跳过（600ms 后自动进入 REVEALED）。 */
@Composable
private fun SignShufflePanel(onSkip: () -> Unit) {
    val reduceMotion = com.meayu.fanfan.ui.common.LocalReduceMotion.current
    FanfanCard(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !reduceMotion, onClick = onSkip)
                .padding(vertical = 40.dp),
            contentAlignment = Alignment.Center,
        ) {
            com.meayu.fanfan.ui.common.SignShuffleHero()
        }
    }
}

/** 评价三态的语义色药丸：青绿=好吃 / 琥珀=一般 / 砖红=不想再吃（48dp 高，整块可点）。 */
@Composable
private fun RatingAction(
    label: String,
    tone: com.meayu.fanfan.ui.theme.RatingTone,
    onClick: () -> Unit,
) {
    val shape = AppShape.Capsule
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(shape)
            .background(tone.container)
            .border(1.5.dp, tone.border, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = tone.fg,
            modifier = Modifier.padding(horizontal = 14.dp),
        )
    }
}
