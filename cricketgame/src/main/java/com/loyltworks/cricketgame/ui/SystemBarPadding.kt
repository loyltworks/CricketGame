package com.loyltworks.cricketgame.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import androidx.core.view.updatePadding

/**
 * Adds extra padding, so the content is not hidden behind the status bar, the navigation bar
 * or the camera cutout.
 */
fun View.addSystemBarPadding(addTop: Boolean, addBottom: Boolean) {
    // Remember the padding from the XML layout.
    val layoutLeft = paddingLeft
    val layoutTop = paddingTop
    val layoutRight = paddingRight
    val layoutBottom = paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val systemBars = WindowInsetsCompat.Type.systemBars()
        val cutout = WindowInsetsCompat.Type.displayCutout()
        val bars = insets.getInsets(systemBars or cutout)

        val extraTop = if (addTop) bars.top else 0
        val extraBottom = if (addBottom) bars.bottom else 0
        view.updatePadding(
            left = layoutLeft + bars.left,
            top = layoutTop + extraTop,
            right = layoutRight + bars.right,
            bottom = layoutBottom + extraBottom,
        )
        insets
    }

    // Ask Android for the sizes when this view is on the screen.
    doOnAttach { view ->
        ViewCompat.requestApplyInsets(view)
    }
}
