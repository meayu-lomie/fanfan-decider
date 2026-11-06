package com.meayu.fanfan.ui.home

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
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
import com.meayu.fanfan.ui.common.FoodCoverImage
import com.meayu.fanfan.ui.common.SpicyFlames
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.TakeoutPlatform
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.domain.RatingValue
import com.meayu.fanfan.domain.SpicyLevel

@Composable
fun HomeScreen(vm: HomeViewModel = viewModel(), onAddFood: () -> Unit = {}, onBrowseFoods: () -> Unit = {}) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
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
        val result = if (state.undoSealFood != null) {
            snackbar.showSnackbar(msg, actionLabel = Copy.UNDO)
        } else {
            snackbar.showSnackbar(msg)
        }
        if (result == SnackbarResult.ActionPerformed) {
            vm.undoSeal()
        } else {
            // 本条提示结束且用户没点撤销时，撤销入口才过期；新消息到来不应提前吃掉它。
            vm.clearUndoSeal()
        }
        vm.consumeMessage()
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbar) { snackbarData ->
                Snackbar(
                    snackbarData = snackbarData,
                    shape = RoundedCornerShape(14.dp),
                )
            }
        },
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
    ) { inner ->
        // 0.9.11 起整页滚动：以前只有结果卡那块 Box（weight=1f）内部滚动，
        // 上面标题、餐次、筛选固定占高，卡片一高（带封面 + 外卖三按钮）底部就容易被挤出可视区，
        // 而且居中的滚动列在内容超高时首尾都可能被裁。整页滚动后，卡片从上往下排，
        // 滑到底一定能看到外卖按钮，不再依赖小 Box 内部滚动。
        // 滚动状态显式持有：重组/切 tab 回来后保持上次位置，不跳回顶部。
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .verticalScroll(scrollState),
        ) {
            val today = remember { java.time.LocalDate.now() }
            val weekday = remember(today) {
                Copy.WEEKDAY_LABELS[(today.dayOfWeek.value - 1).coerceIn(0, 6)]
            }
            Text(
                text = if (state.nickname.isBlank()) Copy.HOME_GREETING_EMPTY else Copy.homeGreeting(state.nickname),
                style = MaterialTheme.typography.displaySmall,
            )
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
            // 两行小块以前没有标题、长得一模一样，餐次的“不限”和筛选的“随便”
            // 两个重置词并排最容易混：现在各加一行小标题，分组说清楚。
            // 互斥也在分组里说清楚了：清淡和能吃辣同属口味，点一个另一个自动取消。
            Text(
                text = Copy.HOME_MEAL_TITLE,
                style = com.meayu.fanfan.ui.theme.eyebrowStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            MealSelector(selected = state.mealBit, onSelect = vm::selectMeal)

            Spacer(Modifier.height(12.dp))
            Text(
                text = Copy.HOME_FILTER_TITLE,
                style = com.meayu.fanfan.ui.theme.eyebrowStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FilterRow(filters = state.filters, onToggle = vm::toggleFilter)

            // 两个横幅以前各占一张卡，同时出现会把结果区往下顶一截。
            // 现在拼成一张卡：只有一个时只显示那一段，两个都有时中间隔一条线。
            // state 是 by 委托的属性，不能对 state.reminderMeal 做智能转换，先取局部变量。
            val reminderMeal = state.reminderMeal
            val showBackupBanner = state.showBackupBanner && state.phase == HomePhase.IDLE
            val showReminderBanner = reminderMeal != null && state.phase == HomePhase.IDLE
            if (showBackupBanner || showReminderBanner) {
                Spacer(Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        0.5.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        if (showBackupBanner) {
                            Text(
                                text = if (state.backupOverdueDays > 0) Copy.backupOverdueText(state.backupOverdueDays) else Copy.BACKUP_NEVER_TEXT,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(onClick = vm::shareLatestBackup) { Text(Copy.SHARE_LATEST_BACKUP) }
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
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(onClick = vm::decideReminder) { Text(Copy.DECIDE_FOR_ME) }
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
                    onDecide = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.decide()
                    },
                    onBrowse = onBrowseFoods,
                    showStarter = state.showStarter,
                    onImportStarter = vm::importStarter,
                    onSkipStarter = vm::dismissStarter,
                )

                HomePhase.REVEALING, HomePhase.REVEALED -> FoodCard(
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

            if (state.phase == HomePhase.IDLE) {
                Spacer(Modifier.height(16.dp))
                val decideInteraction = remember { MutableInteractionSource() }
                val decidePressed by decideInteraction.collectIsPressedAsState()
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.decide()
                    },
                    interactionSource = decideInteraction,
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(50.dp)
                        .graphicsLayer {
                            val s = if (decidePressed) 0.97f else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .align(Alignment.CenterHorizontally),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(Copy.DECIDE_FOR_ME, style = MaterialTheme.typography.labelLarge)
                }
            }

            // 底部留白：最后一项（结果卡的外卖按钮、确认页的评价按钮）不要贴着底部导航栏。
            Spacer(Modifier.height(16.dp))
        }
    }

    // 卡片上点"封印"：永久操作，先确认
    if (sealTargetFood != null) {
        AlertDialog(
            onDismissRequest = { sealTargetFood = null },
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 0.dp,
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
        AlertDialog(
            onDismissRequest = { vm.answerSeal(false) },
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 0.dp,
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
        shape = RoundedCornerShape(10.dp),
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
private fun PressFilterChip(selected: Boolean, onClick: () -> Unit, label: String) {
    com.meayu.fanfan.ui.common.SelectedChip(
        selected = selected,
        onClick = onClick,
        label = label,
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
        FilterChipType.ANY to Copy.FILTER_ANY,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { (type, label) ->
            val selected = when (type) {
                FilterChipType.LIGHT -> filters.light
                FilterChipType.SPICY -> filters.spicy
                FilterChipType.CHEAP -> filters.cheap
                FilterChipType.ANY -> filters.any
            }
            PressFilterChip(
                selected = selected,
                onClick = { onToggle(type) },
                label = label,
            )
        }
    }
}

@Composable
private fun IdleHint(
    hasFoods: Boolean,
    onAddFood: () -> Unit,
    onDecide: () -> Unit = {},
    onBrowse: () -> Unit = {},
    showStarter: Boolean = false,
    onImportStarter: () -> Unit = {},
    onSkipStarter: () -> Unit = {},
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.05f)
            } else {
                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.62f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(
            0.5.dp,
            if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.07f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
        ),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (hasFoods) Copy.HOME_EMPTY_DECIDE else Copy.HOME_EMPTY_ADD,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!hasFoods) {
                // 菜单空时光给一句提示不够：直接给一个去添加的入口，不用用户自己找食物库。
                Spacer(Modifier.height(16.dp))
                Button(onClick = onAddFood) { Text(Copy.GO_ADD) }
                if (showStarter) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onImportStarter) { Text(Copy.STARTER_TITLE) }
                    Text(
                        text = Copy.STARTER_DESC,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onSkipStarter) { Text(Copy.STARTER_SKIP) }
                }
            } else {
                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(onClick = onDecide) { Text(Copy.QUICK_DECIDE) }
                    TextButton(onClick = onBrowse) { Text(Copy.BROWSE_MENU) }
                }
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
    val anim = remember { Animatable(0f) }
    val context = LocalContext.current
    val animatorScale = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    LaunchedEffect(food.id) {
        // 减少动效：系统把动画比例调到 0 时不做缩放旋转，避免晕眩。
        if (animatorScale == 0f) {
            anim.snapTo(1f)
        } else {
            anim.snapTo(0f)
            anim.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = anim.value
                if (animatorScale == 0f) {
                    scaleX = 1f
                    scaleY = 1f
                    rotationZ = 0f
                    alpha = 1f
                } else {
                    scaleX = 0.92f + 0.08f * p
                    scaleY = 0.92f + 0.08f * p
                    rotationZ = -2f + 2f * p
                    alpha = p
                }
            },
        colors = CardDefaults.cardColors(
            containerColor = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.05f)
            } else {
                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.62f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(
            0.5.dp,
            if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.07f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
        ),
        shape = RoundedCornerShape(14.dp),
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
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                    category = food.category,
                    sampleTargetDp = 180.dp,
                )
                Spacer(Modifier.height(16.dp))
            } else {
                Spacer(Modifier.height(24.dp))
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
            if (food.kind == FoodKind.BRAND) {
                Text(
                    text = Copy.BRAND_LABEL,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
            }

            Text(
                text = food.name,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.5).sp,
                ),
                fontSize = if (food.name.length > 8) 24.sp else 28.sp,
            )
            Spacer(Modifier.height(10.dp))
            // 元信息从一句话改成 chips：分类/价格/辣度各一格，一眼能扫。
            // 非交互 Surface，避免 AssistChip(enabled=false) 被读作禁用。
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InfoChip(food.category)
                InfoChip(PriceLevel.label(food.priceLevel))
                val spicyLevel = food.spicy
                InfoChip(
                    text = SpicyLevel.label(spicyLevel),
                    leading = { SpicyFlames(level = spicyLevel) },
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(text = state.reasonText, style = MaterialTheme.typography.bodyLarge)

            Spacer(Modifier.height(14.dp))
            Text(
                text = Copy.shownCount(state.shownCount, state.swapCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
            val confirmInteraction = remember { MutableInteractionSource() }
            val confirmPressed by confirmInteraction.collectIsPressedAsState()
            Button(
                onClick = onConfirm,
                interactionSource = confirmInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .graphicsLayer {
                        val s = if (confirmPressed) 0.97f else 1f
                        scaleX = s
                        scaleY = s
                    },
            ) {
                Text(Copy.DECIDE_THIS, maxLines = 1, style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(onClick = onSwap) { Text(Copy.SWAP_ONE, maxLines = 1) }
                Spacer(Modifier.weight(1f))
                // 收藏、封印以前只有图标：爱心还好猜，锁根本猜不到是永久封印，
                // 偏偏封印是永久操作。现在图标配文字，点之前就知道自己在干什么。
                TextButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (food.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (food.isFavorite) Copy.FAVORITE_DONE else Copy.FAVORITE,
                        tint = if (food.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (food.isFavorite) Copy.FAVORITE_DONE else Copy.FAVORITE, maxLines = 1)
                }
                TextButton(
                    onClick = onSeal,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = Copy.SEAL,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(Copy.SEAL, maxLines = 1)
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onTakeout(TakeoutPlatform.MEITUAN) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Copy.TAKEOUT_MEITUAN, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onTakeout(TakeoutPlatform.JD) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Copy.TAKEOUT_JD, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onTakeout(TakeoutPlatform.SHANGOU) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Copy.TAKEOUT_SHANGOU, maxLines = 1)
                }
            }
            Spacer(Modifier.height(24.dp))
            }
        }
    }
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
            },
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
                        .clip(RoundedCornerShape(20.dp)),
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onRate(RatingValue.GOOD) }) { Text(Copy.RATING_GOOD) }
            OutlinedButton(onClick = { onRate(RatingValue.SOSO) }) { Text(Copy.RATING_SOSO) }
            OutlinedButton(onClick = { onRate(RatingValue.NEVER) }) { Text(Copy.RATING_NEVER) }
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onLater) { Text(Copy.LATER) }
    }
}
