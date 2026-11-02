package com.meayu.fanfan.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.domain.SpicyLevel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    var nickname by remember { mutableStateOf<String?>(null) }
    var loveWord by remember { mutableStateOf<String?>(null) }
    var tabooInput by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf(false) }

    // 首次拿到真实偏好后再灌进输入框，避免打字时光标被回写打断
    if (nickname == null && settings.nickname.isNotEmpty()) nickname = settings.nickname
    if (loveWord == null) loveWord = settings.loveWord

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(vm::export) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(vm::import) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            SectionTitle("给 TA 的话")
            OutlinedTextField(
                value = nickname ?: "",
                onValueChange = {
                    nickname = it
                    vm.setNickname(it)
                },
                label = { Text("称呼") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = loveWord ?: "",
                onValueChange = {
                    loveWord = it
                    vm.setLoveWord(it)
                },
                label = { Text("每日彩蛋（留空用内置池）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle("口味偏好")

            Text(
                text = "辣度上限：${SpicyLevel.label(settings.maxSpicy)}",
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                value = settings.maxSpicy.toFloat(),
                onValueChange = { vm.setMaxSpicy(it.toInt()) },
                valueRange = 0f..3f,
                steps = 2,
            )

            Text(
                text = "预算上限：${PriceLevel.label(settings.maxPrice)}",
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                value = settings.maxPrice.toFloat(),
                onValueChange = { vm.setMaxPrice(it.toInt()) },
                valueRange = 1f..3f,
                steps = 1,
            )

            Spacer(Modifier.height(4.dp))
            Text(text = "忌口（比如香菜、葱）", style = MaterialTheme.typography.bodyLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                settings.dietTaboo.split(',', '，', '、')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { word ->
                        FilterChip(
                            selected = true,
                            onClick = { vm.removeTaboo(word) },
                            label = { Text("$word ✕") },
                        )
                    }
            }
            Row {
                OutlinedTextField(
                    value = tabooInput,
                    onValueChange = { tabooInput = it },
                    label = { Text("加一个") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.padding(horizontal = 6.dp))
                TextButton(onClick = {
                    vm.addTaboo(tabooInput)
                    tabooInput = ""
                }) { Text("添加") }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle("推荐")

            Text(
                text = if (settings.avoidRepeatDays == 0) {
                    "避免重复：不排除"
                } else {
                    "避免重复：${settings.avoidRepeatDays} 天"
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                value = settings.avoidRepeatDays.toFloat(),
                onValueChange = { vm.setAvoidRepeatDays(it.toInt()) },
                valueRange = 0f..14f,
                steps = 13,
            )

            OutlinedButton(
                onClick = { vm.restoreMenu(reset = false) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("恢复推荐菜单（只补缺，删过的不回来）") }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { confirmReset = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("重置推荐菜单（把删过的都加回来）") }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle("数据")

            Button(
                onClick = {
                    val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
                    exportLauncher.launch("fanfan-backup-$stamp.json")
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("导出备份") }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { confirmImport = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("导入备份") }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle("关于")

            Text(
                text = "版本 0.1.0（debug）",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "不申请任何权限 · 数据只存这台手机",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "备份是明文 JSON，存到自己的网盘或电脑就好，别随手发群",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("重置推荐菜单？") },
            text = { Text("会把你之前删掉的推荐条目全部加回来。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    vm.restoreMenu(reset = true)
                }) { Text("重置") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("算了") }
            },
        )
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text("导入备份？") },
            text = { Text("会覆盖当前全部数据（含吃饭历史），这一步不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    importLauncher.launch(arrayOf("application/json"))
                }) { Text("选择文件") }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) { Text("算了") }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(12.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
    )
    Spacer(Modifier.height(8.dp))
}
