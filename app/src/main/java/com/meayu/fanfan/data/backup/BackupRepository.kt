package com.meayu.fanfan.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.meayu.fanfan.data.prefs.SettingsStore
import com.meayu.fanfan.data.room.AppDatabase
import com.meayu.fanfan.data.room.EatRecord
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class BackupSummary(
    val foods: Int,
    val records: Int,
    val skipped: Int,
    /** zip 导入/导出时实际拷回/打包的封面数；纯 JSON 路径恒为 0（JSON 从不承诺封面）。 */
    val covers: Int = 0,
    /** zip 导入时映射里有、但包里缺图的封面数；缺图不导致导入失败，该食物只变占位。 */
    val coversMissing: Int = 0,
    /** 导入时把非法 kind/category 改写的条数。 */
    val rewritten: Int = 0,
)

/**
 * 备份的 IO 部分。映射与校验在 BackupMapper（可单测），这里只负责读写和事务。
 *
 * 格式（0.8 起）：
 * - 导出一律是 zip：backup.json（version=2，coverUri 置空）+ covers.json（旧食物 id → 包内文件名）
 *   + covers/ 下的 jpg 文件（只打包磁盘上真实存在的那几张）。
 *     注意：这里不能写成 covers/ 加星号加 .jpg 的通配写法——Kotlin 的块注释
 *     支持嵌套，通配符前面的斜杠星号会被算成又开了一层注释，导致本文件
 *     后面的类全被吞进注释，编译报 Unclosed comment，BackupRepository
 *     也随之无法解析。0.9.1 修的就是这个坑。
 * - 导入按内容区分：开头是 PK（zip 魔数）就走 zip，否则走旧 JSON；文件名后缀只作参考，不单独作准。
 * - 旧 JSON v1 照样能导入：coverUri 是原设备绝对路径，新设备上文件不存在时只显示占位，不失败。
 * - 安全：zip 条目名绝不直接当磁盘路径用；只接受 covers/ 下无 .. 的简单文件名，
 *   导入时一律以新 UUID 文件名拷回内部 covers/；单张封面超过 10MB 直接跳过（编辑器产出的
 *   1024px JPEG 远小于这个数，超了基本是被改过的包）。
 */
class BackupRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val settingsStore: SettingsStore,
) {

    /** 手动导出：写到用户在系统文件选择器里选的位置，成功后刷新“上次备份时间”。 */
    suspend fun exportTo(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: error("打不开目标文件")
            val summary = out.use { writeZipToStream(it) }
            settingsStore.setLastBackupAt(System.currentTimeMillis())
            summary
        }
    }

    /** 自动备份：写到应用内部 backups/，成功后刷新“上次备份时间”，只留最近 3 份。 */
    suspend fun createAutoBackup(): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val file = createBackupFile()
            settingsStore.setLastBackupAt(file.lastModified())
            pruneAutoBackups(File(context.filesDir, BACKUPS_DIR))
            file
        }
    }

    /**
     * 只写内部备份文件，不刷新 lastBackupAt。分享用它：用户在分享选择器里取消时，
     * 不能因为“先造了一份内部文件”就把 7 天横幅压后 7 天——内部文件离了本机就没了，
     * 只有真正导出（手动导出、自动备份）才算一次备份。
     */
    private suspend fun createBackupFile(): File {
        val dir = File(context.filesDir, BACKUPS_DIR).apply { if (!exists()) mkdirs() }
        val stamp = System.currentTimeMillis()
        val target = File(dir, "fanfan-backup-$stamp.zip")
        // 先写临时文件再改名：写盘中途被杀时，目标位置不会留一个截断的 zip 被当成“最新备份”分享出去。
        val temp = File(dir, "fanfan-backup-$stamp.tmp")
        try {
            temp.outputStream().use { out -> writeZipToStream(out) }
            if (!temp.renameTo(target)) error("自动备份改名失败")
            return target
        } finally {
            if (temp.exists()) runCatching { temp.delete() }
        }
    }

    /** 从 fanfan-backup-<millis>.zip 里取时间戳；取不到时返回 null，调用方再回落。 */
    private fun backupStampOf(name: String): Long? =
        name.removePrefix("fanfan-backup-").removeSuffix(".zip").toLongOrNull()

    fun latestAutoBackup(): File? {
        val dir = File(context.filesDir, BACKUPS_DIR)
        if (!dir.exists()) return null
        // 按文件名时间戳排，不按 lastModified：系统时钟回拨时，刚写好的文件可能因为
        // lastModified 最旧而被误判为最老；文件名时间戳是写盘时定的，不受回拨影响。
        // 另外只判长度大于 0 不够：截断的 zip 也大于 0，必须能打开且含 backup.json 才算可用。
        return dir.listFiles { f -> f.name.startsWith("fanfan-backup-") && f.name.endsWith(".zip") }
            ?.sortedByDescending { backupStampOf(it.name) ?: it.lastModified() }
            ?.firstOrNull { isReadableZip(it) }
    }

    private fun isReadableZip(file: File): Boolean = runCatching {
        java.util.zip.ZipFile(file).use { zip ->
            zip.getEntry("backup.json") != null
        }
    }.getOrDefault(false)

    /** 首页横幅“分享最新备份”：只分享已有文件；没有时先现做一份内部文件再分享，
     *  但分享动作本身不刷新 lastBackupAt（见 createBackupFile 的说明）。 */
    suspend fun shareLatestBackup(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val file = latestAutoBackup() ?: createBackupFile()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, com.meayu.fanfan.domain.Copy.SHARE_BACKUP_CHOOSER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    suspend fun importFrom(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            // 流式落临时文件，避免整包进内存导致 OOM（P0-1）
            val tmp = File(context.cacheDir, "fanfan-import-${System.currentTimeMillis()}.tmp")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { out -> input.copyTo(out, 64 * 1024) }
                } ?: error("打不开备份文件")
                if (!tmp.isFile || tmp.length() == 0L) error("打不开备份文件")
                BufferedInputStream(FileInputStream(tmp)).use { bis ->
                    val b1 = bis.read()
                    val b2 = bis.read()
                    val isZip = b1 == 'P'.code && b2 == 'K'.code
                    // 注：已读 2 字节，重新按文件头判断时直接按长度>=2 且魔数
                    if (isZip) {
                        importZip(tmp)
                    } else {
                        importJson(tmp.readText(Charsets.UTF_8))
                    }
                }
            } finally {
                runCatching { tmp.delete() }
            }
        }
    }

    // ---------- zip 写 ----------

    private suspend fun writeZipToStream(out: java.io.OutputStream): BackupSummary {
        val foods = db.foodDao().allOnce()
        val records = db.eatRecordDao().allOnce()
        val kitchenDishes = db.kitchenDishDao().allOnce()
        val settings = settingsStore.flow.first()
        val exportedAt = System.currentTimeMillis()
        val full = BackupMapper.toBackup(foods, records, settings, exportedAt, kitchenDishes)
        // zip 里的 backup.json 不写原设备绝对路径：置空，封面走 covers.json 映射。
        val zipFile = full.copy(
            version = BackupMapper.VERSION,
            foods = full.foods.map { it.copy(coverUri = null) },
        )
        // 先收集封面映射，只做文件存在/大小检查，不读入内存
        val mappings = mutableListOf<CoverMapping>()
        val coverFiles = mutableListOf<Pair<String, File>>()
        var coversMissing = 0
        val coversDir = File(context.filesDir, "covers").canonicalFile
        foods.forEach { food ->
            val path = food.coverUri?.takeIf { it.isNotBlank() } ?: return@forEach
            val source = File(path)
            // 只打包内部 covers/ 下的文件：v1 导入带进来的任意路径如果原样入库了，
            // 这里也不能把它打进 zip 分享出去。路径用 canonical 比对，防止 ../ 绕过。
            val insideCovers = runCatching { source.canonicalFile.path.startsWith(coversDir.path + File.separator) }.getOrDefault(false)
            if (!insideCovers || !source.isFile) {
                coversMissing += 1
                return@forEach
            }
            if (source.length() > MAX_COVER_BYTES) {
                coversMissing += 1
                return@forEach
            }
            // 只打包 jpg/png，其他（webp 等）按缺图计数，避免导出 webp、导入却拒 webp 的自相矛盾。
            if (source.extension.lowercase() !in setOf("jpg", "jpeg", "png")) {
                coversMissing += 1
                return@forEach
            }
            val entryName = "covers/${UUID.randomUUID()}.jpg"
            mappings.add(CoverMapping(food.id, entryName))
            coverFiles.add(entryName to source)
        }
        // 流式写 zip：不落内存中转，封面边读边写
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("backup.json"))
            zip.write(backupJson.encodeToString(zipFile).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("covers.json"))
            zip.write(backupJson.encodeToString(CoversFile(mappings)).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            coverFiles.forEach { (name, source) ->
                try {
                    zip.putNextEntry(ZipEntry(name))
                    FileInputStream(source).use { input -> input.copyTo(zip, 64 * 1024) }
                    zip.closeEntry()
                } catch (e: Exception) {
                    Log.w(TAG, "封面打包失败，已跳过该张")
                    coversMissing += 1
                    // 这张没写进包，对应的映射必须撤回：否则 summary 会把它同时算成
                    // “已打包”和“缺失”，covers + coversMissing 会超过实际张数。
                    mappings.removeAll { it.file == name }
                    runCatching { zip.closeEntry() }
                }
            }
        }
        return BackupSummary(full.foods.size, full.records.size, 0, covers = mappings.size, coversMissing = coversMissing)
    }

    private fun pruneAutoBackups(dir: File) {
        val files = dir.listFiles { f -> f.name.startsWith("fanfan-backup-") && f.name.endsWith(".zip") }
            ?.sortedByDescending { backupStampOf(it.name) ?: it.lastModified() } ?: return
        files.drop(KEEP_AUTO_BACKUPS).forEach { runCatching { it.delete() } }
    }

    // ---------- 导入 ----------

    private suspend fun importJson(text: String): BackupSummary {
        val file = backupJson.decodeFromString<BackupFile>(text)
        return importPlan(file, coverFiles = emptyMap())
    }

    private suspend fun importZip(zipFile: File): BackupSummary {
        var backupText: String? = null
        var coversText: String? = null
        // 封面落临时文件，不进内存（P0-1）
        val cacheDir = File(context.cacheDir, "fanfan-covers-${System.currentTimeMillis()}")
            .apply { if (!exists()) mkdirs() }
        val coverFiles = mutableMapOf<String, File>()
        try {
            ZipInputStream(FileInputStream(zipFile)).use { zip ->
                var entry = zip.nextEntry
                var entryCount = 0
                while (entry != null) {
                    entryCount++
                    if (entryCount > MAX_ZIP_ENTRIES) error("zip 条目超过上限")
                    when (entry.name) {
                        "backup.json" -> {
                            val bytes = zip.readBytes()
                            if (bytes.size > MAX_BACKUP_JSON_BYTES) error("backup.json 超出安全大小")
                            backupText = bytes.toString(Charsets.UTF_8)
                        }
                        "covers.json" -> {
                            val bytes = zip.readBytes()
                            if (bytes.size > MAX_COVERS_JSON_BYTES) error("covers.json 超出安全大小")
                            coversText = bytes.toString(Charsets.UTF_8)
                        }
                        else -> {
                            if (isSafeCoverEntry(entry.name)) {
                                val tmp = File(cacheDir, "${UUID.randomUUID()}.tmp")
                                var written = 0L
                                var over = false
                                FileOutputStream(tmp).use { out ->
                                    val buf = ByteArray(64 * 1024)
                                    while (true) {
                                        val n = zip.read(buf)
                                        if (n < 0) break
                                        written += n
                                        if (written > MAX_COVER_BYTES) { over = true; break }
                                        out.write(buf, 0, n)
                                    }
                                }
                                if (!over && tmp.length() <= MAX_COVER_BYTES) {
                                    coverFiles[entry.name] = tmp
                                } else {
                                    runCatching { tmp.delete() }
                                }
                            }
                            // 不合规或超大的条目直接跳过
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            val text = backupText ?: error("zip 里没有 backup.json")
            val file = backupJson.decodeFromString<BackupFile>(text)
            val mappings = coversText?.let {
                runCatching { backupJson.decodeFromString<CoversFile>(it).covers }.onFailure {
                    Log.w(TAG, "covers.json 解析失败，按无封面导入")
                }.getOrDefault(emptyList())
            } ?: emptyList()
            return importPlan(file, coverFiles, mappings)
        } finally {
            coverFiles.values.forEach { runCatching { it.delete() } }
            runCatching { cacheDir.delete() }
        }
    }

    private suspend fun importPlan(
        file: BackupFile,
        coverFiles: Map<String, File>,
        mappings: List<CoverMapping> = emptyList(),
    ): BackupSummary {
        // planImport 先做全部内容校验：它抛异常时原数据还没动，这是“导入失败原数据没动”的第一道防线。
        val plan = BackupMapper.planImport(file, System.currentTimeMillis())
        // 快照：清库前把当前食物、历史、设置、小厨房记下来。Room 事务只包得住数据库，
        // 设置和封面写回在事务外，万一事后步骤失败，用快照把数据库和设置恢复回去，
        // 不再出现“界面报失败、旧数据其实已经没了”的状态。小厨房也要进快照/恢复，
        // 否则事后步骤抛异常时小厨房会被导入内容替换，“原数据没动”就不成立。
        val snapshotFoods = db.foodDao().allOnce()
        val snapshotRecords = db.eatRecordDao().allOnce()
        val snapshotKitchenDishes = db.kitchenDishDao().allOnce()
        val snapshotSettings = settingsStore.flow.first()
        val snapshotLastBackupAt = snapshotSettings.lastBackupAt
        // v1 旧 JSON 的 coverUri 只接受内部 covers/ 下的路径，其余置空变占位。
        // v2 的 backup.json 里这一列本来就是空，走映射，不用这里处理。
        val coversDirPath = File(context.filesDir, "covers").canonicalFile.path + File.separator
        val foodsToInsert = if (file.version == 1) {
            plan.foods.map { food ->
                val uri = food.coverUri
                if (uri != null && runCatching { File(uri).canonicalFile.path.startsWith(coversDirPath) }.getOrDefault(false)) {
                    food
                } else {
                    food.copy(coverUri = null)
                }
            }
        } else {
            plan.foods
        }
        try {
            val idMap = mutableMapOf<Long, Long>()
            var insertedRecords = 0
            db.withTransaction {
                db.eatRecordDao().clear()
                db.foodDao().clear()
                db.kitchenDishDao().clear()
                plan.kitchenDishes.forEach { db.kitchenDishDao().insert(it) }
                file.foods.forEachIndexed { index, old ->
                    val newId = db.foodDao().insert(foodsToInsert[index])
                    idMap[old.id] = newId
                }
                plan.records.forEach { pending ->
                    val newFoodId = idMap[pending.oldFoodId] ?: return@forEach
                    db.eatRecordDao().insert(
                        EatRecord(
                            foodId = newFoodId,
                            mealType = pending.mealType,
                            eatenAt = pending.eatenAt,
                            rating = pending.rating,
                            ratedAt = pending.ratedAt,
                        ),
                    )
                    insertedRecords += 1
                }
                db.foodDao().recomputeAggregates()
            }
            settingsStore.applyAll(plan.settings)
            // exportedAt 钳制：0 或负数按 0 算（从未备份，横幅会正常催）；未来时间按现在算，
            // 不让源设备时钟超前把横幅压制到未来。
            val nowMillis = System.currentTimeMillis()
            val backupTime = when {
                file.exportedAt <= 0L -> 0L
                file.exportedAt > nowMillis -> nowMillis
                else -> file.exportedAt
            }
            settingsStore.setLastBackupAt(backupTime)
            // 封面在事务外处理：只改 coverUri 一列，不碰重算出来的 lastEatenAt / eatenCount。
            var coversImported = 0
            var coversMissing = 0
            val coversDir = File(context.filesDir, "covers").apply { if (!exists()) mkdirs() }
            mappings.forEach { mapping ->
                val newId = idMap[mapping.foodId] ?: return@forEach
                val src = coverFiles[mapping.file]
                if (src == null || !src.isFile) {
                    coversMissing += 1
                    return@forEach
                }
                // 扩展名大小写不敏感：covers/xxx.JPG 在 zip 校验里是小写比对，这里也要小写比对，
                // 否则会回退成 .jpg，和校验规则打架。
                val ext = mapping.file.substringAfterLast('.', "jpg").lowercase()
                    .takeIf { it in setOf("jpg", "jpeg", "png") } ?: "jpg"
                val target = File(coversDir, "${UUID.randomUUID()}.$ext")
                runCatching {
                    FileInputStream(src).use { input ->
                        FileOutputStream(target).use { out -> input.copyTo(out, 64 * 1024) }
                    }
                }.onSuccess {
                    db.foodDao().setCover(newId, target.absolutePath)
                    coversImported += 1
                }.onFailure {
                    Log.w(TAG, "封面写回失败，已跳过该张")
                    runCatching { target.delete() }
                    coversMissing += 1
                }
            }
            // 小组件状态的清理不在这里：data 层不依赖 ui 层，导入成功后由调用方（设置页）清小组件状态。
            // 导入成功后才清理孤儿封面：反复导入不再让 covers/ 越来越大。
            // 只删 covers/ 下且不再被任何食物引用的文件，新拷回的封面和旧设备留下的在用封面都不动。
            runCatching {
                val referenced = db.foodDao().allOnce().mapNotNull { it.coverUri }.toSet()
                coversDir.listFiles()?.forEach { f ->
                    if (f.isFile && f.absolutePath !in referenced) runCatching { f.delete() }
                }
            }
            return BackupSummary(
                foods = plan.foods.size,
                records = insertedRecords,
                skipped = plan.skippedRecords,
                covers = coversImported,
                coversMissing = coversMissing,
                rewritten = plan.rewrittenCount,
            )
        } catch (e: Exception) {
            // 事后步骤失败：尽力把数据库和设置恢复成导入前。恢复成功时原样抛导入错误，
            // 调用方提示“原数据没动”才是真的；恢复也失败时必须换一条错误，绝不能再说原数据没动。
            val restored = runCatching<Unit> {
                db.withTransaction {
                    db.eatRecordDao().clear()
                    db.foodDao().clear()
                    db.kitchenDishDao().clear()
                    snapshotKitchenDishes.forEach { db.kitchenDishDao().insert(it) }
                    db.foodDao().insertAll(snapshotFoods)
                    snapshotRecords.forEach { db.eatRecordDao().insert(it) }
                    db.foodDao().recomputeAggregates()
                }
                settingsStore.applyAll(snapshotSettings)
                settingsStore.setLastBackupAt(snapshotLastBackupAt)
                // 失败路径也清理孤儿：本次新拷入但没被引用的封面避免驻留膨胀。
                runCatching {
                    val coversDirNow = File(context.filesDir, "covers")
                    val referenced = db.foodDao().allOnce().mapNotNull { it.coverUri }.toSet()
                    coversDirNow.listFiles()?.forEach { f ->
                        if (f.isFile && f.absolutePath !in referenced) runCatching { f.delete() }
                    }
                }
            }.onFailure { Log.e(TAG, "导入失败后恢复原数据失败", it) }.isSuccess
            if (restored) throw e
            throw IllegalStateException("导入失败，且原数据恢复失败，请立即用原来的备份文件重新导入一次", e)
        }
    }

    private fun isSafeCoverEntry(name: String): Boolean {
        if (!name.startsWith("covers/")) return false
        val base = name.removePrefix("covers/")
        if (base.isEmpty() || base.contains('/') || base.contains('\\') || base.contains("..")) return false
        val ext = base.substringAfterLast('.', "")
        return ext.lowercase() in setOf("jpg", "jpeg", "png")
    }

    private companion object {
        const val TAG = "Backup"
        const val BACKUPS_DIR = "backups"
        const val KEEP_AUTO_BACKUPS = 3
        const val MAX_COVER_BYTES = 10 * 1024 * 1024
        const val MAX_BACKUP_JSON_BYTES = 20 * 1024 * 1024
        const val MAX_COVERS_JSON_BYTES = 2 * 1024 * 1024
        const val MAX_ZIP_ENTRIES = 5000
    }
}
