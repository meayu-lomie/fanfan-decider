package com.meayu.fanfan.ui.settings

import com.meayu.fanfan.ui.common.showFeedbackSnackbar

import com.meayu.fanfan.BuildConfig
import com.meayu.fanfan.domain.Copy
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.meayu.fanfan.ui.common.FanfanSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.ui.theme.ThemeColor
import com.meayu.fanfan.domain.SpicyLevel
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings as SystemSettings
import androidx.core.content.ContextCompat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.meayu.fanfan.ui.theme.AppShape
import com.meayu.fanfan.ui.common.SelectedChip
import com.meayu.fanfan.ui.common.GlassField
import com.meayu.fanfan.ui.common.TicketActionButton
import com.meayu.fanfan.ui.common.SliderValueBadge
import com.meayu.fanfan.ui.common.scrollEdgeFade

@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    // 提示条统一走根部玻璃宿主
    val snackbar = com.meayu.fanfan.ui.LocalSnackbarHostState.current

    var nickname by remember { mutableStateOf<String?>(null) }
    var tabooInput by remember { mutableStateOf("") }
    var confirmImport by remember { mutableStateOf(false) }
    var pushDenied by rememberSaveable { mutableStateOf(false) }
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    var updateNotice by remember { mutableStateOf(false) }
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
            snackbar.showFeedbackSnackbar(it)
            vm.consumeMessage()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri -> uri?.let(vm::export) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(vm::import) }

    val settingsScroll = rememberScrollState()
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .scrollEdgeFade(enabled = settingsScroll.value > 40)
                .verticalScroll(settingsScroll)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 16.dp + com.meayu.fanfan.ui.common.LocalDockInset.current,
                ),
        ) {
            com.meayu.fanfan.ui.common.PageHeader(title = Copy.TAB_SETTINGS)
            Spacer(Modifier.height(12.dp))
            SectionTitle(Copy.APPEARANCE_TITLE)
            Text(
                text = Copy.THEME_LABEL,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(10.dp))
            // 三选一：浅色 / 暗色 / 跟随系统，统一为选中芯片，不再画主题预览卡
            val currentTheme = ThemeColor.fromId(settings.theme)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val options = listOf(
                    ThemeColor.CREAM to Copy.THEME_LIGHT,
                    ThemeColor.CREAM_DARK to Copy.THEME_DARK,
                    ThemeColor.AUTO to Copy.THEME_SYSTEM,
                )
                options.forEach { (color, label) ->
                    SelectedChip(
                        selected = currentTheme == color,
                        onClick = { vm.setTheme(color.id) },
                        label = label,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            SectionTitle(Copy.NICKNAME_TITLE)
            GlassField(
                value = nickname ?: "",
                onValueChange = {
                    nickname = it
                    vm.setNickname(it)
                },
                label = { Text(Copy.NICKNAME_LABEL) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            SectionTitle(Copy.TASTE_TITLE)

            Text(
                text = Copy.SPICY_MAX_LABEL,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(0, 1, 2, 3).forEach { level ->
                    SelectedChip(
                        selected = settings.maxSpicy == level,
                        onClick = { vm.setMaxSpicy(level) },
                        label = SpicyLevel.label(level),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = Copy.BUDGET_MAX_LABEL,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(1, 2, 3).forEach { level ->
                    SelectedChip(
                        selected = settings.maxPrice == level,
                        onClick = { vm.setMaxPrice(level) },
                        label = PriceLevel.label(level),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(text = Copy.TABOO_TITLE, style = MaterialTheme.typography.bodyLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                settings.dietTaboo.split(',', '，', '、')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { word ->
                        SelectedChip(
                            selected = true,
                            onClick = { vm.removeTaboo(word) },
                            label = "$word ✕",
                        )
                    }
            }
            Row {
                GlassField(
                    value = tabooInput,
                    onValueChange = { tabooInput = it },
                    label = { Text(Copy.ADD_ONE) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.padding(horizontal = 6.dp))
                TextButton(onClick = {
                    vm.addTaboo(tabooInput)
                    tabooInput = ""
                }) { Text(Copy.ADD) }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            SectionTitle(Copy.RECOMMEND_TITLE)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Copy.AVOID_REPEAT_LABEL,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                SliderValueBadge(
                    Copy.avoidRepeatText(settings.avoidRepeatDays)
                )
            }
            com.meayu.fanfan.ui.common.FanfanSlider(
                value = settings.avoidRepeatDays.toFloat(),
                onValueChange = { vm.setAvoidRepeatDays(it.toInt()) },
                valueRange = 0f..14f,
                steps = 13,
                modifier = Modifier.semantics { contentDescription = Copy.AVOID_REPEAT_LABEL + "：" + Copy.avoidRepeatText(settings.avoidRepeatDays) },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = Copy.REMEMBER_ACROSS_LABEL },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = Copy.REMEMBER_ACROSS_LABEL,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                FanfanSwitch(
                    checked = settings.rememberCrossDay,
                    onCheckedChange = { vm.setRememberCrossDay(it) },
                )
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            SectionTitle(Copy.PUSH_TITLE)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = Copy.PUSH_SWITCH_LABEL,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                FanfanSwitch(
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
                    SelectedChip(
                        selected = settings.pushBreakfast,
                        onClick = { vm.setPushMeals(!settings.pushBreakfast, settings.pushLunch, settings.pushDinner, settings.pushLateNight) },
                        label = Copy.MEAL_BREAKFAST,
                    )
                    SelectedChip(
                        selected = settings.pushLunch,
                        onClick = { vm.setPushMeals(settings.pushBreakfast, !settings.pushLunch, settings.pushDinner, settings.pushLateNight) },
                        label = Copy.MEAL_LUNCH,
                    )
                    SelectedChip(
                        selected = settings.pushDinner,
                        onClick = { vm.setPushMeals(settings.pushBreakfast, settings.pushLunch, !settings.pushDinner, settings.pushLateNight) },
                        label = Copy.MEAL_DINNER,
                    )
                    SelectedChip(
                        selected = settings.pushLateNight,
                        onClick = { vm.setPushMeals(settings.pushBreakfast, settings.pushLunch, settings.pushDinner, !settings.pushLateNight) },
                        label = Copy.MEAL_LATE_NIGHT,
                    )
                }
                if (permissionTick >= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    Text(
                        text = Copy.NOTIFICATION_OFF_HINT,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            if (pushDenied) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = Copy.NOTIFICATION_DENIED_HINT,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = {
                    val intent = Intent(SystemSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(SystemSettings.EXTRA_APP_PACKAGE, context.packageName)
                        putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName)
                    }
                    context.startActivity(intent)
                }) { Text(Copy.GO_SYSTEM_SETTINGS) }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            SectionTitle(Copy.DATA_TITLE)

            com.meayu.fanfan.ui.common.GlassButton(
                text = Copy.EXPORT_BACKUP,
                onClick = {
                    val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
                    exportLauncher.launch("fanfan-backup-$stamp.zip")
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))
            com.meayu.fanfan.ui.common.GlassButton(
                text = Copy.IMPORT_BACKUP,
                onClick = { confirmImport = true },
                modifier = Modifier.fillMaxWidth(),
                style = com.meayu.fanfan.ui.common.GlassButtonStyle.Neutral,
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = if (settings.lastBackupAt == 0L) Copy.LAST_BACKUP_NEVER
                    else Copy.lastBackupText(
                        LocalDateTime.ofInstant(
                            java.time.Instant.ofEpochMilli(settings.lastBackupAt),
                            java.time.ZoneId.systemDefault(),
                        ).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = Copy.BACKUP_NOTE,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            SectionTitle(Copy.ABOUT_TITLE)

            Text(
                text = Copy.versionText(BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = when (val s = updateState) {
                    is SettingsViewModel.UpdateUiState.Checking -> Copy.UPDATE_CHECKING
                    is SettingsViewModel.UpdateUiState.Downloading -> Copy.updateDownloadText(s.downloaded, s.total)
                    is SettingsViewModel.UpdateUiState.UpToDate -> Copy.UPDATE_UP_TO_DATE
                    is SettingsViewModel.UpdateUiState.Available -> Copy.updateFoundText(s.manifest.version)
                    is SettingsViewModel.UpdateUiState.Ready -> Copy.updateFoundText(s.version)
                    is SettingsViewModel.UpdateUiState.Failed -> s.message
                    else -> ""
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (updateState is SettingsViewModel.UpdateUiState.Failed) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            val availableNotes = (updateState as? SettingsViewModel.UpdateUiState.Available)?.manifest?.notes
            if (!availableNotes.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = availableNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            com.meayu.fanfan.ui.common.GlassButton(
                text = when (updateState) {
                    is SettingsViewModel.UpdateUiState.Checking -> Copy.UPDATE_CHECKING
                    is SettingsViewModel.UpdateUiState.Downloading -> Copy.UPDATE_DOWNLOADING
                    is SettingsViewModel.UpdateUiState.UpToDate -> Copy.UPDATE_UP_TO_DATE
                    is SettingsViewModel.UpdateUiState.Available -> Copy.UPDATE_INSTALL
                    is SettingsViewModel.UpdateUiState.Ready -> Copy.UPDATE_INSTALL
                    else -> Copy.UPDATE_TITLE
                },
                onClick = {
                    when (updateState) {
                        is SettingsViewModel.UpdateUiState.Available -> vm.downloadAndInstallUpdate()
                        is SettingsViewModel.UpdateUiState.Ready -> {
                            updateNotice = true
                            vm.installReadyUpdate()
                        }
                        else -> vm.checkForUpdate()
                    }
                },
                enabled = updateState !is SettingsViewModel.UpdateUiState.Checking &&
                    updateState !is SettingsViewModel.UpdateUiState.Downloading,
                modifier = Modifier.fillMaxWidth(),
                style = com.meayu.fanfan.ui.common.GlassButtonStyle.Neutral,
            )
            if (updateNotice) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = Copy.UPDATE_ADDITIONAL_NOTE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmImport) {
        com.meayu.fanfan.ui.common.GlassDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text(Copy.IMPORT_TITLE) },
            text = { Text(Copy.IMPORT_TEXT) },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    importLauncher.launch(arrayOf("application/json", "application/zip", "application/octet-stream"))
                }) { Text(Copy.PICK_FILE) }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) { Text(Copy.CANCEL) }
            },
        )
    }


}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(8.dp))
    com.meayu.fanfan.ui.common.SectionLabel(text)
    Spacer(Modifier.height(6.dp))
}
