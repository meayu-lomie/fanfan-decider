package com.meayu.fanfan.ui.kitchen

import com.meayu.fanfan.domain.Copy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.KitchenChef
import com.meayu.fanfan.domain.KitchenDifficulty
import com.meayu.fanfan.ui.theme.AppFieldShape

/**
 * 小厨房编辑页（0.9.7 起）：
 * 食材和做法都是一行一条的多行文本框，不做增删行控件——
 * 做饭时复制粘贴菜谱最方便，行控件反而碍事。空行保存时自动去掉。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitchenEditScreen(
    dishId: Long,
    onBack: () -> Unit,
    vm: KitchenEditViewModel = viewModel(),
) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val done by vm.done.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(dishId) { vm.load(dishId) }
    LaunchedEffect(done) { if (done) onBack() }
    LaunchedEffect(message) {
        val msg = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (dishId <= 0L) Copy.KITCHEN_ADD_TITLE else Copy.KITCHEN_EDIT_TITLE) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = Copy.BACK)
                    }
                },
                actions = {
                    IconButton(onClick = { vm.save() }) {
                        Icon(Icons.Filled.Done, contentDescription = Copy.SAVE)
                    }
                    if (dishId > 0L) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = Copy.DELETE)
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
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            OutlinedTextField(
                shape = AppFieldShape,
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
                    FilterChip(
                        selected = draft.chef == chef,
                        onClick = { vm.setChef(chef) },
                        label = { Text(label) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(text = Copy.DIFFICULTY_TITLE, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3).forEach { level ->
                    FilterChip(
                        selected = draft.difficulty == level,
                        onClick = { vm.setDifficulty(level) },
                        label = { Text(KitchenDifficulty.label(level)) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                shape = AppFieldShape,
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
            OutlinedTextField(
                shape = AppFieldShape,
                value = draft.ingredientsText,
                onValueChange = vm::setIngredientsText,
                modifier = Modifier.fillMaxWidth().height(140.dp),
            )

            Spacer(Modifier.height(16.dp))
            Text(text = Copy.STEPS_TITLE, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                shape = AppFieldShape,
                value = draft.stepsText,
                onValueChange = vm::setStepsText,
                modifier = Modifier.fillMaxWidth().height(200.dp),
            )

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { vm.save() },
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(Copy.SAVE) }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 0.dp,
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
