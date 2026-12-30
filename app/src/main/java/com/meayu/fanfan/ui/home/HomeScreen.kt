package com.meayu.fanfan.ui.home

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.R
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.ui.common.TicketActionButton
import com.meayu.fanfan.ui.common.StampActionButton
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.domain.RatingValue
import com.meayu.fanfan.domain.SpicyLevel
import com.meayu.fanfan.domain.TakeoutPlatform
import com.meayu.fanfan.ui.common.FoodCoverImage
import com.meayu.fanfan.ui.common.GlassButton
import com.meayu.fanfan.ui.common.GlassButtonStyle
import com.meayu.fanfan.ui.common.GlassDialog
import com.meayu.fanfan.ui.common.LocalDockInset
import com.meayu.fanfan.ui.common.LocalReduceMotion
import com.meayu.fanfan.ui.common.SpicyFlames
import com.meayu.fanfan.ui.common.scrollEdgeFade
import com.meayu.fanfan.ui.common.showFeedbackSnackbar
import com.meayu.fanfan.ui.common.showUndoSnackbar
import com.meayu.fanfan.ui.theme.AppMotion
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.theme.FanfanFonts
import com.meayu.fanfan.ui.theme.LocalAppColors
import com.meayu.fanfan.ui.theme.ratingTones
import kotlinx.coroutines.delay
import java.time.LocalDate

/**
 * 首页（1.3.1「日系邮票文具手账」整体重排，概念稿 B）：
 * - 背景为方格手账纸 + 左侧活页装订孔；
 * - 页眉 = 文楷「味签」+ 右上 Caveat 编号 + 底部分隔尺线；
 * - 餐次 = 五张邮票齿形纸票，口味筛选 = 牛皮纸打孔标签条；
 * - 未抽主视觉 = 虚线票纸签筒 + 拉面/饭团邮票拼贴；结果 = 连号票根签纸（邮戳 + 虚线撕票联）。
 * 状态机、动画时长、跳过、触觉、Snackbar 撤销、封印确认全部保留。
 */
