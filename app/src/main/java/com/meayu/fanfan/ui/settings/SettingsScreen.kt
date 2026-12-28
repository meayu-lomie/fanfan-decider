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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.meayu.fanfan.domain.PriceLevel
import com.meayu.fanfan.data.r2.R2Upload
import com.meayu.fanfan.ui.theme.THEME_ORDER
import com.meayu.fanfan.ui.theme.ThemeColor
import com.meayu.fanfan.ui.theme.ThemeMeta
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
            // 两张主题卡并排：奶油手账（亮）与可可夜（暗），用各自纸面/主色/贴纸边画迷你手账卡预览
            val followSystem = ThemeColor.fromId(settings.theme) == ThemeColor.AUTO
            THEME_ORDER.chunked(2).forEach { rowThemes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowThemes.forEach { meta ->
                        ThemeCard(
                            meta = meta,
                            selected = !followSystem && ThemeColor.fromId(settings.theme) == meta.color,
                            onClick = { vm.setTheme(meta.color.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = Copy.THEME_FOLLOW_SYSTEM,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = Copy.THEME_FOLLOW_SYSTEM_DESC,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = followSystem,
                    onCheckedChange = { on -> if (on) vm.setTheme(ThemeColor.AUTO.id) },
                    colors = com.meayu.fanfan.ui.common.fanfanSwitchColors(),
                )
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

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Copy.SPICY_MAX_LABEL,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                SliderValueBadge(SpicyLevel.label(settings.maxSpicy))
            }
            com.meayu.fanfan.ui.common.FanfanSlider(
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
            com.meayu.fanfan.ui.common.FanfanSlider(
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

            Spacer(Modifier.height(12.dp))
            Column {
                Text(text = Copy.PARTNER_TABOO_TITLE, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = Copy.PARTNER_TABOO_HINT,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                settings.partnerDietTaboo.split(',', '，', '、')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { word ->
                        SelectedChip(
                            selected = true,
                            onClick = { vm.removePartnerTaboo(word) },
                            label = "$word ✕",
                        )
                    }
            }
            Row {
                GlassField(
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
                Switch(
                    checked = settings.rememberCrossDay,
                    onCheckedChange = { vm.setRememberCrossDay(it) },
                    colors = com.meayu.fanfan.ui.common.fanfanSwitchColors(),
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
                    colors = com.meayu.fanfan.ui.common.fanfanSwitchColors(),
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
            GlassField(
                value = r2Account ?: "",
                onValueChange = { r2Account = it; vm.setR2AccountId(it) },
                label = { Text(Copy.R2_ACCOUNT_ID_LABEL) },
                placeholder = { Text(Copy.R2_ACCOUNT_ID_HINT) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            GlassField(
                value = r2KeyId ?: "",
                onValueChange = { r2KeyId = it; vm.setR2AccessKeyId(it) },
                label = { Text(Copy.R2_KEY_ID_LABEL) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            GlassField(
                value = r2Secret ?: "",
                onValueChange = { r2Secret = it; vm.setR2SecretAccessKey(it) },
                label = { Text(Copy.R2_SECRET_LABEL) },
                placeholder = { Text(Copy.R2_SECRET_HINT) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            GlassField(
                value = r2Bucket ?: "",
                onValueChange = { r2Bucket = it; vm.setR2Bucket(it) },
                label = { Text(Copy.R2_BUCKET_LABEL) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            GlassField(
                value = r2Prefix ?: "",
                onValueChange = { r2Prefix = it; vm.setR2Prefix(it) },
                label = { Text(Copy.R2_PREFIX_LABEL) },
                placeholder = { Text(Copy.R2_PREFIX_HINT) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            com.meayu.fanfan.ui.common.GlassButton(
                text = if (r2Uploading) Copy.R2_UPLOADING else Copy.R2_PICK_PHOTO,
                onClick = { photoPicker.launch("image/*") },
                enabled = !r2Uploading,
                modifier = Modifier.fillMaxWidth(),
            )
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

    // >20MB 的照片：先确认再传（手机流量上传慢）
    val largePhoto = r2PendingLarge
    if (largePhoto != null) {
        com.meayu.fanfan.ui.common.GlassDialog(
            onDismissRequest = { vm.cancelLarge() },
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
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(8.dp))
    com.meayu.fanfan.ui.common.SectionLabel(text)
    Spacer(Modifier.height(6.dp))
}


/**
 * 主题卡（邮票文具手账预览）：一本迷你摊开的小活页手账（左书脊装订环 + 方格页 + 小票根贴纸），
 * 选中 = 1.5dp 主色描边 + 右上角小印章圆点。
 */
@Composable
private fun ThemeCard(
    meta: ThemeMeta,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = com.meayu.fanfan.ui.theme.fanfanPalette(meta.color)
    val outline = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val cardShape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        modifier = modifier
            .clip(cardShape)
            .background(palette.background)
            .border(
                androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, outline),
                cardShape,
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(11.dp),
    ) {
        // 迷你摊开手账
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // 左页
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .background(palette.cardTint, androidx.compose.foundation.shape.RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                        .border(1.dp, palette.outlineVariant, androidx.compose.foundation.shape.RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                        .padding(7.dp),
                ) {
                    Box(
                        Modifier
                            .width(20.dp)
                            .height(24.dp)
                            .background(palette.primaryContainer, androidx.compose.foundation.shape.RoundedCornerShape(2.dp))
                            .border(1.5.dp, palette.primary, androidx.compose.foundation.shape.RoundedCornerShape(2.dp)),
                    )
                }
                // 右页
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .background(palette.surface, androidx.compose.foundation.shape.RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .border(1.dp, palette.outlineVariant, androidx.compose.foundation.shape.RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .padding(7.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.fillMaxWidth(0.85f).height(6.dp).background(palette.primary))
                        Box(Modifier.fillMaxWidth(0.55f).height(4.dp).background(palette.outline))
                    }
                }
            }
            // 书脊装订环（5 个圆环压在中间缝上）
            Column(
                modifier = Modifier.height(52.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                repeat(4) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(palette.background, CircleShape)
                            .border(1.4.dp, palette.outline, CircleShape),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = meta.label,
                fontFamily = com.meayu.fanfan.ui.theme.FanfanFonts.Display,
                fontSize = 19.sp,
                color = palette.onBackground,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            }
        }
        Text(
            text = meta.desc,
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceVariant,
        )
    }
}
