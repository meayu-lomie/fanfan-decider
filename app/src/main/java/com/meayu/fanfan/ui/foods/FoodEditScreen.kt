package com.meayu.fanfan.ui.foods

import com.meayu.fanfan.domain.Copy
import androidx.compose.foundation.horizontalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.CATEGORIES
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.domain.SpicyLevel
import com.meayu.fanfan.domain.TAG_SUGGESTIONS
import com.meayu.fanfan.ui.common.FoodCoverImage
import com.meayu.fanfan.ui.common.glassBackdropSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.common.SelectedChip
import com.meayu.fanfan.ui.common.GlassField

@Composable
fun FoodEditScreen(
    foodId: Long,
    onBack: () -> Unit,
    vm: FoodEditViewModel = viewModel(),
) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val done by vm.done.collectAsStateWithLifecycle()
    // 提示条统一走根部玻璃宿主
    val snackbar = com.meayu.fanfan.ui.LocalSnackbarHostState.current
    var tagInput by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setCoverImage(uri)
    }
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(foodId) { vm.load(foodId) }
    // 进入页面时别让某个输入框抢焦点把视图拽下去
    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        scrollState.scrollTo(0)
    }
    LaunchedEffect(done) { if (done) onBack() }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val backdrop = com.meayu.fanfan.ui.common.rememberGlassBackdrop()
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
        ) { inner ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
                    // 表单滚到玻璃顶栏底下，顶栏才有东西可透
                    .glassBackdropSource(backdrop)
                    .verticalScroll(scrollState)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp + com.meayu.fanfan.ui.common.GlassTokens.TOP_BAR_HEIGHT,
                        bottom = 12.dp,
                    ),
            ) {
            GlassField(
                value = draft.name,
                onValueChange = vm::setName,
                label = { Text(Copy.FOOD_NAME_LABEL) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))
            SectionTitle(Copy.COVER_TITLE)
            if (!draft.coverUri.isNullOrBlank()) {
                FoodCoverImage(
                    coverUri = draft.coverUri,
                    name = draft.name.ifBlank { Copy.COVER_TITLE },
                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(AppShape.LG)),
                    category = draft.category,
                    sampleTargetDp = 180.dp,
                )
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.meayu.fanfan.ui.common.GlassButton(
                    text = if (draft.coverUri.isNullOrBlank()) Copy.SELECT_COVER else Copy.CHANGE_COVER,
                    onClick = { coverPicker.launch("image/*") },
                    style = com.meayu.fanfan.ui.common.GlassButtonStyle.Neutral,
                    height = 44.dp,
                )
                if (!draft.coverUri.isNullOrBlank()) {
                    TextButton(onClick = { vm.clearCover() }) { Text(Copy.REMOVE_COVER) }
                }
            }
            Text(
                text = Copy.COVER_HINT,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            SectionTitle(Copy.CATEGORY_TITLE)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CATEGORIES.forEach { category ->
                    SelectedChip(
                        selected = draft.category == category,
                        onClick = { vm.setCategory(category) },
                        label = category,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle(Copy.MEAL_TYPES_TITLE)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    MealBits.BREAKFAST to Copy.MEAL_BREAKFAST,
                    MealBits.LUNCH to Copy.MEAL_LUNCH,
                    MealBits.DINNER to Copy.MEAL_DINNER,
                    MealBits.LATE_NIGHT to Copy.MEAL_LATE_NIGHT,
                ).forEach { (bit, label) ->
                    SelectedChip(
                        selected = (draft.mealTypes and bit) != 0,
                        onClick = { vm.toggleMeal(bit) },
                        label = label,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle(Copy.FOOD_KIND_TITLE)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectedChip(
                    selected = draft.kind == FoodKind.DISH,
                    onClick = { vm.setKind(FoodKind.DISH) },
                    label = Copy.FOOD_KIND_DISH,
                )
                SelectedChip(
                    selected = draft.kind == FoodKind.BRAND,
                    onClick = { vm.setKind(FoodKind.BRAND) },
                    label = Copy.BRAND_LABEL,
                )
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle(Copy.TAG_TITLE)
            // 标签只用于搜索：辣不辣看下面辣度档，贵不贵看价格档，打“辣”“便宜”标签不会改变推荐，
            // 这句话以前没写，用户很容易以为标签就是筛选条件。
            Text(
                text = Copy.TAG_HINT,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text(Copy.TAG_ADD_LABEL) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        vm.addTag(tagInput)
                        tagInput = ""
                    }),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.padding(horizontal = 6.dp))
                TextButton(onClick = {
                    vm.addTag(tagInput)
                    tagInput = ""
                }) { Text(Copy.ADD) }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                draft.tags.forEach { tag ->
                    SelectedChip(
                        selected = true,
                        onClick = { vm.removeTag(tag) },
                        label = "$tag ✕",
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TAG_SUGGESTIONS.forEach { tag ->
                    TextButton(onClick = { vm.addTag(tag) }) { Text("+ $tag") }
                }
            }

            Spacer(Modifier.height(8.dp))
            SectionTitle(Copy.spicyTitle(SpicyLevel.label(draft.spicy)))
            com.meayu.fanfan.ui.common.FanfanSlider(
                value = draft.spicy.toFloat(),
                onValueChange = { vm.setSpicy(it.toInt()) },
                valueRange = 0f..3f,
                steps = 2,
                modifier = Modifier.semantics { contentDescription = Copy.spicyTitle(SpicyLevel.label(draft.spicy)) },
            )

            SectionTitle(Copy.priceTitle(PriceLevel.label(draft.priceLevel)))
            com.meayu.fanfan.ui.common.FanfanSlider(
                value = draft.priceLevel.toFloat(),
                onValueChange = { vm.setPrice(it.toInt()) },
                valueRange = 1f..3f,
                steps = 1,
                modifier = Modifier.semantics { contentDescription = Copy.priceTitle(PriceLevel.label(draft.priceLevel)) },
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(Copy.FAVORITE, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = draft.isFavorite, onCheckedChange = { vm.toggleFavorite() }, colors = com.meayu.fanfan.ui.common.fanfanSwitchColors())
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(Copy.SEAL_SWITCH_LABEL, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        Copy.SEAL_SWITCH_DESC,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = draft.isBlocked, onCheckedChange = { vm.toggleBlocked() }, colors = com.meayu.fanfan.ui.common.fanfanSwitchColors())
            }

            Spacer(Modifier.height(28.dp))
            }
        }
        com.meayu.fanfan.ui.common.GlassTopBar(
            title = if (draft.id == 0L) Copy.FOOD_ADD_TITLE else Copy.FOOD_EDIT_TITLE,
            onBack = onBack,
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            // 顶栏只留文字「保存」，删除收成图标放最右：主操作与危险操作不再同权重。
            TextButton(onClick = { vm.save() }) {
                Text(Copy.SAVE, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (draft.id != 0L) {
                com.meayu.fanfan.ui.common.GlassIconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = Copy.DELETE, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete) {
        com.meayu.fanfan.ui.common.GlassDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(Copy.DELETE_DISH_TITLE) },
            text = {
                Text(
                    if (draft.seedKey != null) {
                        Copy.DELETE_FOOD_TEXT_KEEP
                    } else {
                        Copy.DELETE_FOOD_TEXT_GONE
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        vm.delete()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text(Copy.DELETE) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(Copy.CANCEL) }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = com.meayu.fanfan.ui.theme.eyebrowStyle(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(4.dp))
}
