package com.meayu.fanfan.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.meayu.fanfan.R

/**
 * 字体二选一（1.0.0 起）。
 *
 * 字体只能打进 APK：这个 App 默认全程离线，不能像网页那样按需下载字体。
 * 中文字体动辄十几 MB（思源黑体单字重 10MB+、霞鹜文楷 25MB），所以只收了一款
 * 体积可接受、可商用（SIL OFL 1.1）的站酷快乐体（1.4MB，7053 字形）。
 *
 * 试过但没进包的：
 * - 站酷庆科黄油体：缺「·」（App 的分隔符到处在用），8MB，小字号笔画粘连；
 * - 霞鹜文楷：单字重 25MB，APK 直接翻倍。
 * 快乐体只覆盖常用字，生僻字 Android 会自动回退到系统字体，不会出现豆腐块。
 */
enum class AppFont(val id: String, val resId: Int) {
    SYSTEM("system", 0),
    KUAILE("kuaile", R.font.font_kuaile),
    ;

    companion object {
        val DEFAULT = KUAILE
        fun fromId(id: String?): AppFont = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** 主字体族；SYSTEM 用平台默认，其余读 res/font 里打包的 ttf。 */
fun appFontFamily(font: AppFont): FontFamily =
    if (font.resId == 0) FontFamily.Default else FontFamily(Font(font.resId))
