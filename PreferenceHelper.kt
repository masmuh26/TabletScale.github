package com.tabletscale.app.data

import android.content.Context

class PreferenceHelper(context: Context) {

    private val prefs = context.getSharedPreferences("tablet_scale_prefs", Context.MODE_PRIVATE)

    var activeProfileId: String
        get() = prefs.getString(KEY_ACTIVE_PROFILE, "phone") ?: "phone"
        set(value) = prefs.edit().putString(KEY_ACTIVE_PROFILE, value).apply()

    var lastSmallestWidthDp: Int
        get() = prefs.getInt(KEY_LAST_SW_DP, 680)
        set(value) = prefs.edit().putInt(KEY_LAST_SW_DP, value).apply()

    var lastCustomWidthPx: Int
        get() = prefs.getInt(KEY_CUSTOM_WIDTH, 0)
        set(value) = prefs.edit().putInt(KEY_CUSTOM_WIDTH, value).apply()

    var lastCustomHeightPx: Int
        get() = prefs.getInt(KEY_CUSTOM_HEIGHT, 0)
        set(value) = prefs.edit().putInt(KEY_CUSTOM_HEIGHT, value).apply()

    var originalWidthPx: Int
        get() = prefs.getInt(KEY_ORIG_WIDTH, 0)
        set(value) = prefs.edit().putInt(KEY_ORIG_WIDTH, value).apply()

    var originalHeightPx: Int
        get() = prefs.getInt(KEY_ORIG_HEIGHT, 0)
        set(value) = prefs.edit().putInt(KEY_ORIG_HEIGHT, value).apply()

    var originalDpi: Int
        get() = prefs.getInt(KEY_ORIG_DPI, 0)
        set(value) = prefs.edit().putInt(KEY_ORIG_DPI, value).apply()

    fun isTabletModeActive(): Boolean = activeProfileId != "phone"

    companion object {
        private const val KEY_ACTIVE_PROFILE = "active_profile_id"
        private const val KEY_LAST_SW_DP = "last_sw_dp"
        private const val KEY_CUSTOM_WIDTH = "custom_width_px"
        private const val KEY_CUSTOM_HEIGHT = "custom_height_px"
        private const val KEY_ORIG_WIDTH = "orig_width_px"
        private const val KEY_ORIG_HEIGHT = "orig_height_px"
        private const val KEY_ORIG_DPI = "orig_dpi"
    }
}
