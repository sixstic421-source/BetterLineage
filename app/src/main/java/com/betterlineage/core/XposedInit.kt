package com.betterlineage.core

import android.app.Application
import com.betterlineage.features.qs_shade.SplitShadeHook
import com.betterlineage.features.statusbar.StatusBarHook
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class XposedInit : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.android.systemui") return

        XposedHelpers.findAndHookMethod(
            Application::class.java,
            "onCreate",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val app = param.thisObject as? Application ?: return

                    if (!CrashGuard.isSafeToRun(app)) {
                        XposedBridge.log("BetterLineage: Hooks disabled due to repeated SystemUI restarts.")
                        return
                    }

                    runSafe("StatusBarHook") {
                        StatusBarHook.init(lpparam.classLoader)
                    }

                    runSafe("SplitShadeHook") {
                        SplitShadeHook.init(lpparam.classLoader)
                    }
                }
            }
        )
    }

    private fun runSafe(tag: String, block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            XposedBridge.log("BetterLineage [$tag] error: ${t.stackTraceToString()}")
        }
    }
}
