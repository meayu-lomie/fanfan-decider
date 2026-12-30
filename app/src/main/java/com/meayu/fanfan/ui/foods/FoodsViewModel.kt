package com.meayu.fanfan.ui.foods

import com.meayu.fanfan.domain.BatchFoodInput
import com.meayu.fanfan.domain.BatchFoodInput.toFood
import com.meayu.fanfan.domain.Copy
import com.meayu.fanfan.domain.TemplatePack
import com.meayu.fanfan.domain.TemplatePackFile
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.meayu.fanfan.FanApp
import com.meayu.fanfan.data.repo.FoodRepository
import com.meayu.fanfan.data.repo.KitchenRepository
import com.meayu.fanfan.data.room.Food
import com.meayu.fanfan.ui.common.Quad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class FoodsTab { ALL, FAVORITE, BLOCKED }

/** 模板导入弹窗里的一组：组名 + 总道数 + 库里还没有的道数（已有的同名菜导入时会跳过）。 */
data class TemplateGroupUi(
    val id: String,
    val label: String,
    val total: Int,
    val fresh: Int,
)

data class FoodsUiState(
    val query: String = "",
    val category: String? = null,
    val tab: FoodsTab = FoodsTab.ALL,
    val items: List<Food> = emptyList(),
    val total: Int = 0,
    val categoryCounts: Map<String, Int> = emptyMap(),
    val kitchenNames: Set<String> = emptySet(),
    val message: String? = null,
    // 模板菜导入弹窗（1.3.4）
    val templateDialogOpen: Boolean = false,
    val templateGroups: List<TemplateGroupUi> = emptyList(),
    val templateSelected: Set<String> = emptySet(),
    // 批量粘贴弹窗（1.3.4）
    val batchDialogOpen: Boolean = false,
    val batchInput: String = "",
    // 「清掉模板菜」确认弹窗（1.3.4）
    val cleanDialogOpen: Boolean = false,
    val cleanCandidateCount: Int = 0,
    // 刚导入完模板菜：Snackbar 带「撤销」（3.5 秒）
    val canUndoTemplate: Boolean = false,
    // 展现形式：索引卡列表 / 两列网格（1.3.4）
    val viewMode: FoodsViewMode = FoodsViewMode.LIST,
) {
    /** 当前勾选组里能真正加进来的道数（已有名字的跳过）。 */
    val templateImportCount: Int
        get() = templateGroups.filter { it.id in templateSelected }.sumOf { it.fresh }
}

class FoodsViewModel(app: Application) : AndroidViewModel(app) {

    private val fanApp = app as FanApp
    private val repo = FoodRepository(fanApp.database, fanApp.settings)
    private val kitchenRepo = KitchenRepository(fanApp.database)

    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<String?>(null)
    private val tab = MutableStateFlow(FoodsTab.ALL)

    private val _state = MutableStateFlow(FoodsUiState())
    val state: StateFlow<FoodsUiState> = _state.asStateFlow()

    /** 模板菜库解析结果缓存：assets 文件只读一次。 */
    private var templatePack: TemplatePackFile? = null

