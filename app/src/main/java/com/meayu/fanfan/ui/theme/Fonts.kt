package com.meayu.fanfan.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.meayu.fanfan.R

/**
 * 字体方案（1.2.0 改，写死、不提供设置）。
 *
 * 展示字（display* / headline*）用霞鹜文楷屏幕版（LXGW WenKai Screen）子集：
 * 3.4MB TTF / 7590 字形（GB2312 全 + 常用符号），SIL OFL 1.1，许可文本 assets/licenses/OFL-LXGWWenKai.txt。
 * 数字展示用 Caveat（手写体，58KB TTF / 129 字形，仅数字与拉丁），许可 assets/licenses/OFL-Caveat.txt。
 * 正文、标签、按钮一律平台系统字体——小字号最稳、真字重齐全、0 体积。
 *
 * 为什么从得意黑换文楷：得意黑是偏街头海报的锐利展示体，和「签 / 纸 / 四时主题」的柔和调性不搭，
 * 且只有 400 一档；文楷带有手写楷书的笔意，与「抽一张签」的品牌和岁岁念同源（那边也是文楷）。
 * 文楷笔画细，只套 ≥20sp 的展示角色；小字号会糊。
 *
 * 这个 App 默认全程离线，字体只能打进 APK，不联网下载。缺字由 Android 回退系统字体。
 */
object FanfanFonts {
    /** 展示字体族：首页标题、结果菜名、各页 PageHeader。 */
    val Display: FontFamily = FontFamily(Font(R.font.font_wenkai))
    /** 数字展示字体族（Caveat，仅数字 / 拉丁）：历史统计大数字。 */
    val Numeric: FontFamily = FontFamily(Font(R.font.font_caveat))
    /** 正文字体族：平台默认。 */
    val Body: FontFamily = FontFamily.Default
}
