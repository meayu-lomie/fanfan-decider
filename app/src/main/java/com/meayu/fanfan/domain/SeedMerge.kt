package com.meayu.fanfan.domain

/**
 * 种子菜单合并逻辑（纯函数，便于单测）。
 * 规则见 docs/02 §4：只补"库里没有 ∧ 用户没删过"的 seedKey。
 */
object SeedMerge {

    fun missingSeedKeys(
        existingSeedKeys: Collection<String>,
        removedSeedKeys: Collection<String>,
        seedKeys: Collection<String>,
    ): List<String> {
        val existing = existingSeedKeys.toSet()
        val removed = removedSeedKeys.toSet()
        return seedKeys.filter { it !in existing && it !in removed }
    }
}