@Composable
fun HomeScreen(vm: HomeViewModel = viewModel(), onAddFood: () -> Unit = {}, onBrowseFoods: () -> Unit = {}) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = com.meayu.fanfan.ui.LocalSnackbarHostState.current
    val haptics = LocalHapticFeedback.current
    var sealTargetFood by remember { mutableStateOf<Food?>(null) }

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
                val result = snackbar.showUndoSnackbar(msg, Copy.UNDO)
                if (result == SnackbarResult.ActionPerformed) vm.undoSeal() else vm.clearUndoSeal()
            }
            state.undoRatingRecordId != null -> {
                val result = snackbar.showUndoSnackbar(msg, Copy.UNDO)
                if (result == SnackbarResult.ActionPerformed) vm.undoRating() else vm.clearUndoRating()
            }
            else -> snackbar.showFeedbackSnackbar(msg)
        }
        vm.consumeMessage()
    }

    Scaffold(
        containerColor = Color.Transparent,
    ) { inner ->
        val lazyState = rememberLazyListState()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .journalGridBackground()
                .scrollEdgeFade(enabled = lazyState.firstVisibleItemIndex > 0 || lazyState.firstVisibleItemScrollOffset > 40)
                .padding(start = 36.dp, end = 16.dp),
            state = lazyState,
            contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp + LocalDockInset.current),
        ) {
            item {
                // 左侧活页装订孔（一列沿页边排开的圆孔，不占正文点击区）
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.align(Alignment.TopStart).offset(x = (-25).dp, y = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(52.dp),
                    ) {
                        repeat(7) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape),
                            )
                        }
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        JournalPageHeader(
                            mealBit = state.mealBit,
                            compact = state.phase != HomePhase.IDLE,
                        )

                        Spacer(Modifier.height(12.dp))

                        // 餐次：邮票
                        Text(Copy.HOME_MEAL_TITLE, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(7.dp))
                        StampMealSelector(selected = state.mealBit, onSelect = vm::selectMeal)

                        if (state.phase == HomePhase.IDLE) {
                            Spacer(Modifier.height(14.dp))
                            KraftFilterStrip(filters = state.filters, onToggle = vm::toggleFilter)
                        }

                        // 饭点 / 备份横幅：票根纸条
                        val reminderMeal = state.reminderMeal
                        val showBackupBanner = state.showBackupBanner && state.phase == HomePhase.IDLE
                        val showReminderBanner = reminderMeal != null && state.phase == HomePhase.IDLE
                        if (showBackupBanner || showReminderBanner) {
                            Spacer(Modifier.height(14.dp))
                            ReminderTicketBanner(
                                showBackup = showBackupBanner,
                                backupOverdueDays = state.backupOverdueDays,
                                reminderMeal = reminderMeal,
                                onShare = vm::shareLatestBackup,
                                onDismissBackup = vm::dismissBackupBanner,
                                onDecideReminder = vm::decideReminder,
                                onDismissReminder = vm::dismissReminder,
                            )
                        }

                        Spacer(Modifier.height(if (state.phase == HomePhase.IDLE) 16.dp else 14.dp))

                        when (state.phase) {
                            HomePhase.IDLE -> IdleHint(
                                hasFoods = state.hasFoods,
                                onAddFood = onAddFood,
                                showStarter = state.showStarter,
                                onImportStarter = vm::importStarter,
                                onSkipStarter = vm::dismissStarter,
                            )
                            HomePhase.REVEALING -> SignShufflePanel(onSkip = vm::skipReveal)
                            HomePhase.REVEALED -> TicketResultCard(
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
                            HomePhase.CONFIRMED -> ConfirmedTicketPanel(
                                state = state,
                                onRate = { rating ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    vm.rate(rating)
                                },
                                onLater = vm::later,
                            )
                        }

                        if (state.phase == HomePhase.IDLE && state.hasFoods) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StampPrimaryButton(
                                    text = Copy.DECIDE_FOR_ME,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        vm.decide()
                                    },
                                    modifier = Modifier.weight(1f),
                                    height = 56.dp,
                                )
                                TicketOutlineButton(
                                    text = Copy.BROWSE_MENU,
                                    onClick = onBrowseFoods,
                                    modifier = Modifier.width(102.dp),
                                    height = 56.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (sealTargetFood != null) {
        GlassDialog(
            onDismissRequest = { sealTargetFood = null },
            title = { Text(Copy.SEAL_CONFIRM_TITLE) },
            text = { Text(Copy.SEAL_CONFIRM_TEXT) },
            confirmButton = {
                StampActionButton(
                    text = Copy.SEAL_CONFIRM_OK,
                    onClick = {
                        sealTargetFood?.let(vm::sealFromCard)
                        sealTargetFood = null
                    },
                    height = 44.dp,
                    danger = true,
                )
            },
            dismissButton = {
                TicketActionButton(
                    text = Copy.CANCEL,
                    onClick = { sealTargetFood = null },
                    height = 44.dp,
                )
            },
        )
    }

    if (state.sealAskFood != null) {
        GlassDialog(
            onDismissRequest = { vm.answerSeal(false) },
            title = { Text(Copy.SEAL_AFTER_NEVER_TITLE) },
            text = { Text(Copy.SEAL_AFTER_NEVER_TEXT) },
            confirmButton = {
                StampActionButton(
                    text = Copy.SEAL_CONFIRM_OK,
                    onClick = { vm.answerSeal(true) },
                    height = 44.dp,
                )
            },
            dismissButton = {
                TicketActionButton(
                    text = Copy.CANCEL,
                    onClick = { vm.answerSeal(false) },
                    height = 44.dp,
                )
            },
        )
    }
}

@Composable
private fun JournalPageHeader(mealBit: Int, compact: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    val weekday = remember(today) { Copy.WEEKDAY_LABELS[(today.dayOfWeek.value - 1).coerceIn(0, 6)] }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehindLine(scheme.outline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = Copy.HOME_GREETING_EMPTY,
                fontFamily = FanfanFonts.Display,
                fontSize = if (compact) 32.sp else 40.sp,
                lineHeight = if (compact) 38.sp else 44.sp,
                color = scheme.onBackground,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = Copy.homeJournalNo(today.monthValue, today.dayOfMonth),
                fontFamily = FanfanFonts.Numeric,
                fontSize = 22.sp,
                color = scheme.primary,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = Copy.homeSubtitleLine(Copy.dateLabelText(today.year, today.monthValue, today.dayOfMonth, weekday), Copy.mealLabel(mealBit)),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 7.dp),
        )
    }
}

private fun Modifier.drawBehindLine(color: Color): Modifier =
    this.then(Modifier.drawBehind {
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(0f, size.height),
            end = androidx.compose.ui.geometry.Offset(size.width, size.height),
            strokeWidth = 2.dp.toPx(),
        )
    })

