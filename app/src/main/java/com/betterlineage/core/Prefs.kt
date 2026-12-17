package com.betterlineage.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import de.robv.android.xposed.XSharedPreferences

object Prefs {
    const val PACKAGE_NAME = "com.betterlineage"
    const val PREFS_NAME = "betterlineage_config"

    const val KEY_STATUSBAR_STYLE = "statusbar_style"
    const val STYLE_STOCK = "stock"
    const val STYLE_LEGACY = "legacy"

    private val xPrefs by lazy {
        XSharedPreferences(PACKAGE_NAME, PREFS_NAME).apply {
            makeWorldReadable()
        }
    }

    fun getStatusBarStyle(): String {
        return try {
            xPrefs.reload()
            xPrefs.getString(KEY_STATUSBAR_STYLE, STYLE_LEGACY) ?: STYLE_LEGACY
        } catch (t: Throwable) {
            STYLE_LEGACY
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

