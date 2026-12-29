package com.example.translationpractice

import android.app.Activity
import android.content.res.Configuration
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding

/**
 * 让内容延伸到系统栏下方，并给自定义标题栏和根布局补上系统栏/刘海/输入法占用的间距，
 * 避免 targetSdk 35+ 强制 edge-to-edge 后内容被状态栏或标题栏遮挡。
 */
fun Activity.applyEdgeToEdgeInsets(
    root: View,
    header: View,
    handleIme: Boolean = false,
) {
    WindowCompat.setDecorFitsSystemWindows(window, false)

    val controller = WindowInsetsControllerCompat(window, window.decorView)
    controller.isAppearanceLightStatusBars = false
    val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    controller.isAppearanceLightNavigationBars = !isNightMode

    val baseLeft = root.paddingLeft
    val baseRight = root.paddingRight
    val baseBottom = root.paddingBottom
    val baseHeaderTop = header.paddingTop

    ViewCompat.setOnApplyWindowInsetsListener(root) { view, windowInsets ->
        val bars = windowInsets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        val bottomInset = if (handleIme) {
            maxOf(bars.bottom, windowInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom)
        } else {
            bars.bottom
        }

        view.updatePadding(
            left = baseLeft + bars.left,
            right = baseRight + bars.right,
            bottom = baseBottom + bottomInset,
        )
        header.updatePadding(top = baseHeaderTop + bars.top)
        windowInsets
    }
    ViewCompat.requestApplyInsets(root)
}
