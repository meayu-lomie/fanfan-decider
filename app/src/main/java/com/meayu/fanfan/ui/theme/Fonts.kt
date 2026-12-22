package com.meayu.fanfan.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.meayu.fanfan.R

/**
 * 字体方案（1.0.3 起写死，不提供设置）。
 *
 * 设计：展示字用得意黑（Smiley Sans，2.5MB TTF，9497 字形，SIL OFL 1.1，
 * 许可文本在 assets/licenses/SmileySans-OFL.txt），只套 display* / headline*；
 * 正文、标签、按钮一律平台系统字体——小字号最稳、真字重齐全、0 体积。
 * 这个 App 默认全程离线，字体只能打进 APK，不联网下载。
 */
object FanfanFonts {
    /** 展示字体族：标题、菜名、大数字、对话框标题。 */
    val Display: FontFamily = FontFamily(Font(R.font.font_smiley))
    /** 正文字体族：平台默认。 */
    val Body: FontFamily = FontFamily.Default
}
