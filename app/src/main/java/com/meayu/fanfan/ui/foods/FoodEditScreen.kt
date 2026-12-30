package com.meayu.fanfan.ui.foods

import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.ui.common.TicketActionButton
import com.meayu.fanfan.ui.common.StampActionButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.meayu.fanfan.ui.common.FanfanSwitch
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.CATEGORIES
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.MealBits
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.domain.SpicyLevel
import com.meayu.fanfan.domain.TAG_SUGGESTIONS
import com.meayu.fanfan.ui.common.FanfanCard
import com.meayu.fanfan.ui.common.FoodCoverImage
import com.meayu.fanfan.ui.common.GlassButton
import com.meayu.fanfan.ui.common.GlassButtonStyle
import com.meayu.fanfan.ui.common.GlassDialog
import com.meayu.fanfan.ui.common.GlassField
import com.meayu.fanfan.ui.common.GlassIconButton
import com.meayu.fanfan.ui.common.GlassTopBar
import com.meayu.fanfan.ui.common.SectionLabel
import com.meayu.fanfan.ui.common.SelectedChip
import com.meayu.fanfan.ui.common.glassBackdropSource
import com.meayu.fanfan.ui.common.rememberGlassBackdrop
import com.meayu.fanfan.ui.common.showFeedbackSnackbar
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.common.GlassTokens
import com.meayu.fanfan.ui.LocalSnackbarHostState

@Composable
fun FoodEditScreen(
    foodId: Long,
    onBack: () -> Unit,
    prefillName: String = "",
    vm: FoodEditViewModel = viewModel(),
) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val done by vm.done.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHostState.current
    var tagInput by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setCoverImage(uri)
    }
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current

    // prefillName：外部 App 分享进来的菜名（1.3.4），只对新增页（foodId <= 0）生效
    LaunchedEffect(foodId, prefillName) { vm.load(foodId, prefillName) }
    // 进入页面时别让某个输入框抢焦点把视图拽下去
    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        scrollState.scrollTo(0)
    }
    LaunchedEffect(done) { if (done) onBack() }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showFeedbackSnackbar(it)
            vm.consumeMessage()
        }
    }

    val backdrop = rememberGlassBackdrop()
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
        ) { inner ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .glassBackdropSource(backdrop)
                    .verticalScroll(scrollState)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp + GlassTokens.TOP_BAR_HEIGHT,
                        bottom = 24.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FormSection {
                    GlassField(
                        value = draft.name,
                        onValueChange = vm::setName,
                        label = { Text(Copy.FOOD_NAME_LABEL) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val cover = draft.coverUri
                        if (!cover.isNullOrBlank()) {
                            FoodCoverImage(
                                coverUri = cover,
                                name = draft.name.ifBlank { Copy.COVER_TITLE },
                                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(AppShape.SM)),
                                category = draft.category,
                                sampleTargetDp = 72.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column {
                            GlassButton(
                                text = if (cover.isNullOrBlank()) Copy.SELECT_COVER else Copy.CHANGE_COVER,
                                onClick = { coverPicker.launch("image/*") },
                                style = GlassButtonStyle.Neutral,
                                height = 44.dp,
                            )
                            if (!cover.isNullOrBlank()) {
                                TextButton(onClick = { vm.clearCover() }) { Text(Copy.REMOVE_COVER) }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = Copy.COVER_HINT,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                FormSection(Copy.CATEGORY_TITLE) {
                    // 分类/餐次/标签全部折行显示，不再横向裁掉最后一个选项。
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CATEGORIES.forEach { category ->
                            SelectedChip(
                                selected = draft.category == category,
                                onClick = { vm.setCategory(category) },
                                label = category,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SectionLabel(Copy.MEAL_TYPES_TITLE)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectedChip(
                            selected = draft.mealTypes == MealBits.NONE,
                            onClick = { vm.setMealTypes(MealBits.NONE) },
                            label = Copy.MEAL_ANY,
                        )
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
                    Spacer(Modifier.height(12.dp))
                    SectionLabel(Copy.FOOD_KIND_TITLE)
                    Spacer(Modifier.height(8.dp))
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
                }

                FormSection(Copy.TAGS_AND_TASTE_TITLE) {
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
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = {
                            vm.addTag(tagInput)
                            tagInput = ""
                        }) { Text(Copy.ADD) }
                    }
                    if (draft.tags.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            draft.tags.forEach { tag ->
                                SelectedChip(
                                    selected = true,
                                    onClick = { vm.removeTag(tag) },
                                    label = "$tag ✕",
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TAG_SUGGESTIONS.forEach { tag ->
                            SelectedChip(
                                selected = false,
                                onClick = { vm.addTag(tag) },
                                label = "+ $tag",
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(Copy.SPICY_TITLE, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(0, 1, 2, 3).forEach { level ->
                            SelectedChip(
                                selected = draft.spicy == level,
                                onClick = { vm.setSpicy(level) },
                                label = SpicyLevel.label(level),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(Copy.PRICE_TITLE, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(1, 2, 3).forEach { level ->
                            SelectedChip(
                                selected = draft.priceLevel == level,
                                onClick = { vm.setPrice(level) },
                                label = PriceLevel.label(level),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                FormSection {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(Copy.FAVORITE, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        FanfanSwitch(
                            checked = draft.isFavorite,
                            onCheckedChange = { vm.toggleFavorite() },
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(Copy.SEAL_SWITCH_LABEL, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                Copy.SEAL_SWITCH_DESC,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FanfanSwitch(
                            checked = draft.isBlocked,
                            onCheckedChange = { vm.toggleBlocked() },
                        )
                    }
                }
            }
        }
        GlassTopBar(
            title = if (draft.id == 0L) Copy.FOOD_ADD_TITLE else Copy.FOOD_EDIT_TITLE,
            onBack = onBack,
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            com.meayu.fanfan.ui.common.StampActionButton(text = Copy.SAVE, onClick = { vm.save() }, height = 38.dp, modifier = Modifier.padding(end = 4.dp))
            if (draft.id != 0L) {
                GlassIconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = Copy.DELETE, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete) {
        GlassDialog(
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
                StampActionButton(
                    text = Copy.DELETE,
                    onClick = {
                        confirmDelete = false
                        vm.delete()
                    },
                    height = 44.dp,
                    danger = true,
                )
            },
            dismissButton = {
                TicketActionButton(
                    text = Copy.CANCEL,
                    onClick = { confirmDelete = false },
                    height = 44.dp,
                )
            },
        )
    }
}

/** 表单分组卡：统一内边距与眉题，取代散落的空格与手写小标题。 */
@Composable
private fun FormSection(
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    FanfanCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                SectionLabel(title)
                Spacer(Modifier.height(8.dp))
            }
            content()
        }
    }
}