    init {
        // 读一次本机存的视图偏好（默认列表）
        viewModelScope.launch {
            val saved = runCatching { fanApp.settings.flow.first().foodsViewMode }.getOrDefault("list")
            _state.update { it.copy(viewMode = FoodsViewMode.fromId(saved)) }
        }
        viewModelScope.launch {
            // 先合并两张表，再复用四路 Quad combine（combine 五路重载在类型推断上不稳定）
            combine(
                combine(repo.observeAll(), kitchenRepo.observeAll()) { foods, dishes ->
                    Pair(foods, dishes.map { it.name }.toSet())
                },
                query,
                category,
                tab,
            ) { pair, q, c, t -> Quad(pair, q, c, t) }.collect { (pair, q, c, t) ->
                val (foods, kitchenNames) = pair
                val filtered = filterFoods(foods, q, c, t)

                _state.update {
                    it.copy(
                        items = filtered,
                        total = foods.size,
                        categoryCounts = foods.groupingBy { it.category }.eachCount(),
                        kitchenNames = kitchenNames,
                        query = q,
                        category = c,
                        tab = t,
                    )
                }
            }
        }
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun setCategory(value: String?) {
        category.value = value
    }

    fun setTab(value: FoodsTab) {
        tab.value = value
    }

    /** 列表 / 网格切换：先切界面状态，再把选择写进本机偏好（写失败只记日志，不拦切换）。 */
    fun toggleViewMode() {
        val next = _state.value.viewMode.toggled()
        _state.update { it.copy(viewMode = next) }
        viewModelScope.launch {
            runCatching { fanApp.settings.setFoodsViewMode(next.id) }
                .onFailure { android.util.Log.w("Foods", "保存视图偏好失败", it) }
        }
    }

    /** 食物库一键加入小厨房：同名已在小厨房就只提示，不重复建。 */
    fun addToKitchen(food: Food) {
        viewModelScope.launch {
            runCatching { kitchenRepo.addFromFood(food) }
                .onSuccess { id ->
                    _state.update {
                        it.copy(message = if (id == null) Copy.alreadyInKitchenText(food.name) else Copy.ADDED_TO_KITCHEN)
                    }
                }
                .onFailure { _state.update { it.copy(message = Copy.ADD_TO_KITCHEN_FAILED) } }
        }
    }

    // ---- 模板菜（1.3.4）----

    /** 打开模板菜弹窗：读 assets 模板并按当前菜单算每组还能加几道，默认勾选有可加项的分组。 */
    fun openTemplateDialog() {
        viewModelScope.launch {
            runCatching {
                val pack = templatePack ?: withContext(Dispatchers.IO) { loadTemplatePack() }
                    .also { templatePack = it }
                val existingNames = fanApp.database.foodDao().allOnce().map { it.name }.toSet()
                pack.groups.map { g ->
                    TemplateGroupUi(
                        id = g.id,
                        label = g.label,
                        total = g.items.size,
                        fresh = g.items.count { it.name !in existingNames },
                    )
                }
            }.onSuccess { groups ->
                _state.update {
                    it.copy(
                        templateDialogOpen = true,
                        templateGroups = groups,
                        templateSelected = groups.filter { g -> g.fresh > 0 }.map { it.id }.toSet(),
                    )
                }
            }.onFailure { _state.update { it.copy(message = Copy.TEMPLATE_LOAD_FAILED) } }
        }
    }

    fun toggleTemplateGroup(id: String) {
        _state.update { s ->
            val next = if (id in s.templateSelected) s.templateSelected - id else s.templateSelected + id
            s.copy(templateSelected = next)
        }
    }

    fun closeTemplateDialog() {
        _state.update { it.copy(templateDialogOpen = false) }
    }

    /**
     * 导入勾选组的模板菜：一次事务里按已有名字过滤后插入，全部共用 createdAt = now 作为批次时间，
     * 并把批次时间记进设置（撤销/清理靠它认人）。空导入不写批次，免得顶掉上一批的撤销入口。
     */
    fun importTemplate() {
        val pack = templatePack ?: return
        val selected = _state.value.templateSelected
        viewModelScope.launch {
            runCatching {
                val db = fanApp.database
                val now = System.currentTimeMillis()
                var inserted = 0
                db.withTransaction {
                    val existingNames = db.foodDao().allOnce().map { it.name }.toSet()
                    val fresh = TemplatePack.toFoods(pack.groups, selected, existingNames, now)
                    if (fresh.isNotEmpty()) {
                        db.foodDao().insertAll(fresh)
                        inserted = fresh.size
                        fanApp.settings.setTemplateImportAt(now)
                    }
                }
                inserted
            }.onSuccess { inserted ->
                _state.update {
                    it.copy(
                        templateDialogOpen = false,
                        message = if (inserted > 0) Copy.templateAddedText(inserted) else Copy.TEMPLATE_IMPORT_EMPTY,
                        canUndoTemplate = inserted > 0,
                    )
                }
            }.onFailure {
                _state.update { it.copy(templateDialogOpen = false, message = Copy.TEMPLATE_IMPORT_FAILED) }
            }
        }
    }

    /** 撤销刚导入的模板菜：只删那一批里没吃过、没收藏、没封印、没封面的行。 */
    fun undoTemplateImport() {
        viewModelScope.launch {
            runCatching {
                val db = fanApp.database
                val batchAt = fanApp.settings.flow.first().templateImportAt
                var removed = 0
                db.withTransaction {
                    val candidates = TemplatePack.cleanCandidates(db.foodDao().allOnce(), batchAt)
                    candidates.forEach { db.foodDao().delete(it) }
                    removed = candidates.size
                    if (removed > 0) fanApp.settings.setTemplateImportAt(0L)
                }
                removed
            }.onSuccess { removed ->
                _state.update {
                    it.copy(
                        canUndoTemplate = false,
                        message = if (removed > 0) Copy.TEMPLATE_UNDONE else Copy.TEMPLATE_CLEAN_NONE,
                    )
                }
            }.onFailure {
                _state.update { it.copy(canUndoTemplate = false, message = Copy.UNDO_FAILED) }
            }
        }
    }

    /** 打开「清掉模板菜」确认：先算这一批里还剩几道没动过的，0 道就直接提示。 */
    fun openCleanDialog() {
        viewModelScope.launch {
            runCatching {
                val batchAt = fanApp.settings.flow.first().templateImportAt
                TemplatePack.cleanCandidates(fanApp.database.foodDao().allOnce(), batchAt).size
            }.onSuccess { n ->
                if (n > 0) {
                    _state.update { it.copy(cleanDialogOpen = true, cleanCandidateCount = n) }
                } else {
                    _state.update { it.copy(message = Copy.TEMPLATE_CLEAN_NONE) }
                }
            }.onFailure { _state.update { it.copy(message = Copy.TEMPLATE_CLEAN_FAILED) } }
        }
    }

    fun closeCleanDialog() {
        _state.update { it.copy(cleanDialogOpen = false) }
    }

    /** 确认清掉模板菜：同撤销口径，删完把批次指针归零。 */
    fun confirmCleanTemplate() {
        viewModelScope.launch {
            runCatching {
                val db = fanApp.database
                val batchAt = fanApp.settings.flow.first().templateImportAt
                var removed = 0
                db.withTransaction {
                    val candidates = TemplatePack.cleanCandidates(db.foodDao().allOnce(), batchAt)
                    candidates.forEach { db.foodDao().delete(it) }
                    removed = candidates.size
                    if (removed > 0) fanApp.settings.setTemplateImportAt(0L)
                }
                removed
            }.onSuccess { removed ->
                _state.update {
                    it.copy(
                        cleanDialogOpen = false,
                        message = if (removed > 0) Copy.templateCleanDoneText(removed) else Copy.TEMPLATE_CLEAN_NONE,
                    )
                }
            }.onFailure {
                _state.update { it.copy(cleanDialogOpen = false, message = Copy.TEMPLATE_CLEAN_FAILED) }
            }
        }
    }

    // ---- 批量粘贴（1.3.4）----

    fun openBatchDialog() {
        _state.update { it.copy(batchDialogOpen = true) }
    }

    fun closeBatchDialog() {
        _state.update { it.copy(batchDialogOpen = false, batchInput = "") }
    }

    fun setBatchInput(value: String) {
        _state.update { it.copy(batchInput = value) }
    }

    /** 批量添加：解析文本 → 过滤已有名字 → 一次事务插入；全重复时弹窗留着让用户改。 */
    fun batchAdd() {
        val drafts = BatchFoodInput.parse(_state.value.batchInput)
        if (drafts.isEmpty()) {
            _state.update { it.copy(message = Copy.BATCH_ADD_EMPTY) }
            return
        }
        viewModelScope.launch {
            runCatching {
                val db = fanApp.database
                val now = System.currentTimeMillis()
                var added = 0
                db.withTransaction {
                    val existingNames = db.foodDao().allOnce().map { it.name }.toSet()
                    val fresh = drafts.filter { it.name !in existingNames }
                    if (fresh.isNotEmpty()) {
                        db.foodDao().insertAll(fresh.map { it.toFood(now) })
                        added = fresh.size
                    }
                }
                added
            }.onSuccess { added ->
                val skipped = drafts.size - added
                _state.update {
                    it.copy(
                        batchDialogOpen = if (added > 0) false else it.batchDialogOpen,
                        batchInput = if (added > 0) "" else it.batchInput,
                        message = Copy.batchAddResult(added, skipped),
                    )
                }
            }.onFailure { _state.update { it.copy(message = Copy.BATCH_ADD_FAILED) } }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null, canUndoTemplate = false) }
    }

    private fun loadTemplatePack(): TemplatePackFile {
        val text = getApplication<Application>().assets.open(TemplatePack.ASSET_NAME)
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        return TemplatePack.parse(text)
    }
}

/**
 * 食物库过滤：纯函数，方便单测，不碰数据库与界面。
 * 收藏 tab 不含已封印的：封印的食物永不推荐，出现在收藏里会误导。
 * 搜索先去前后空格，且名字、标签、分类都算命中。
 */
fun filterFoods(
    foods: List<Food>,
    query: String,
    category: String?,
    tab: FoodsTab,
): List<Food> {
    val q = query.trim()
    return foods.asSequence()
        .filter { food ->
            when (tab) {
                FoodsTab.ALL -> !food.isBlocked
                FoodsTab.FAVORITE -> food.isFavorite && !food.isBlocked
                FoodsTab.BLOCKED -> food.isBlocked
            }
        }
        .filter { food -> category == null || food.category == category }
        .filter { food ->
            q.isBlank() ||
                food.name.contains(q, ignoreCase = true) ||
                food.tags.contains(q, ignoreCase = true) ||
                food.category.contains(q, ignoreCase = true)
        }
        .toList()
}
