package com.meayu.fanfan.ui.settings

import com.meayu.fanfan.BuildConfig
import com.meayu.fanfan.domain.Copy
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.data.r2.R2Upload
import com.meayu.fanfan.ui.theme.AppFieldShape
import com.meayu.fanfan.ui.theme.AppFont
import com.meayu.fanfan.ui.theme.appFontFamily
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
    // 拍照同步（R2）：R2 五件套本地态，随手填即时保存（与 nickname 同一模式）
    var r2Account by remember { mutableStateOf<String?>(null) }
    var r2KeyId by remember { mutableStateOf<String?>(null) }
    var r2Secret by remember { mutableStateOf<String?>(null) }
    var r2Bucket by remember { mutableStateOf<String?>(null) }
    var r2Prefix by remember { mutableStateOf<String?>(null) }
    var r2Expanded by rememberSaveable { mutableStateOf(false) }
    val r2Uploading by vm.r2Uploading.collectAsStateWithLifecycle()
    val r2PendingLarge by vm.r2PendingLarge.collectAsStateWithLifecycle()
    val r2PendingRetry by vm.r2PendingRetry.collectAsStateWithLifecycle()
    val r2PendingCount by vm.r2PendingCount.collectAsStateWithLifecycle()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.onPhotoPicked(uri)
    }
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
    if (r2Account == null && settings.r2AccountId.isNotEmpty()) r2Account = settings.r2AccountId
    if (r2KeyId == null && settings.r2AccessKeyId.isNotEmpty()) r2KeyId = settings.r2AccessKeyId
    if (r2Secret == null && settings.r2SecretAccessKey.isNotEmpty()) r2Secret = settings.r2SecretAccessKey
    if (r2Bucket == null && settings.r2Bucket.isNotEmpty()) r2Bucket = settings.r2Bucket
    if (r2Prefix == null && settings.r2Prefix.isNotEmpty()) r2Prefix = settings.r2Prefix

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
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            SectionTitle(Copy.APPEARANCE_TITLE)
            Text(
                text = Copy.COLOR_SCHEME_LABEL,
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
                        label = {
                            Text(
                                when (color) {
                                    ThemeColor.MIST -> Copy.THEME_MIST
                                    ThemeColor.DAIQING -> Copy.THEME_DAIQING
                                    ThemeColor.DUSK -> Copy.THEME_DUSK
                                    ThemeColor.TURQUOISE -> Copy.THEME_TURQUOISE
                                    ThemeColor.AMBER -> Copy.THEME_AMBER
                                    ThemeColor.GRAPHITE -> Copy.THEME_GRAPHITE
                                    ThemeColor.PINK -> Copy.THEME_PINK
                                    ThemeColor.WALLPAPER -> Copy.THEME_WALLPAPER
                                }
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = Copy.THEME_WALLPAPER_HINT,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = Copy.DARK_MODE_LABEL,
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
                        label = {
                            Text(
                                when (mode) {
                                    ThemeMode.SYSTEM -> Copy.THEME_SYSTEM
                                    ThemeMode.LIGHT -> Copy.THEME_LIGHT
                                    ThemeMode.DARK -> Copy.THEME_DARK
                                }
                            )
                        },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = Copy.FONT_TITLE,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = Copy.FONT_DESC,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            AppFont.entries.forEach { font ->
                FontChoiceRow(
                    font = font,
                    selected = settings.fontFamily == font.id,
                    onClick = { vm.setFontFamily(font.id) },
                )
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle(Copy.NICKNAME_TITLE)
            OutlinedTextField(
                shape = AppFieldShape,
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
            HorizontalDivider()
            SectionTitle(Copy.TASTE_TITLE)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Copy.SPICY_MAX_LABEL,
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
                modifier = Modifier.semantics { contentDescription = Copy.SPICY_MAX_LABEL + "：" + SpicyLevel.label(settings.maxSpicy) },
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Copy.BUDGET_MAX_LABEL,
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
                modifier = Modifier.semantics { contentDescription = Copy.BUDGET_MAX_LABEL + "：" + PriceLevel.label(settings.maxPrice) },
            )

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
                        FilterChip(
                            selected = true,
                            onClick = { vm.removeTaboo(word) },
                            label = { Text("$word ✕") },
                        )
                    }
            }
            Row {
                OutlinedTextField(
                    shape = AppFieldShape,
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

            Spacer(Modifier.height(12.dp))
            Text(text = Copy.PARTNER_TABOO_TITLE, style = MaterialTheme.typography.bodyLarge)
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
                    shape = AppFieldShape,
                    value = partnerTabooInput,
                    onValueChange = { partnerTabooInput = it },
                    label = { Text(Copy.ADD_ONE) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.padding(horizontal = 6.dp))
                TextButton(onClick = {
                    vm.addPartnerTaboo(partnerTabooInput)
                    partnerTabooInput = ""
                }) { Text(Copy.ADD) }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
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
            Slider(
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
                Switch(
                    checked = settings.rememberCrossDay,
                    onCheckedChange = { vm.setRememberCrossDay(it) },
                )
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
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
                        label = { Text(Copy.MEAL_BREAKFAST) },
                    )
                    FilterChip(
                        selected = settings.pushLunch,
                        onClick = { vm.setPushMeals(settings.pushBreakfast, !settings.pushLunch, settings.pushDinner, settings.pushLateNight) },
                        label = { Text(Copy.MEAL_LUNCH) },
                    )
                    FilterChip(
                        selected = settings.pushDinner,
                        onClick = { vm.setPushMeals(settings.pushBreakfast, settings.pushLunch, !settings.pushDinner, settings.pushLateNight) },
                        label = { Text(Copy.MEAL_DINNER) },
                    )
                    FilterChip(
                        selected = settings.pushLateNight,
                        onClick = { vm.setPushMeals(settings.pushBreakfast, settings.pushLunch, settings.pushDinner, !settings.pushLateNight) },
                        label = { Text(Copy.MEAL_LATE_NIGHT) },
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
            HorizontalDivider()
            SectionTitle(Copy.PHOTO_SYNC_TITLE)
            Text(
                text = Copy.PHOTO_SYNC_DESC,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { r2Expanded = !r2Expanded }) {
                Text(if (r2Expanded) Copy.R2_COLLAPSE else Copy.R2_EXPAND)
            }
            if (r2Expanded) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                shape = AppFieldShape,
                value = r2Account ?: "",
                onValueChange = { r2Account = it; vm.setR2AccountId(it) },
                label = { Text(Copy.R2_ACCOUNT_ID_LABEL) },
                placeholder = { Text(Copy.R2_ACCOUNT_ID_HINT) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                shape = AppFieldShape,
                value = r2KeyId ?: "",
                onValueChange = { r2KeyId = it; vm.setR2AccessKeyId(it) },
                label = { Text(Copy.R2_KEY_ID_LABEL) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                shape = AppFieldShape,
                value = r2Secret ?: "",
                onValueChange = { r2Secret = it; vm.setR2SecretAccessKey(it) },
                label = { Text(Copy.R2_SECRET_LABEL) },
                placeholder = { Text(Copy.R2_SECRET_HINT) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                shape = AppFieldShape,
                value = r2Bucket ?: "",
                onValueChange = { r2Bucket = it; vm.setR2Bucket(it) },
                label = { Text(Copy.R2_BUCKET_LABEL) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                shape = AppFieldShape,
                value = r2Prefix ?: "",
                onValueChange = { r2Prefix = it; vm.setR2Prefix(it) },
                label = { Text(Copy.R2_PREFIX_LABEL) },
                placeholder = { Text(Copy.R2_PREFIX_HINT) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { photoPicker.launch("image/*") },
                enabled = !r2Uploading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (r2Uploading) Copy.R2_UPLOADING else Copy.R2_PICK_PHOTO)
            }
            if (r2PendingRetry != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = Copy.r2PendingText(r2PendingCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { vm.retryPending() }, enabled = !r2Uploading) {
                        Text(Copy.R2_RETRY)
                    }
                    TextButton(onClick = { vm.abandonPending() }, enabled = !r2Uploading) {
                        Text(Copy.R2_CANCEL_PENDING)
                    }
                }
            }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle(Copy.DATA_TITLE)

            Button(
                onClick = {
                    val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
                    exportLauncher.launch("fanfan-backup-$stamp.zip")
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(Copy.EXPORT_BACKUP) }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { confirmImport = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(Copy.IMPORT_BACKUP) }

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

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            SectionTitle(Copy.ABOUT_TITLE)

            Text(
                text = Copy.versionText(BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = Copy.BACKUP_NOTE,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 0.dp,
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

    // >20MB 的照片：先确认再传（手机流量上传慢）
    val largePhoto = r2PendingLarge
    if (largePhoto != null) {
        AlertDialog(
            onDismissRequest = { vm.cancelLarge() },
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 0.dp,
            title = { Text(Copy.R2_LARGE_TITLE) },
            text = { Text(Copy.r2LargeText(R2Upload.formatBytes(largePhoto.size))) },
            confirmButton = {
                TextButton(onClick = { vm.confirmLargeAndUpload() }) { Text(Copy.R2_LARGE_OK) }
            },
            dismissButton = {
                TextButton(onClick = { vm.cancelLarge() }) { Text(Copy.R2_LARGE_CANCEL) }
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
        shape = RoundedCornerShape(10.dp),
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
        style = com.meayu.fanfan.ui.theme.eyebrowStyle(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
}

/**
 * 字体选项：上面是名字，下面直接用该字体渲染预览句——选之前就能看见效果。
 * 三款字体都在 res/font 里，切换只是换 FontFamily，不涉及下载。
 */
@Composable
private fun FontChoiceRow(font: AppFont, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
                else Color.Transparent,
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = fontLabel(font),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = Copy.FONT_PREVIEW,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = appFontFamily(font),
                maxLines = 1,
            )
        }
        if (selected) {
            Text(
                text = Copy.FONT_SELECTED,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun fontLabel(font: AppFont): String = when (font) {
    AppFont.SYSTEM -> Copy.FONT_SYSTEM
    AppFont.KUAILE -> Copy.FONT_KUAILE
}
