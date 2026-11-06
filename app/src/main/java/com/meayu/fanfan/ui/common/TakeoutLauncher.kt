package com.meayu.fanfan.ui.common

import com.meayu.fanfan.domain.Copy
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.util.Log
import com.meayu.fanfan.domain.TakeoutLinks
import com.meayu.fanfan.domain.TakeoutPlatform
import com.meayu.fanfan.domain.TakeoutResult

/**
 * 外卖跳转（不接 API、不传位置、不下单，只搜菜名）：
 * 0.9.4 起结果卡上是三个独立入口，不再像以前那样自动串联兜底——
 * 用户点哪个平台，就只试哪个平台，点美团不会悄悄跳到京东。
 * - 美团：先试美团外卖 App 搜索页（关键词已带过去），打不开再试美团主 App 搜索页。
 * - 京东：京东主 App 搜索页（关键词已带过去；注意这是通用搜索，不是外卖专属，
 *   落地页可能混着普通商品，真机验证时要看是不是外卖结果）。
 * - 淘宝：用户可见名就是淘宝，跳转目标仍是原饿了么，包名 me.ele、scheme 仍是 eleme://；
 *   没有可信的带关键词搜索路径，所以先复制菜名再打开首页，回来粘贴搜。
 * 选中的平台打不开时不跳去别的平台：只复制菜名并告诉用户，让用户自己去那个 App 粘贴搜。
 *
 * 每一步先查能不能处理（resolve），打不开不抛 ActivityNotFoundException 给用户看。
 * Android 11 起包可见性会挡住没声明的查询，所以 Manifest 里必须有对应 scheme 的 <queries>，
 * 否则即使装了 App 也会查不到、直接落到复制兜底。
 */
object TakeoutLauncher {

    fun openPlatform(context: Context, platform: TakeoutPlatform, foodName: String): TakeoutResult {
        return when (platform) {
            TakeoutPlatform.MEITUAN -> {
                if (tryOpen(context, TakeoutLinks.meituanWaimaiSearchUrl(foodName))) {
                    TakeoutResult.OPENED_MEITUAN_WAIMAI
                } else if (tryOpen(context, TakeoutLinks.meituanSearchUrl(foodName))) {
                    TakeoutResult.OPENED_MEITUAN
                } else if (copyFoodName(context, foodName)) {
                    TakeoutResult.COPIED_ONLY
                } else {
                    TakeoutResult.COPY_FAILED
                }
            }
            TakeoutPlatform.JD -> {
                if (tryOpen(context, TakeoutLinks.jdSearchUrl(foodName))) {
                    TakeoutResult.OPENED_JD
                } else if (copyFoodName(context, foodName)) {
                    TakeoutResult.COPIED_ONLY
                } else {
                    TakeoutResult.COPY_FAILED
                }
            }
            TakeoutPlatform.SHANGOU -> {
                // 按钮叫淘宝就必须打开淘宝：以前这里写死 eleme://home（饿了么），
                // 只装了淘宝的机器必然查不到，却提示「没找到淘宝」。
                val copied = copyFoodName(context, foodName)
                if (tryLaunchPackage(context, TakeoutLinks.TAOBAO_PACKAGE)) {
                    // 复制失败时不能谎报"已复制"：打开是打开了，菜名没过去就是没过去。
                    if (copied) TakeoutResult.OPENED_SHANGOU_COPIED else TakeoutResult.OPENED_SHANGOU
                } else if (copied) {
                    TakeoutResult.COPIED_ONLY
                } else {
                    TakeoutResult.COPY_FAILED
                }
            }
        }
    }

    private fun tryOpen(context: Context, url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            // 查询为空不直接判死刑：有的 App 的 scheme intent-filter 没声明 DEFAULT 分类，
            // MATCH_DEFAULT_ONLY 查不到，但直接 startActivity 本可成功。查不到时仍试一次，
            // 抛 ActivityNotFoundException 再算打不开，往下一步走。
            if (!canHandle(context, intent)) {
                return try {
                    context.startActivity(intent)
                    true
                } catch (e: Exception) {
                    false
                }
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            // 查得到但启动失败（比如目标 Activity 未导出）也当没打开。
            Log.w(TAG, "外卖跳转启动失败：$url", e)
            false
        }
    }

    /** 按包名拉起 App 首页：淘宝这类没有可信搜索 scheme 的目标只做启动。 */
    private fun tryLaunchPackage(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "拉起 $packageName 失败", e)
            false
        }
    }

    private fun canHandle(context: Context, intent: Intent): Boolean {
        val pm = context.packageManager
        val matches: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return matches.isNotEmpty()
    }

    private fun copyFoodName(context: Context, foodName: String): Boolean {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(Copy.CLIP_LABEL_DISH, foodName))
        }.onFailure { Log.w(TAG, "复制菜名失败", it) }.isSuccess
    }

    private const val TAG = "Takeout"
}
