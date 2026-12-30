package com.meayu.fanfan.domain

/**
 * 从外部 App 分享过来的文字里猜一个菜名（1.3.4，Android ACTION_SEND text/plain）。
 * 分享文本五花八门（"【美团】黄焖鸡米饭 超值套餐 https://..."、"【淘宝】麻辣香锅-超值套餐"），
 * 这里只做保守清洗：取第一行 → 去掉【…】标签与 URL → 取空白/连字符前的第一段 → 去掉首尾标点 → 截断。
 * 猜不准没关系，只是预填到编辑页，用户还能改。
 */
object SharedDishName {

    private const val MAX_LENGTH = 24

    private val URL = Regex("https?://\\S+")
    private val BRACKET = Regex("【[^】]*】")
    // 空白、破折号、竖线都当分隔（「菜名-超值套餐」「菜名 | 店铺」）
    private val SEPARATOR = Regex("[\\s—|｜-]+")
    private const val TRIM_CHARS = " \t，,。.！!？?：:；;-—|/·、"

    fun extract(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val firstLine = text.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return null
        val cleaned = firstLine.replace(URL, " ").replace(BRACKET, " ").trim()
        val token = cleaned.split(SEPARATOR).firstOrNull { it.isNotBlank() } ?: return null
        val name = token.trim(*TRIM_CHARS.toCharArray()).take(MAX_LENGTH).trim(*TRIM_CHARS.toCharArray())
        return name.takeIf { it.isNotEmpty() }
    }
}
