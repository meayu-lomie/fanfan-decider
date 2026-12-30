package com.meayu.fanfan.domain

import com.meayu.fanfan.data.room.Food
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TemplatePackTest {

    /** 单测工作目录可能是模块目录（app/）或仓库根，两处都找一次。 */
    private fun templateJson(): String {
        val candidates = listOf(
            File("src/main/assets/template_foods.json"),
            File("app/src/main/assets/template_foods.json"),
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("找不到 assets/template_foods.json，当前目录 ${File(".").absolutePath}")
        return file.readText(Charsets.UTF_8)
    }

    private fun pack(): TemplatePackFile = TemplatePack.parse(templateJson())

    @Test
    fun `模板菜库可解析 五组齐全 名字全局唯一`() {
        val p = pack()
        assertEquals(1, p.version)
        assertEquals(5, p.groups.size)
        assertEquals(5, p.groups.map { it.id }.toSet().size)
        assertTrue(p.groups.all { it.label.isNotBlank() && it.items.isNotEmpty() })
        val names = p.groups.flatMap { g -> g.items.map { it.name } }
        assertEquals(names.size, names.toSet().size)
        assertTrue("模板菜道数应在 60~80 之间，实际 ${names.size}", names.size in 60..80)
    }

    @Test
    fun `模板菜每条字段都合法`() {
        pack().groups.flatMap { it.items }.forEach { item ->
            assertTrue("名字为空", item.name.isNotBlank())
            assertTrue("分类不合法：${item.name} ${item.category}", item.category in CATEGORIES)
            assertTrue("餐次位值不合法：${item.name} ${item.meal}", item.meal in 0..15 && (item.meal and 15) == item.meal)
            item.tags.split(',').filter { it.isNotBlank() }.forEach { tag ->
                assertTrue("标签不在受控词表：${item.name} $tag", tag in TAG_VOCABULARY)
            }
            assertTrue("kind 不合法：${item.name} ${item.kind}", item.kind == FoodKind.DISH || item.kind == FoodKind.BRAND)
            assertTrue("价格档不合法：${item.name} ${item.price}", item.price in 1..3)
            assertTrue("辣度不合法：${item.name} ${item.spicy}", item.spicy in 0..3)
        }
    }

    @Test
    fun `toFoods 只取勾选组 按已有名字过滤 且是普通自定义菜`() {
        val p = pack()
        val firstGroup = p.groups.first()
        val existing = setOf(firstGroup.items.first().name)
        val now = 1234L
        val foods = TemplatePack.toFoods(p.groups, setOf(firstGroup.id), existing, now)

        assertEquals(firstGroup.items.size - 1, foods.size)
        assertTrue(foods.none { it.name == firstGroup.items.first().name })
        assertTrue(foods.all { it.seedKey == null && it.isCustom })
        assertTrue(foods.all { it.createdAt == now })
        assertTrue(foods.all { it.id == 0L && !it.isFavorite && !it.isBlocked })
        // 没勾的组一条都不该进来
        val otherNames = p.groups.filter { it.id != firstGroup.id }.flatMap { g -> g.items.map { it.name } }.toSet()
        assertTrue(foods.none { it.name in otherNames })
    }

    @Test
    fun `toFoods 空勾选返回空 重复名字只留一条`() {
        val p = pack()
        assertTrue(TemplatePack.toFoods(p.groups, emptySet(), emptySet(), 1L).isEmpty())

        val dup = TemplateGroup(
            id = "g",
            label = "组",
            items = listOf(
                TemplateFoodItem(name = "重复菜", category = "米饭"),
                TemplateFoodItem(name = "重复菜", category = "面食"),
                TemplateFoodItem(name = "  ", category = "米饭"),
            ),
        )
        val foods = TemplatePack.toFoods(listOf(dup), setOf("g"), emptySet(), 1L)
        assertEquals(listOf("重复菜"), foods.map { it.name })
    }

    @Test
    fun `toFoods 坏字段夹取回落`() {
        val group = TemplateGroup(
            id = "g",
            label = "组",
            items = listOf(
                TemplateFoodItem(name = "怪菜", category = "不存在的分类", meal = 0, kind = "weird", price = 9, spicy = -1),
            ),
        )
        val food = TemplatePack.toFoods(listOf(group), setOf("g"), emptySet(), 1L).single()
        assertEquals("其他", food.category)
        assertEquals(FoodKind.DISH, food.kind)
        assertEquals(3, food.priceLevel)
        assertEquals(0, food.spicy)
        assertNull(food.seedKey)
    }

    @Test
    fun `cleanCandidates 只认同批次且没吃过没收藏没封印没封面的行`() {
        fun food(id: Long, createdAt: Long, eaten: Int = 0, favorite: Boolean = false, blocked: Boolean = false, cover: String? = null) = Food(
            id = id, name = "菜$id", category = "米饭", mealTypes = 0, tags = "", kind = "dish",
            priceLevel = 2, spicy = 0, seedKey = null, isCustom = true, isFavorite = favorite,
            isBlocked = blocked, lastEatenAt = null, eatenCount = eaten, createdAt = createdAt, coverUri = cover,
        )

        val batch = 500L
        val foods = listOf(
            food(1, batch),                    // 该清
            food(2, batch),                    // 该清
            food(3, batch, eaten = 1),         // 吃过，留
            food(4, batch, favorite = true),   // 收藏，留
            food(5, batch, blocked = true),    // 封印，留
            food(6, batch, cover = "/c.jpg"),  // 加了封面，留
            food(7, 999L),                     // 不是这批，留
        )
        assertEquals(listOf(1L, 2L), TemplatePack.cleanCandidates(foods, batch).map { it.id })
        // 没导过模板（批次 0）什么都不清
        assertTrue(TemplatePack.cleanCandidates(foods, 0L).isEmpty())
    }
}
