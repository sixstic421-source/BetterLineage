package com.betterlineage.core

import com.betterlineage.features.statusbar.StatusBarHook
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage

class XposedInit : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.android.systemui") return

        runSafe("StatusBarHook") {
            StatusBarHook.init(lpparam.classLoader)
        }
    }

    private fun runSafe(tag: String, block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            XposedBridge.log("BetterLineage [$tag] error: ${t.stackTraceToString()}")
        }
    }
}
