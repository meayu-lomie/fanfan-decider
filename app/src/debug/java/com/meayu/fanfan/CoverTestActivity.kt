package com.meayu.fanfan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable

/** 仅供设备端回归测试挂载 FoodCoverImage 的宿主 Activity；只在 debug 源集，不进 release 包。 */
class CoverTestActivity : ComponentActivity() {
    companion object {
        @Volatile var content: (@Composable () -> Unit)? = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { content?.invoke() }
    }
}
