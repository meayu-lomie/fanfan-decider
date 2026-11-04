package com.meayu.fanfan.ui.common

/** 四元组：首页、食物库等 combine 多路流时共用，不再每个 ViewModel 各写一份私有的 Quad。 */
data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
