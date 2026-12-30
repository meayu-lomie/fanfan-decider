package com.meayu.fanfan.ui.foods

import com.meayu.fanfan.domain.Copy
import android.app.Application
import android.util.Log
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.repo.FoodRepository
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.domain.FoodKind
import com.meayu.fanfan.domain.MealBits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class FoodDraft(
    val id: Long = 0,
    val name: String = "",
    val category: String = "其他",
    val mealTypes: Int = MealBits.NONE,
    val kind: String = FoodKind.DISH,
    val tags: List<String> = emptyList(),
    val priceLevel: Int = 2,
    val spicy: Int = 0,
    val isFavorite: Boolean = false,
    val isBlocked: Boolean = false,
    val seedKey: String? = null,
    val isCustom: Boolean = true,
    val createdAt: Long = 0,
    /** 封面本地路径，见 Food.coverUri；为空表示无封面。 */
    val coverUri: String? = null,
    val loaded: Boolean = false,
)

class FoodEditViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = FoodRepository((app as FanApp).database, app.settings)

    private val _draft = MutableStateFlow(FoodDraft())
    val draft: StateFlow<FoodDraft> = _draft.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _done = MutableStateFlow(false)
    val done: StateFlow<Boolean> = _done.asStateFlow()

    /** 打开编辑页时库里的封面。保存后若它被换掉或移除，就删掉旧图，避免内部目录留孤图。 */
    private var originalCoverUri: String? = null

    /** 本次编辑中新选、但还没随保存落到食物上的封面。退出未保存时在 onCleared 里清掉。 */
    private val pendingCoverPaths = mutableSetOf<String>()

    override fun onCleared() {
        pendingCoverPaths.forEach { deleteCoverFileIfExists(it) }
        pendingCoverPaths.clear()
        super.onCleared()
    }

    fun load(foodId: Long, prefillName: String = "") {
        if (_draft.value.loaded) return
        if (foodId <= 0L) {
            _draft.value = FoodDraft(name = prefillName.trim(), loaded = true)
            return
        }
        viewModelScope.launch {
            val food = repo.get(foodId)
            if (food != null) {
                originalCoverUri = food.coverUri
                _draft.value = food.toDraft()
            } else {
                _draft.value = FoodDraft(loaded = true)
            }
        }
    }

    fun setName(value: String) = update { it.copy(name = value) }

    fun setCategory(value: String) = update { it.copy(category = value) }

    fun setMealTypes(bits: Int) = update { it.copy(mealTypes = bits) }

    fun toggleMeal(bit: Int) = update { draft ->
        val next = if ((draft.mealTypes and bit) != 0) {
            draft.mealTypes and bit.inv()
        } else {
            draft.mealTypes or bit
        }
        draft.copy(mealTypes = next)
    }

    fun setKind(value: String) = update { it.copy(kind = value) }

    fun addTag(raw: String) = update { draft ->
        // 逗号是分隔符不是要去掉的字符：以前输“清淡,辣”会存成一个“清淡辣”的怪标签，
        // 既不等于清淡也不等于辣。现在按中英文逗号拆开，逐个去重加入。
        val added = raw.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() && !draft.tags.contains(it) }
        if (added.isEmpty()) draft else draft.copy(tags = draft.tags + added)
    }

    fun removeTag(tag: String) = update { it.copy(tags = it.tags - tag) }

    fun setPrice(value: Int) = update { it.copy(priceLevel = value.coerceIn(1, 3)) }

    fun setSpicy(value: Int) = update { it.copy(spicy = value.coerceIn(0, 3)) }

    fun toggleFavorite() = update { it.copy(isFavorite = !it.isFavorite) }

    fun toggleBlocked() = update { it.copy(isBlocked = !it.isBlocked) }

    fun clearCover() = update { it.copy(coverUri = null) }

    /**
     * 从系统选图器拿到 content Uri 后，立刻转存为应用内部 covers/ 下的压缩 JPEG。
     * 不直接存 content Uri：那种 Uri 在重启或权限回收后可能失效，且换设备备份也带不走。
     * 选图器本身不需要存储权限，所以零权限承诺不受影响。
     */
    fun setCoverImage(uri: Uri) {
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { saveCoverImage(uri) } }
                .onSuccess { path ->
                    pendingCoverPaths.add(path)
                    update { it.copy(coverUri = path) }
                }
                .onFailure { _message.value = Copy.COVER_SAVE_FAILED }
        }
    }

    private fun saveCoverImage(uri: Uri): String {
        val app = getApplication<Application>()
        val dir = File(app.filesDir, "covers").apply { if (!exists()) mkdirs() }
        val outFile = File(dir, "${UUID.randomUUID()}.jpg")
        try {
            // 先只读尺寸再采样解码：直接全尺寸 decode 再缩放，超大图在低内存设备上还没缩就可能 OOM。
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IllegalStateException("读不到这张图片")
            var sample = 1
            val maxDim = 1024
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: throw IllegalStateException("读不到这张图片")
            val longest = maxOf(decoded.width, decoded.height)
            val scaled = if (longest > maxDim) {
                val scale = maxDim.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(decoded, maxOf(1, (decoded.width * scale).toInt()), maxOf(1, (decoded.height * scale).toInt()), true)
            } else {
                decoded
            }
            try {
                FileOutputStream(outFile).use { out ->
                    if (!scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)) {
                        throw IllegalStateException("图片压缩失败")
                    }
                }
            } finally {
                // 压缩完就不再需要像素数据：原图和缩放图都要回收，只是不重复回收同一张。
                if (scaled !== decoded) decoded.recycle()
                scaled.recycle()
            }
            return outFile.absolutePath
        } catch (e: Exception) {
            outFile.delete()
            throw e
        }
    }

    private fun deleteCoverFileIfExists(path: String?) {
        if (path.isNullOrBlank()) return
        val file = File(path)
        // 删不掉只记日志、不让清理失败拖垮保存/删除主流程，孤图下次换图时还会再试。
        if (file.exists() && !file.delete()) {
            Log.w("FoodEdit", "封面旧图删不掉：$path")
        }
    }

    fun save() {
        val draft = _draft.value
        if (draft.name.isBlank()) {
            _message.value = Copy.FOOD_NAME_EMPTY
            return
        }
        viewModelScope.launch {
            // 同名检查：名字按保存时去空格后的结果比对，排除自己这一条。
            val existing = runCatching { repo.getByName(draft.name.trim()) }.getOrNull()
            if (existing != null && existing.id != draft.id) {
                _message.value = Copy.FOOD_NAME_DUPLICATE
                return@launch
            }
            runCatching { repo.save(draft.toFood()) }
                .onSuccess {
                    // 换图或移除后，旧图不再被任何食物引用，顺手删掉。
                    if (originalCoverUri != null && originalCoverUri != draft.coverUri) {
                        deleteCoverFileIfExists(originalCoverUri)
                    }
                    // 当前封面已落库，不再是“待清理的新图”。
                    draft.coverUri?.let { pendingCoverPaths.remove(it) }
                    _done.value = true
                }
                .onFailure { _message.value = Copy.SAVE_FAILED }
        }
    }

    fun delete() {
        val draft = _draft.value
        if (draft.id <= 0L) {
            _done.value = true
            return
        }
        viewModelScope.launch {
            runCatching { repo.delete(draft.toFood()) }
                .onSuccess {
                    deleteCoverFileIfExists(draft.coverUri)
                    deleteCoverFileIfExists(originalCoverUri)
                    // 以前这里只 clear 集合：一次编辑里选图 A 再换图 B、未保存直接删除时，
                    // A 既没落库又没被删，永久残留在 covers/。先删再清。
                    pendingCoverPaths.forEach { deleteCoverFileIfExists(it) }
                    pendingCoverPaths.clear()
                    _done.value = true
                }
                .onFailure { _message.value = Copy.DELETE_FAILED }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    private fun update(block: (FoodDraft) -> FoodDraft) {
        _draft.value = block(_draft.value)
    }

    private fun Food.toDraft() = FoodDraft(
        id = id,
        name = name,
        category = category,
        mealTypes = mealTypes,
        kind = kind,
        tags = com.meayu.fanfan.domain.normalizeTags(tags),
        priceLevel = priceLevel,
        spicy = spicy,
        isFavorite = isFavorite,
        isBlocked = isBlocked,
        seedKey = seedKey,
        isCustom = isCustom,
        createdAt = createdAt,
        coverUri = coverUri,
        loaded = true,
    )

    private fun FoodDraft.toFood() = Food(
        id = id,
        name = name.trim(),
        category = category,
        mealTypes = mealTypes,
        tags = com.meayu.fanfan.domain.joinTags(com.meayu.fanfan.domain.normalizeTags(tags.joinToString(","))),
        kind = kind,
        priceLevel = priceLevel,
        spicy = spicy,
        seedKey = seedKey,
        isCustom = if (id == 0L) true else isCustom,
        isFavorite = isFavorite,
        isBlocked = isBlocked,
        lastEatenAt = null,
        eatenCount = 0,
        createdAt = createdAt,
        coverUri = coverUri,
    )
}
