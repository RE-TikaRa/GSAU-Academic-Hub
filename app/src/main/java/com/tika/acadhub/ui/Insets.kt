package com.tika.acadhub.ui

import android.app.Activity
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/** 开启 edge-to-edge：内容延伸到系统栏之后，由各 View 自行避让。 */
fun Activity.enableEdgeToEdge() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
}

/** 给顶栏叠加状态栏高度，标题不被状态栏盖住。 */
fun View.applyTopInset() {
    val top = paddingTop
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.updatePadding(top = top + bars.top)
        insets
    }
}

/** 给内容底部叠加导航栏高度，末项不被导航栏盖住。 */
fun View.applyBottomInset() {
    val bottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.updatePadding(bottom = bottom + bars.bottom)
        insets
    }
}
