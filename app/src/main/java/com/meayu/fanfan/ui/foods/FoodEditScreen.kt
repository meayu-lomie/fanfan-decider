package com.meayu.fanfan.ui.foods

import androidx.compose.foundation.horizontalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodEditScreen(
    foodId: Long,
    onBack: () -> Unit,
    vm: FoodEditViewModel = viewModel(),
) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val done by vm.done.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(if (draft.id == 0L) "添加食物" else "编辑食物") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    // 保存以前只在页面最底下，长表单要滑到底才能存。
                    // 顶部也放一个保存，名字空时 vm.save 会给提示，不会静默失败。
                    IconButton(onClick = { vm.save() }) {
                        Icon(Icons.Filled.Done, contentDescription = "保存")
                    }
                    if (draft.id != 0L) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除")
                        }
                    }
                },
            )
        },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = vm::setName,
                label = { Text("名字（必填）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))
            SectionTitle("封面")
            if (!draft.coverUri.isNullOrBlank()) {
                FoodCoverImage(
                    coverUri = draft.coverUri,
                    name = draft.name.ifBlank { "封面" },
                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(16.dp)),
                    category = draft.category,
                    sampleTargetDp = 180.dp,
                )
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { coverPicker.launch("image/*") }) {
                    Text(if (draft.coverUri.isNullOrBlank()) "选择封面" else "更换封面")
                }
                if (!draft.coverUri.isNullOrBlank()) {
                    TextButton(onClick = { vm.clearCover() }) { Text("移除封面") }
                }
            }
            Text(
                text = "图片只存在这台手机，不会联网上传；备份是带封面的 zip 包，换设备导入后封面会一起回来，不用重新选图。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            SectionTitle("分类")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CATEGORIES.forEach { category ->
                    FilterChip(
                        selected = draft.category == category,
                        onClick = { vm.setCategory(category) },
                        label = { Text(category) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("适合餐次（不选=不限）")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    MealBits.BREAKFAST to "早餐",
                    MealBits.LUNCH to "午餐",
                    MealBits.DINNER to "晚餐",
                    MealBits.LATE_NIGHT to "夜宵",
                ).forEach { (bit, label) ->
                    FilterChip(
                        selected = (draft.mealTypes and bit) != 0,
                        onClick = { vm.toggleMeal(bit) },
                        label = { Text(label) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("类型")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = draft.kind == FoodKind.DISH,
                    onClick = { vm.setKind(FoodKind.DISH) },
                    label = { Text("菜品") },
                )
                FilterChip(
                    selected = draft.kind == FoodKind.BRAND,
                    onClick = { vm.setKind(FoodKind.BRAND) },
                    label = { Text("店") },
                )
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("标签")
            // 标签只用于搜索：辣不辣看下面辣度档，贵不贵看价格档，打“辣”“便宜”标签不会改变推荐，
            // 这句话以前没写，用户很容易以为标签就是筛选条件。
            Text(
                text = "只用于搜索，辣不辣、贵不贵看下面两档",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text("回车添加") },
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
                }) { Text("添加") }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                draft.tags.forEach { tag ->
                    FilterChip(
                        selected = true,
                        onClick = { vm.removeTag(tag) },
                        label = { Text("$tag ✕") },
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
            SectionTitle("辣度：${SpicyLevel.label(draft.spicy)}")
            Slider(
                value = draft.spicy.toFloat(),
                onValueChange = { vm.setSpicy(it.toInt()) },
                valueRange = 0f..3f,
                steps = 2,
            )

            SectionTitle("价格：${PriceLevel.label(draft.priceLevel)}")
            Slider(
                value = draft.priceLevel.toFloat(),
                onValueChange = { vm.setPrice(it.toInt()) },
                valueRange = 1f..3f,
                steps = 1,
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("收藏", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = draft.isFavorite, onCheckedChange = { vm.toggleFavorite() })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("永久封印", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "永不推荐，但保留历史",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = draft.isBlocked, onCheckedChange = { vm.toggleBlocked() })
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { vm.save() },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("保存") }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除这道菜？") },
            text = {
                Text(
                    if (draft.seedKey != null) {
                        "只是从我的菜单里移除，它的吃饭记录也会一起删除。以后不想再看到它，建议用永久封印。"
                    } else {
                        "删了就找不回来了，它的吃饭记录也会一起删除。"
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.delete()
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("算了") }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(4.dp))
}
