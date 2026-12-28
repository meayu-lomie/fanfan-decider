package com.meayu.fanfan.ui.kitchen

import com.meayu.fanfan.ui.common.showFeedbackSnackbar

import com.meayu.fanfan.domain.Copy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.KitchenChef
import com.meayu.fanfan.domain.KitchenDifficulty
import com.meayu.fanfan.ui.common.glassBackdropSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.meayu.fanfan.ui.common.SelectedChip
import com.meayu.fanfan.ui.common.GlassField

/**
 * 小厨房编辑页（0.9.7 起）：
 * 食材和做法都是一行一条的多行文本框，不做增删行控件——
 * 做饭时复制粘贴菜谱最方便，行控件反而碍事。空行保存时自动去掉。
 */
@Composable
fun KitchenEditScreen(
    dishId: Long,
    onBack: () -> Unit,
    vm: KitchenEditViewModel = viewModel(),
) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val done by vm.done.collectAsStateWithLifecycle()
    // 提示条统一走根部玻璃宿主
    val snackbarHostState = com.meayu.fanfan.ui.LocalSnackbarHostState.current
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(dishId) { vm.load(dishId) }
    LaunchedEffect(done) { if (done) onBack() }
    LaunchedEffect(message) {
        val msg = message ?: return@LaunchedEffect
        snackbarHostState.showFeedbackSnackbar(msg)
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
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = com.meayu.fanfan.ui.common.GlassTokens.TOP_BAR_HEIGHT,
                        bottom = 16.dp,
                    )
                    .verticalScroll(rememberScrollState()),
            ) {
            GlassField(
                value = draft.name,
                onValueChange = vm::setName,
                label = { Text(Copy.CLIP_LABEL_DISH) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))
            Text(text = Copy.WHO_COOKS, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    KitchenChef.ME to Copy.CHEF_ME,
                    KitchenChef.PARTNER to Copy.CHEF_PARTNER,
                    KitchenChef.BOTH to Copy.CHEF_BOTH,
                ).forEach { (chef, label) ->
                    SelectedChip(
                        selected = draft.chef == chef,
                        onClick = { vm.setChef(chef) },
                        label = label,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(text = Copy.DIFFICULTY_TITLE, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3).forEach { level ->
                    SelectedChip(
                        selected = draft.difficulty == level,
                        onClick = { vm.setDifficulty(level) },
                        label = KitchenDifficulty.label(level),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            GlassField(
                value = draft.minutesText,
                onValueChange = vm::setMinutesText,
                label = { Text(Copy.TIME_LABEL) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))
            Text(text = Copy.INGREDIENTS_TITLE, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            GlassField(
                value = draft.ingredientsText,
                onValueChange = vm::setIngredientsText,
                modifier = Modifier.fillMaxWidth().height(140.dp),
            )

            Spacer(Modifier.height(16.dp))
            Text(text = Copy.STEPS_TITLE, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            GlassField(
                value = draft.stepsText,
                onValueChange = vm::setStepsText,
                modifier = Modifier.fillMaxWidth().height(200.dp),
            )

            Spacer(Modifier.height(28.dp))
            }
        }
        com.meayu.fanfan.ui.common.GlassTopBar(
            title = if (dishId <= 0L) Copy.KITCHEN_ADD_TITLE else Copy.KITCHEN_EDIT_TITLE,
            onBack = onBack,
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            TextButton(onClick = { vm.save() }) {
                Text(Copy.SAVE, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (dishId > 0L) {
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
            text = { Text(Copy.DELETE_DISH_TEXT) },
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
