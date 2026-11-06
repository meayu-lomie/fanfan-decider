package com.meayu.fanfan.domain

import java.net.URLEncoder

/**
 * 外卖 deeplink 的纯拼链接部分（不启动、不查包，可单测）。
 *
 * 链接来源与可信度，分开写清楚，不混成“都已验证”：
 * - 美团外卖 App：meituanwaimai://waimai.meituan.com/search?query={关键词}（公开收集多份一致）
 * - 美团主 App：imeituan://www.meituan.com/search?q={关键词}（公开收集多份一致）
 * - 京东：openapp.jdmobile://virtual?params={JSON}，JSON 里 des=productList、keyWord=关键词。
 *   这是京东主 App 的通用搜索链接（公开收集一致），不是京东外卖专属搜索：
 *   京东没有独立外卖 App，外卖整合在京东主 App 的“秒送 / 品质外卖”里，且与其他类目共用搜索入口，
 *   所以搜菜名可能同时出现外卖店和普通商品，需要真机验证落地页是不是外卖结果。
 * - 淘宝：按钮就叫淘宝，所以拉起的必须是淘宝主 App（包名 com.taobao.taobao，按包名取
 *   启动 Intent）。淘宝没有可信的「带关键词搜外卖」deeplink，饿了么的 eleme://home 也不该
 *   冒充淘宝——之前写死 eleme://home，只装了淘宝的机器必然打不开，还提示「没找到淘宝」。
 *   所以这一步只做两件事：复制菜名 + 打开淘宝首页，关键词由用户自己粘贴。
 * 以上都只是“搜一下”，不传位置、不下单、不接任何 API。
 */
object TakeoutLinks {
    fun meituanWaimaiSearchUrl(foodName: String): String =
        "meituanwaimai://waimai.meituan.com/search?query=${encode(foodName)}"

    fun meituanSearchUrl(foodName: String): String =
        "imeituan://www.meituan.com/search?q=${encode(foodName)}"

    fun jdSearchUrl(foodName: String): String {
        // 菜名先做 JSON 转义再拼 params：不转义时菜名里的引号会提前闭合 keyWord，
        // 反斜杠会转义后一个字符，参数结构直接破掉。URL 编码只解决传输，不解决 JSON 结构。
        val json = """{"des":"productList","keyWord":"${escapeJson(foodName)}","from":"search","category":"jump"}"""
        return "openapp.jdmobile://virtual?params=${encode(json)}"
    }

    private fun escapeJson(raw: String): String = buildString {
        for (ch in raw) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch < ' ') append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
    }

    /** 淘宝主 App 包名：按包名拉起首页，不需要猜 deeplink。 */
    const val TAOBAO_PACKAGE = "com.taobao.taobao"

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}

/** 外卖入口（0.9.4 起）：结果卡上三个独立按钮，不再自动串联兜底。 */
enum class TakeoutPlatform {
    MEITUAN,
    JD,
    SHANGOU,
}

/** 供 UI 层展示用的结果：打开了哪个 App、还是只复制了菜名。 */
enum class TakeoutResult {
    OPENED_MEITUAN_WAIMAI,
    OPENED_MEITUAN,
    OPENED_JD,
    OPENED_SHANGOU_COPIED,
    OPENED_SHANGOU,
    COPIED_ONLY,
    COPY_FAILED,
}
