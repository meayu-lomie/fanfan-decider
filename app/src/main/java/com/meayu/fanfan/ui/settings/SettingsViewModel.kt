package com.meayu.fanfan.ui.settings

import com.meayu.fanfan.domain.Copy
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.backup.BackupRepository
import com.meayu.fanfan.data.prefs.Settings
import android.provider.OpenableColumns
import com.meayu.fanfan.data.r2.PendingPhoto
import com.meayu.fanfan.data.r2.R2Upload
import com.meayu.fanfan.data.r2.R2UploadConfig
import com.meayu.fanfan.data.r2.R2Uploader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val fanApp = app as FanApp
    private val store = fanApp.settings
    private val backup = BackupRepository(fanApp, fanApp.database, store)

    val settings: StateFlow<Settings> = store.flow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = Settings(),
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun consumeMessage() {
        _message.value = null
    }

    fun setNickname(value: String) = launch { store.setNickname(value) }

    fun setThemeColor(value: String) = launch { store.setThemeColor(value) }

    fun setThemeMode(value: String) = launch { store.setThemeMode(value) }

    fun setFontFamily(value: String) = launch { store.setFontFamily(value) }

    fun setRememberCrossDay(value: Boolean) = launch { store.setRememberCrossDay(value) }

    /**
     * 推送主开关：开就排班、关就取消全部闹钟。排班失败不伪成功，
     * 开关本身已落库，失败时给一条提示，用户可再开关一次重试。
     */
    fun setPushEnabled(value: Boolean) = launch {
        // 先落库再排班是不得已：排班要读库里的开关值。但排班失败时必须回滚开关，
        // 否则界面显示“开”、闹钟却没排上，开关状态会撒谎。
        val old = store.flow.first().pushEnabled
        store.setPushEnabled(value)
        runCatching {
            if (value) {
                com.meayu.fanfan.ui.reminder.ReminderScheduler.ensureChannel(fanApp)
                com.meayu.fanfan.ui.reminder.ReminderScheduler.rescheduleAll(fanApp)
            } else {
                com.meayu.fanfan.ui.reminder.ReminderScheduler.cancelAll(fanApp)
            }
        }.onFailure {
            runCatching { store.setPushEnabled(old) }
            _message.value = Copy.PUSH_SCHEDULE_FAILED
        }
    }

    fun setPushMeals(breakfast: Boolean, lunch: Boolean, dinner: Boolean, lateNight: Boolean) = launch {
        val old = store.flow.first()
        store.setPushMeal(breakfast, lunch, dinner, lateNight)
        runCatching { com.meayu.fanfan.ui.reminder.ReminderScheduler.rescheduleAll(fanApp) }
            .onFailure {
                runCatching {
                    store.setPushMeal(old.pushBreakfast, old.pushLunch, old.pushDinner, old.pushLateNight)
                }
                _message.value = Copy.PUSH_MEAL_FAILED
            }
    }


    fun setMaxSpicy(value: Int) = launch { store.setMaxSpicy(value) }

    fun setMaxPrice(value: Int) = launch { store.setMaxPrice(value) }

    fun setAvoidRepeatDays(value: Int) = launch { store.setAvoidRepeatDays(value) }

    fun addTaboo(word: String) = launch {
        val clean = word.trim().replace("，", ",").replace("、", ",").replace(" ", "")
        if (clean.isEmpty()) return@launch
        val current = store.flow.first().dietTaboo
        val parts = current.split(',', '，', '、')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        parts.add(clean)
        store.setDietTaboo(parts.joinToString(","))
    }

    fun removeTaboo(word: String) = launch {
        val current = store.flow.first().dietTaboo
        val parts = current.split(',', '，', '、')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != word }
        store.setDietTaboo(parts.joinToString(","))
    }

    fun addPartnerTaboo(word: String) = launch {
        val clean = word.trim().replace("，", ",").replace("、", ",").replace(" ", "")
        if (clean.isEmpty()) return@launch
        val current = store.flow.first().partnerDietTaboo
        val parts = current.split(',', '，', '、')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        parts.add(clean)
        store.setPartnerDietTaboo(parts.joinToString(","))
    }

    fun removePartnerTaboo(word: String) = launch {
        val current = store.flow.first().partnerDietTaboo
        val parts = current.split(',', '，', '、')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != word }
        store.setPartnerDietTaboo(parts.joinToString(","))
    }

    fun export(uri: Uri) = launch {
        backup.exportTo(uri)
            .onSuccess { _message.value = Copy.exportDoneText(it.foods, it.records, it.covers) }
            .onFailure { _message.value = Copy.exportFailedText(it.message ?: Copy.UNKNOWN_ERROR) }
    }

    fun import(uri: Uri) = launch {
        backup.importFrom(uri)
            .onSuccess {
                // 导入成功后清小组件状态：它存的是旧库的 foodId，新库里已不存在，
                // 不清的话小组件会一直显示已不存在的食物名，直到用户下次点击才变成“食物没了”。
                runCatching { com.meayu.fanfan.ui.widget.WidgetStateStore(fanApp).clear() }
                _message.value = Copy.importDoneText(it.foods, it.records, it.covers, it.skipped, it.coversMissing, it.rewritten)
            }
            .onFailure { _message.value = Copy.importFailedText(it.message ?: Copy.UNKNOWN_ERROR) }
    }

    // ---- 拍照同步（R2 上传，0.9.13）----

    private val _r2Uploading = MutableStateFlow(false)
    val r2Uploading: StateFlow<Boolean> = _r2Uploading.asStateFlow()

    /** >20MB 的照片：确认前不上传，取消则删掉内部副本。 */
    private val _r2PendingLarge = MutableStateFlow<PendingPhoto?>(null)
    val r2PendingLarge: StateFlow<PendingPhoto?> = _r2PendingLarge.asStateFlow()

    val r2PendingRetry: StateFlow<PendingPhoto?> = store.r2Pending.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    /** 待重传队列长度：上限 20 条，UI 之前写死「还有 1 张」，多张时口径就错了。 */
    val r2PendingCount: StateFlow<Int> = store.r2PendingQueue
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0,
        )

    fun setR2AccountId(value: String) = launch { store.setR2AccountId(value.trim()) }

    fun setR2AccessKeyId(value: String) = launch { store.setR2AccessKeyId(value.trim()) }

    fun setR2SecretAccessKey(value: String) = launch { store.setR2SecretAccessKey(value) }

    fun setR2Bucket(value: String) = launch { store.setR2Bucket(value.trim()) }

    fun setR2Prefix(value: String) = launch { store.setR2Prefix(value.trim()) }

    /** 选图回调：拷贝到内部目录 → 读 EXIF → 去重 →（大文件先确认）上传。 */
    fun onPhotoPicked(uri: Uri) {
        if (_r2Uploading.value) return
        viewModelScope.launch {
            _r2Uploading.value = true
            val outcome = runCatching { preparePhoto(uri) }
                .getOrElse { PrepareOutcome.Error(Copy.R2_READ_FAILED) }
            when (outcome) {
                is PrepareOutcome.Ready -> _message.value = doUpload(outcome.photo)
                is PrepareOutcome.AwaitingLarge -> _r2PendingLarge.value = outcome.photo
                is PrepareOutcome.Error -> _message.value = outcome.message
            }
            _r2Uploading.value = false
        }
    }

    fun confirmLargeAndUpload() {
        val photo = _r2PendingLarge.value ?: return
        _r2PendingLarge.value = null
        viewModelScope.launch {
            _r2Uploading.value = true
            _message.value = doUpload(photo)
            _r2Uploading.value = false
        }
    }

    fun cancelLarge() {
        val photo = _r2PendingLarge.value ?: return
        _r2PendingLarge.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(photo.filePath).delete() }
        }
    }

    fun retryPending() {
        val pending = r2PendingRetry.value ?: return
        if (_r2Uploading.value) return
        viewModelScope.launch {
            _r2Uploading.value = true
            _message.value = doUpload(pending)
            _r2Uploading.value = false
        }
    }

    fun abandonPending() {
        val pending = r2PendingRetry.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(pending.filePath).delete() }
            // 只出队这一条：队首语义会误删别的照片（见 SettingsStore.dequeueR2Pending）
            store.dequeueR2Pending(pending)
        }
    }

    private suspend fun readR2Config(): R2UploadConfig {
        val s = store.flow.first()
        return R2UploadConfig(
            s.r2AccountId, s.r2AccessKeyId, s.r2SecretAccessKey, s.r2Bucket, s.r2Prefix,
        )
    }

    private suspend fun preparePhoto(uri: Uri): PrepareOutcome = withContext(Dispatchers.IO) {
        val config = readR2Config()
        R2Upload.validateConfig(config)?.let { return@withContext PrepareOutcome.Error(it) }
        val app = getApplication<Application>()
        val cr = app.contentResolver
        val (displayName, sizeFromCursor) = queryNameAndSize(cr, uri)
        var ext = R2Upload.extensionOf(displayName)
        if (!R2Upload.extensionAllowed(ext)) ext = R2Upload.mimeToExtension(cr.getType(uri))
        if (!R2Upload.extensionAllowed(ext)) {
            return@withContext PrepareOutcome.Error(Copy.R2_FILE_UNSUPPORTED)
        }
        if (sizeFromCursor != null && sizeFromCursor > R2Upload.MAX_BYTES) {
            return@withContext PrepareOutcome.Error(Copy.R2_FILE_TOO_BIG)
        }
        val dir = File(app.filesDir, "r2_uploads").apply { if (!exists()) mkdirs() }
        val tmp = File(dir, "${UUID.randomUUID()}.$ext")
        var tooBig = false
        val readOk = runCatching {
            cr.openInputStream(uri)?.use { ins ->
                tmp.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = ins.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > R2Upload.MAX_BYTES) {
                            tooBig = true
                            break
                        }
                        out.write(buffer, 0, n)
                    }
                }
            } ?: throw IllegalStateException("no stream")
        }.isSuccess
        if (!readOk || tooBig || tmp.length() <= 0L) {
            runCatching { tmp.delete() }
            return@withContext PrepareOutcome.Error(
                if (tooBig) Copy.R2_FILE_TOO_BIG else Copy.R2_READ_FAILED,
            )
        }
        // EXIF 必须在任何压缩之前、从原 URI 读：封面那种 Bitmap 重编码会把 EXIF 剥掉。
        val takenAt = cr.openInputStream(uri)?.use { R2Uploader.readTakenAtUnix(it) }
        val fingerprint = R2Uploader.sha256File(tmp)
        if (fingerprint in store.r2Fingerprints.first()) {
            runCatching { tmp.delete() }
            return@withContext PrepareOutcome.Error(Copy.R2_ALREADY_UPLOADED)
        }
        val size = tmp.length()
        val suffix = UUID.randomUUID().toString().replace("-", "").take(4)
        val fileName = R2Upload.buildKeyName(takenAt, System.currentTimeMillis(), suffix, ext)
        val photo = PendingPhoto(
            filePath = tmp.absolutePath,
            key = R2Upload.fullKey(config, fileName),
            size = size,
            takenAtUnix = takenAt,
            contentType = R2Upload.contentTypeFor(ext),
        )
        if (size > R2Upload.LARGE_CONFIRM_BYTES) {
            PrepareOutcome.AwaitingLarge(photo)
        } else {
            PrepareOutcome.Ready(photo)
        }
    }

    /** 上传一份已备好的照片：成功删副本记指纹，失败记待重传并把原因给出去。 */
    private suspend fun doUpload(photo: PendingPhoto): String {
        val config = readR2Config()
        R2Upload.validateConfig(config)?.let { return it }
        val file = File(photo.filePath)
        if (!file.isFile) {
            store.dequeueR2Pending(photo)
            return Copy.R2_FAILED
        }
        return try {
            withContext(Dispatchers.IO) {
                R2Uploader.putObject(config, file, photo.key, photo.takenAtUnix, photo.contentType)
            }
            val fingerprint = withContext(Dispatchers.IO) { R2Uploader.sha256File(file) }
            store.addR2Fingerprint(fingerprint)
            runCatching { file.delete() }
            // 只出队这一张：成功路径上它可能来自队列（补传），也可能是手动新传的。
            // 以前这里弹队首，手动上传成功会把一张无关的待重传照片静默丢掉。
            store.dequeueR2Pending(photo)
            Copy.R2_UPLOADED
        } catch (e: com.meayu.fanfan.data.r2.R2UploadException) {
            store.enqueueR2Pending(photo)
            e.message ?: Copy.R2_FAILED
        } catch (e: Exception) {
            store.enqueueR2Pending(photo)
            Copy.R2_FAILED
        }
    }

    private fun queryNameAndSize(
        cr: android.content.ContentResolver,
        uri: Uri,
    ): Pair<String?, Long?> {
        var name: String? = null
        var size: Long? = null
        runCatching {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0) name = c.getString(ni)
                    if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
                }
            }
        }
        return name to size
    }

    private sealed interface PrepareOutcome {
        data class Ready(val photo: PendingPhoto) : PrepareOutcome
        data class AwaitingLarge(val photo: PendingPhoto) : PrepareOutcome
        data class Error(val message: String) : PrepareOutcome
    }

    private fun launch(block: suspend () -> Unit) {
        // 以前这里把所有 setter 的异常一律吞掉：DataStore 写失败时界面无反馈，用户以为改上了。
        viewModelScope.launch {
            runCatching { block() }.onFailure { _message.value = Copy.SAVE_FAILED }
        }
    }
}
