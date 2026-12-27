package com.tabletscale.app.core

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import kotlin.math.min
import kotlin.math.roundToInt

data class ScreenInfo(
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val smallestWidthDp: Int
)

object DisplayMetricsHelper {

    fun getCurrentScreenInfo(context: Context): ScreenInfo {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val widthPx: Int
        val heightPx: Int
        val densityDpi: Int

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.maximumWindowMetrics.bounds
            widthPx = bounds.width()
            heightPx = bounds.height()
            densityDpi = context.resources.configuration.densityDpi
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            widthPx = metrics.widthPixels
            heightPx = metrics.heightPixels
            densityDpi = metrics.densityDpi
        }

        val minSidePx = min(widthPx, heightPx)
        val swDp = ((minSidePx * 160f) / densityDpi.coerceAtLeast(1)).roundToInt()

        return ScreenInfo(
            widthPx = widthPx,
            heightPx = heightPx,
            densityDpi = densityDpi,
            smallestWidthDp = swDp
        )
    }

    /**
     * Menghitung nilai DPI target agar lebar terpendek (smallest width) sesuai profil tablet.
     * Rumus standar Android: dp = px * 160 / dpi  =>  dpi = px * 160 / dp
     */
    fun calculateTargetDpi(widthPx: Int, heightPx: Int, targetSwDp: Int): Int {
        val minSidePx = min(widthPx, heightPx).coerceAtLeast(480)
        val safeSwDp = targetSwDp.coerceIn(320, 1280)
        return ((minSidePx * 160f) / safeSwDp).roundToInt().coerceIn(120, 640)
    }
}