@Composable
private fun ReminderTicketBanner(
    showBackup: Boolean,
    backupOverdueDays: Long,
    reminderMeal: Int?,
    onShare: () -> Unit,
    onDismissBackup: () -> Unit,
    onDecideReminder: () -> Unit,
    onDismissReminder: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bg = if (scheme.background.luminance() < 0.5f) JournalPaper.kraftDark else JournalPaper.kraftLight
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(bg)
            .border(1.dp, scheme.outline.copy(alpha = 0.4f), RoundedCornerShape(2.dp))
            .padding(12.dp),
    ) {
        if (showBackup) {
            Text(
                text = if (backupOverdueDays > 0) Copy.backupOverdueText(backupOverdueDays) else Copy.BACKUP_NEVER_TEXT,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(text = Copy.SHARE_LATEST_BACKUP, onClick = onShare, height = 40.dp)
                TextButton(onClick = onDismissBackup) { Text(Copy.LATER) }
            }
        }
        if (showBackup && reminderMeal != null) {
            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.HorizontalDivider(color = scheme.outlineVariant)
            Spacer(Modifier.height(10.dp))
        }
        if (reminderMeal != null) {
            Text(text = Copy.reminderText(Copy.mealLabel(reminderMeal)), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(text = Copy.reminderDecideText(Copy.mealLabel(reminderMeal)), onClick = onDecideReminder, height = 40.dp)
                TextButton(onClick = onDismissReminder) { Text(Copy.LATER) }
            }
        }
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
    val scheme = MaterialTheme.colorScheme
    if (hasFoods) {
        StampCollageHero(modifier = Modifier.fillMaxWidth())
        return
    }
    // 空菜单票纸卡
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(2.dp), clip = false, ambientColor = LocalAppColors.current.shadowTint, spotColor = LocalAppColors.current.shadowTint)
            .clip(RoundedCornerShape(2.dp))
            .background(paperBgTicket()),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ImageSticker(R.drawable.sticker_cup, height = 132.dp)
            Spacer(Modifier.height(12.dp))
            Text(
                text = Copy.HOME_EMPTY_ADD,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(14.dp))
            StampPrimaryButton(text = Copy.GO_ADD, onClick = onAddFood, height = 48.dp, modifier = Modifier.fillMaxWidth(0.7f))
            if (showStarter) {
                Spacer(Modifier.height(12.dp))
                Text(text = Copy.STARTER_DESC, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onImportStarter) { Text(Copy.STARTER_TITLE) }
                TextButton(onClick = onSkipStarter) { Text(Copy.STARTER_SKIP) }
            }
        }
    }
}

@Composable
private fun paperBgTicket(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) JournalPaper.ticketDark else JournalPaper.ticketLight

