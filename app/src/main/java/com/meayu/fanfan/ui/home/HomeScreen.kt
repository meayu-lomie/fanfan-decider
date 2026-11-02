package com.meayu.fanfan.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.domain.RatingValue
import com.meayu.fanfan.domain.SpicyLevel

@Composable
fun HomeScreen(vm: HomeViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current
    var sealTarget by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(msg)
        vm.consumeMessage()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = "今天吃什么呀，${state.nickname}",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = state.dailyCopy,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            MealSelector(selected = state.mealBit, onSelect = vm::selectMeal)

            Spacer(Modifier.height(8.dp))
            FilterRow(filters = state.filters, onToggle = vm::toggleFilter)

            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                ) {
                    when (state.phase) {
                HomePhase.IDLE -> IdleHint(hasFoods = state.hasFoods)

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
                    onSeal = { sealTarget = state.card?.food?.name },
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
                }
            }

            Spacer(Modifier.height(12.dp))

            if (state.phase == HomePhase.IDLE) {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.decide()
                    },
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(56.dp)
                        .align(Alignment.CenterHorizontally),
                    shape = RoundedCornerShape(28.dp),
                ) {
                    Text("帮我决定", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    // 卡片上点"封印"：永久操作，先确认
    if (sealTarget != null) {
        AlertDialog(
            onDismissRequest = { sealTarget = null },
            title = { Text(Copy.SEAL_CONFIRM_TITLE) },
            text = { Text(Copy.SEAL_CONFIRM_TEXT) },
            confirmButton = {
                TextButton(onClick = {
                    state.card?.food?.let(vm::sealFromCard)
                    sealTarget = null
                }) { Text(Copy.SEAL_CONFIRM_OK) }
            },
            dismissButton = {
                TextButton(onClick = { sealTarget = null }) { Text(Copy.CANCEL) }
            },
        )
    }

    // 评价"不想再吃"后，再问一次要不要永久封印
    if (state.sealAskFood != null) {
        AlertDialog(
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
private fun MealSelector(selected: Int, onSelect: (Int) -> Unit) {
    val meals = listOf(
        MealBits.BREAKFAST to "早餐",
        MealBits.LUNCH to "午餐",
        MealBits.DINNER to "晚餐",
        MealBits.LATE_NIGHT to "夜宵",
        MealBits.NONE to "不限",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        meals.forEach { (bit, label) ->
            FilterChip(
                selected = selected == bit,
                onClick = { onSelect(bit) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun FilterRow(filters: com.meayu.fanfan.domain.FilterSelection, onToggle: (FilterChipType) -> Unit) {
    val chips = listOf(
        FilterChipType.LIGHT to "清淡",
        FilterChipType.SPICY to "能吃辣",
        FilterChipType.CHEAP to "便宜点",
        FilterChipType.ANY to "随便",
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
            FilterChip(
                selected = selected,
                onClick = { onToggle(type) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun IdleHint(hasFoods: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (hasFoods) "点下面那个大按钮\n我给你挑一个" else "菜单还是空的\n先去食物库加几个爱吃的",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
) {
    val card = state.card ?: return
    val food = card.food
    val anim = remember { Animatable(0f) }

    LaunchedEffect(food.id) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = anim.value
                scaleX = 0.9f + 0.1f * p
                scaleY = 0.9f + 0.1f * p
                rotationZ = -2f + 2f * p
                alpha = p
            },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(Modifier.padding(24.dp)) {
            if (food.kind == FoodKind.BRAND) {
                Text(
                    text = "店",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
            }

            Text(
                text = food.name,
                style = MaterialTheme.typography.displaySmall,
                fontSize = if (food.name.length > 8) 28.sp else 34.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = listOf(
                    food.category,
                    PriceLevel.label(food.priceLevel),
                    SpicyLevel.label(food.spicy),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(14.dp))
            Text(text = state.reasonText, style = MaterialTheme.typography.bodyLarge)

            Spacer(Modifier.height(14.dp))
            Text(
                text = "已展示 ${state.shownCount} 个 · 本轮已换 ${state.swapCount} 次",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.teazeText?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(18.dp))
            // 主操作独占一行：竖屏下四个控件挤一行会把"就这个"压成两行
            Button(
                onClick = onConfirm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text("就这个", maxLines = 1, style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onSwap) { Text("换一个", maxLines = 1) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (food.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "收藏",
                        tint = if (food.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onSeal) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "封印",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "就吃这个！",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = state.confirmedFood?.name ?: "",
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "吃完了？说说怎么样",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onRate(RatingValue.GOOD) }) { Text("好吃") }
            OutlinedButton(onClick = { onRate(RatingValue.SOSO) }) { Text("一般") }
            OutlinedButton(onClick = { onRate(RatingValue.NEVER) }) { Text("不想再吃") }
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onLater) { Text(Copy.LATER) }
        Spacer(Modifier.width(0.dp))
    }
}
