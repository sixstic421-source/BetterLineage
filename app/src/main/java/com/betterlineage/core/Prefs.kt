package com.betterlineage.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import de.robv.android.xposed.XSharedPreferences

object Prefs {
    const val PACKAGE_NAME = "com.betterlineage"
    const val PREFS_NAME = "betterlineage_config"

    const val KEY_STATUSBAR_STYLE = "statusbar_style"
    const val STYLE_LEGACY = "legacy"
    const val STYLE_STOCK = "stock"

    const val KEY_HIDE_BOTTOM_LOCK = "hide_bottom_lock"
    const val KEY_SHADE_HEADER_LEGACY = "shade_header_legacy"
    const val KEY_CONTROL_CENTER = "control_center_enabled"
    const val KEY_APP_LANG = "app_lang" // "system", "ru", "en"

    private val xPrefs by lazy {
        XSharedPreferences(PACKAGE_NAME, PREFS_NAME).apply {
            makeWorldReadable()
        }
    }

    fun isLegacyStatusBar(): Boolean = getString(KEY_STATUSBAR_STYLE, STYLE_LEGACY) == STYLE_LEGACY
    fun isHideBottomLock(): Boolean = getBoolean(KEY_HIDE_BOTTOM_LOCK, true)
    fun isShadeHeaderLegacy(): Boolean = getBoolean(KEY_SHADE_HEADER_LEGACY, true)
    fun isControlCenterEnabled(): Boolean = getBoolean(KEY_CONTROL_CENTER, true)

    private fun getString(key: String, def: String): String {
        return try {
            xPrefs.reload()
            xPrefs.getString(key, def) ?: def
        } catch (_: Throwable) {
            def
        }
    }

    private fun getBoolean(key: String, def: Boolean): Boolean {
        return try {
            xPrefs.reload()
            xPrefs.getBoolean(key, def)
        } catch (_: Throwable) {
            def
        }
    }

    @SuppressLint("WorldReadableFiles")
    @Suppress("DEPRECATION")
    fun getAppPrefs(context: Context): SharedPreferences {
        return try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_WORLD_READABLE)
        } catch (_: SecurityException) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }
}