/** 抽中结果：连号票根签纸。 */
@Composable
private fun TicketResultCard(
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
    val firstShow = state.swapCount == 0
    val motionEnabled = animatorScale != 0f
    LaunchedEffect(food.id) {
        if (animatorScale == 0f) {
            pop.snapTo(1f)
            return@LaunchedEffect
        }
        if (firstShow) {
            pop.snapTo(0f)
            pop.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        } else {
            pop.snapTo(0.55f)
            pop.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
    }

    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val paper = paperBgTicket()
    val dashCol = if (dark) JournalPaper.kraftLineDark else JournalPaper.kraftLineLight
    val today = remember { LocalDate.now() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = pop.value
                if (!motionEnabled) {
                    scaleX = 1f; scaleY = 1f; alpha = 1f; translationY = 0f
                } else {
                    val s = 0.88f + 0.12f * p.coerceIn(0f, 1.06f)
                    scaleX = s; scaleY = s
                    translationY = (1f - p.coerceIn(0f, 1f)) * 28.dp.toPx()
                    alpha = (p * 1.8f).coerceIn(0f, 1f)
                }
            }
            .shadow(5.dp, RoundedCornerShape(2.dp), clip = false, ambientColor = LocalAppColors.current.shadowTint, spotColor = LocalAppColors.current.shadowTint)
            .clip(RoundedCornerShape(2.dp))
            .background(paper)
            .border(1.2.dp, dashCol, RoundedCornerShape(2.dp)),
    ) {
        // 票头牛皮纸横联：「这一味」 + 连号
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (dark) JournalPaper.kraftDark else JournalPaper.kraftLight)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = Copy.RESULT_TASTE_LABEL,
                fontFamily = FanfanFonts.Display,
                fontSize = 17.sp,
                color = scheme.onSurface,
            )
            Text(
                text = Copy.resultTicketNo(today.monthValue, today.dayOfMonth),
                fontFamily = FanfanFonts.Numeric,
                fontSize = 20.sp,
                color = scheme.onSurfaceVariant,
            )
        }
        // 票头下分隔虚线
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).dashedLine(dashCol))

        // 签面主体（横线纸）
        Box(modifier = Modifier.fillMaxWidth().then(horizontalRulePaper(paper, dashCol))) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    text = Copy.resultDateMeal(today.monthValue, today.dayOfMonth, Copy.mealLabel(state.mealBit)),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.reveal(pop, 0, motionEnabled),
                )
                Spacer(Modifier.height(2.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = food.name,
                        style = MaterialTheme.typography.displaySmall,
                        fontSize = if (food.name.length > 8) 24.sp else if (food.name.length > 5) 34.sp else 42.sp,
                        lineHeight = 48.sp,
                        fontFamily = FanfanFonts.Display,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f).reveal(pop, 1, motionEnabled),
                    )
                    Spacer(Modifier.width(6.dp))
                    PostmarkSeal(today.monthValue, today.dayOfMonth, modifier = Modifier.size(84.dp).reveal(pop, 2, motionEnabled))
                }

                if (!food.coverUri.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    FoodCoverImage(
                        coverUri = food.coverUri,
                        name = food.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .reveal(pop, 2, motionEnabled),
                        category = food.category,
                        sampleTargetDp = 148.dp,
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.reveal(pop, 3, motionEnabled),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TicketKraftTag(if (food.kind == FoodKind.BRAND) "${food.category}·${Copy.BRAND_LABEL}" else food.category, pink = true)
                    TicketKraftTag(PriceLevel.label(food.priceLevel), pink = false)
                    TicketKraftTag(SpicyLevel.label(food.spicy), pink = false, showFlame = food.spicy > 0)
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = state.reasonText,
                    fontFamily = FanfanFonts.Display,
                    fontSize = 21.sp,
                    lineHeight = 28.sp,
                    color = scheme.onSurface,
                    modifier = Modifier.reveal(pop, 4, motionEnabled),
                )
                state.teaseText?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, color = scheme.primary)
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().reveal(pop, 5, motionEnabled),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 收藏/封印：保留原图标按钮语义，用无框纸面小图标（不抢主按钮）
                    Icon(
                        imageVector = if (food.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (food.isFavorite) Copy.FAVORITE_DONE else Copy.FAVORITE,
                        tint = if (food.isFavorite) scheme.primary else scheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onFavorite),
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = Copy.SEAL,
                        tint = scheme.error,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onSeal),
                    )
                }
            }
            // 右下配菜小贴纸（不与文字重叠：贴在理由行右侧留白处，或仅放小尺寸）
            // 为防文字长时遮挡，只在票头右侧放一枚小邮票标签，避开正文区
        }

        // 撕票联（虚线分隔）
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).dashedLine(dashCol))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (dark) JournalPaper.ticketInnerDark else JournalPaper.ticketInnerLight)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StampPrimaryButton(
                    text = Copy.DECIDE_THIS,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f).reveal(pop, 5, motionEnabled),
                    height = 52.dp,
                )
                TicketOutlineButton(
                    text = Copy.SWAP_ONE,
                    onClick = onSwap,
                    modifier = Modifier.width(118.dp).reveal(pop, 6, motionEnabled),
                    height = 52.dp,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().reveal(pop, 7, motionEnabled),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = Copy.TAKEOUT_TITLE, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                TakeoutTicketChip(Copy.TAKEOUT_MEITUAN) { onTakeout(TakeoutPlatform.MEITUAN) }
                TakeoutTicketChip(Copy.TAKEOUT_JD) { onTakeout(TakeoutPlatform.JD) }
                TakeoutTicketChip(Copy.TAKEOUT_SHANGOU) { onTakeout(TakeoutPlatform.SHANGOU) }
            }
        }
    }
}

@Composable
private fun TicketKraftTag(text: String, pink: Boolean, showFlame: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (pink) scheme.primaryContainer else (if (dark) JournalPaper.kraftDark else JournalPaper.kraftLight))
            .border(
                1.dp,
                if (pink) scheme.primary else (if (dark) JournalPaper.kraftLineDark else JournalPaper.kraftLineLight),
                RoundedCornerShape(2.dp),
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (showFlame) SpicyFlames(1)
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (pink) scheme.onPrimaryContainer else scheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun TakeoutTicketChip(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val lineCol = if (scheme.background.luminance() < 0.5f) JournalPaper.kraftLineDark else JournalPaper.kraftLineLight
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp, max = 44.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(scheme.surface)
            .dashedBox(lineCol)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
    }
}

