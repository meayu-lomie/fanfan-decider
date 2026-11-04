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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.ui.theme.ThemeColor
import com.meayu.fanfan.ui.theme.ThemeMode
import com.meayu.fanfan.domain.SpicyLevel
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings as SystemSettings
import androidx.core.content.ContextCompat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    var nickname by remember { mutableStateOf<String?>(null) }
    var tabooInput by remember { mutableStateOf("") }
    var partnerTabooInput by remember { mutableStateOf("") }
    var confirmImport by remember { mutableStateOf(false) }
    var pushDenied by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    // 回到前台时重查通知权限：用户在系统设置里改完权限回来，若组合不重组，
    // 旧的“被拒绝了 / 权限已关”提示会一直残留。resume 时递增一个状态，强制重组一次。
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionTick by remember { mutableStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permissionTick += 1
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val pushPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pushDenied = false
            vm.setPushEnabled(true)
        } else {
            // 拒绝了就保持关闭，不反复追问；解释和去系统设置入口在下面显示。
            pushDenied = true
        }
    }

    // 首次拿到真实偏好后再灌进输入框，避免打字时光标被回写打断
    if (nickname == null && settings.nickname.isNotEmpty()) nickname = settings.nickname

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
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
            SectionTitle("外观")
            Text(
                text = "配色",
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeColor.entries.forEach { color ->
                    FilterChip(
                        selected = settings.themeColor == color.id,
                        onClick = { vm.setThemeColor(color.id) },
                        label = { Text(color.label) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "明暗",
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode.id,
                        onClick = { vm.setThemeMode(mode.id) },
                        label = { Text(mode.label) },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle("我的称呼")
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

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle("口味偏好")

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "辣度上限",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                SliderValueBadge(SpicyLevel.label(settings.maxSpicy))
            }
            Slider(
                value = settings.maxSpicy.toFloat(),
                onValueChange = { vm.setMaxSpicy(it.toInt()) },
                valueRange = 0f..3f,
                steps = 2,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "预算上限",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                SliderValueBadge(PriceLevel.label(settings.maxPrice))
            }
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

            Spacer(Modifier.height(12.dp))
            Text(text = "对象的忌口（小厨房做出来是两个人一起吃的，两边都要避）", style = MaterialTheme.typography.bodyLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                settings.partnerDietTaboo.split(',', '，', '、')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { word ->
                        FilterChip(
                            selected = true,
                            onClick = { vm.removePartnerTaboo(word) },
                            label = { Text("$word ✕") },
                        )
                    }
            }
            Row {
                OutlinedTextField(
                    value = partnerTabooInput,
                    onValueChange = { partnerTabooInput = it },
                    label = { Text("加一个") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.padding(horizontal = 6.dp))
                TextButton(onClick = {
                    vm.addPartnerTaboo(partnerTabooInput)
                    partnerTabooInput = ""
                }) { Text("添加") }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle("推荐")

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "避免重复",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                SliderValueBadge(
                    if (settings.avoidRepeatDays == 0) "不排除" else "${settings.avoidRepeatDays} 天"
                )
            }
            Slider(
                value = settings.avoidRepeatDays.toFloat(),
                onValueChange = { vm.setAvoidRepeatDays(it.toInt()) },
                valueRange = 0f..14f,
                steps = 13,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "跨天也记住上次的选择",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Switch(
                    checked = settings.rememberCrossDay,
                    onCheckedChange = { vm.setRememberCrossDay(it) },
                )
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle("饭点推送")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "饭点推送提醒",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Switch(
                    checked = settings.pushEnabled,
                    onCheckedChange = { on ->
                        if (!on) {
                            pushDenied = false
                            vm.setPushEnabled(false)
                        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            vm.setPushEnabled(true)
                        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                            vm.setPushEnabled(true)
                        } else {
                            pushPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
            }
            if (settings.pushEnabled) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = settings.pushBreakfast,
                        onClick = { vm.setPushMeals(!settings.pushBreakfast, settings.pushLunch, settings.pushDinner, settings.pushLateNight) },
                        label = { Text("早餐") },
                    )
                    FilterChip(
                        selected = settings.pushLunch,
                        onClick = { vm.setPushMeals(settings.pushBreakfast, !settings.pushLunch, settings.pushDinner, settings.pushLateNight) },
                        label = { Text("午餐") },
                    )
                    FilterChip(
                        selected = settings.pushDinner,
                        onClick = { vm.setPushMeals(settings.pushBreakfast, settings.pushLunch, !settings.pushDinner, settings.pushLateNight) },
                        label = { Text("晚餐") },
                    )
                    FilterChip(
                        selected = settings.pushLateNight,
                        onClick = { vm.setPushMeals(settings.pushBreakfast, settings.pushLunch, settings.pushDinner, !settings.pushLateNight) },
                        label = { Text("夜宵") },
                    )
                }
                if (permissionTick >= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    Text(
                        text = "通知权限已关，推送不会弹出；去系统设置打开通知后，推送开关不用重开，下次到点就会提醒。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            if (pushDenied) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "通知权限被拒绝了，推送保持关闭；想用推送，去系统设置里打开通知，再回来打开这个开关。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = {
                    val intent = Intent(SystemSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(SystemSettings.EXTRA_APP_PACKAGE, context.packageName)
                        putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName)
                    }
                    context.startActivity(intent)
                }) { Text("去系统设置") }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle("数据")

            Button(
                onClick = {
                    val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
                    exportLauncher.launch("fanfan-backup-$stamp.zip")
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("导出备份") }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { confirmImport = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("导入备份") }

            Spacer(Modifier.height(8.dp))
            Text(
                text = if (settings.lastBackupAt == 0L) "上次备份：从来没备过"
                    else "上次备份：" + LocalDateTime.ofInstant(
                        java.time.Instant.ofEpochMilli(settings.lastBackupAt),
                        java.time.ZoneId.systemDefault(),
                    ).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle("关于")

            Text(
                text = "版本 0.9.12（debug）",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "备份是明文 zip（里面是 JSON 和封面图），存到我自己的网盘或电脑就好，别随手发群",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text("导入备份？") },
            text = { Text("会覆盖当前全部数据（含吃饭历史），这一步不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    importLauncher.launch(arrayOf("application/json", "application/zip", "application/octet-stream"))
                }) { Text("选择文件") }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) { Text("算了") }
            },
        )
    }
}

@Composable
private fun SliderValueBadge(text: String) {
    // 滑杆数值以前只在标题里，手指一挡就看不见。现在数值跟在标题右边的小徽标里，
    // 滑的时候标题和数值都在视线里，不用松手看。
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
