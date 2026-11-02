package com.meayu.fanfan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.meayu.fanfan.ui.FanfanRoot
import com.meayu.fanfan.ui.theme.FanfanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FanfanTheme {
                FanfanRoot()
            }
        }
    }
}