private fun Modifier.dashedLine(color: Color): Modifier = drawBehind {
    val p = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
    drawLine(color = color, start = androidx.compose.ui.geometry.Offset(0f, size.height / 2f), end = androidx.compose.ui.geometry.Offset(size.width, size.height / 2f), strokeWidth = size.height.coerceAtLeast(2f), pathEffect = p)
}

private fun Modifier.dashedBox(color: Color): Modifier = drawBehind {
    val p = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
    val inset = 1.2.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
        size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        style = Stroke(width = 1.4.dp.toPx(), pathEffect = p),
    )
}

@Composable
private fun horizontalRulePaper(paper: Color, line: Color): Modifier =
    Modifier.background(paper).drawBehind {
        val step = 28.dp.toPx()
        var y = step * 1.5f
        val c = line.copy(alpha = 0.45f)
        while (y < size.height) {
            drawLine(color = c, start = androidx.compose.ui.geometry.Offset(0f, y), end = androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
    }

private fun Modifier.reveal(anim: Animatable<Float, *>, index: Int, enabled: Boolean): Modifier =
    graphicsLayer {
        if (!enabled) {
            alpha = 1f
            return@graphicsLayer
        }
        val p = anim.value
        val start = 0.10f + index * 0.08f
        val t = ((p - start) / 0.32f).coerceIn(0f, 1f)
        alpha = t
        translationY = (1f - t) * AppMotion.RISE_DP.dp.toPx()
    }

/** 确认页：盖章记录票（保留评价三态与稍后按钮、弹入动效）。 */
@Composable
private fun ConfirmedTicketPanel(
    state: HomeUiState,
    onRate: (Int) -> Unit,
    onLater: () -> Unit,
) {
    val confirmAnim = remember { Animatable(0f) }
    val context = LocalContext.current
    val animatorScale = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }
    LaunchedEffect(state.confirmedRecordId) {
        if (animatorScale == 0f) confirmAnim.snapTo(1f)
        else {
            confirmAnim.snapTo(0f)
            confirmAnim.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
        }
    }
    val scheme = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = confirmAnim.value
                if (animatorScale == 0f) { alpha = 1f } else {
                    scaleX = 0.95f + 0.05f * p; scaleY = scaleX; alpha = p
                }
            }
            .clip(RoundedCornerShape(2.dp))
            .background(paperBgTicket())
            .border(1.2.dp, JournalPaper.kraftLineLight, RoundedCornerShape(2.dp))
            .padding(horizontal = 16.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = Copy.CONFIRMED_TEXT, fontFamily = FanfanFonts.Display, fontSize = 24.sp, color = scheme.primary)
        Spacer(Modifier.height(8.dp))
        state.confirmedFood?.let { food ->
            if (!food.coverUri.isNullOrBlank()) {
                FoodCoverImage(
                    coverUri = food.coverUri,
                    name = food.name,
                    modifier = Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(2.dp)),
                    category = food.category,
                    sampleTargetDp = 132.dp,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        Text(text = state.confirmedFood?.name ?: "", fontFamily = FanfanFonts.Display, fontSize = 34.sp, color = scheme.onSurface, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Box(modifier = Modifier.size(88.dp).rotate(-10f), contentAlignment = Alignment.Center) {
            PostmarkSeal(today.monthValue, today.dayOfMonth, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(16.dp))
        Text(text = Copy.RATE_PROMPT, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        val tones = ratingTones(scheme.background.luminance() < 0.5f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RatingAction(Copy.RATING_GOOD, tones.good) { onRate(RatingValue.GOOD) }
            RatingAction(Copy.RATING_SOSO, tones.soso) { onRate(RatingValue.SOSO) }
            RatingAction(Copy.RATING_NEVER, tones.never) { onRate(RatingValue.NEVER) }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onLater) { Text(Copy.LATER) }
        ImageSticker(R.drawable.sticker_onigiri, height = 88.dp)
    }
}

/** 抽签等待态：保留摇签时长与跳过逻辑（卡片换邮票纸底）。 */
@Composable
private fun SignShufflePanel(onSkip: () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(paperBgTicket())
            .border(1.dp, JournalPaper.kraftLineLight, RoundedCornerShape(2.dp))
            .clickable(enabled = !reduceMotion, onClick = onSkip)
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        com.meayu.fanfan.ui.common.SignShuffleHero()
    }
}

@Composable
private fun RatingAction(
    label: String,
    tone: com.meayu.fanfan.ui.theme.RatingTone,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(shape)
            .background(tone.container)
            .border(2.dp, tone.border, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = tone.fg,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}
