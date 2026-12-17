package com.betterlineage.features.qs_shade

import android.view.MotionEvent
import android.view.View
import com.betterlineage.core.Prefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

object SplitShadeHook {

    private var downX = 0f
    private var downY = 0f
    private var trackingRightZone = false

    fun init(classLoader: ClassLoader) {
        val statusBarViewClass = XposedHelpers.findClassIfExists(
            "com.android.systemui.statusbar.phone.PhoneStatusBarView",
            classLoader
        ) ?: return

        XposedHelpers.findAndHookMethod(
            statusBarViewClass,
            "onTouchEvent",
            MotionEvent::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!Prefs.isControlCenterEnabled()) return

                    val view = param.thisObject as? View ?: return
                    val event = param.args[0] as? MotionEvent ?: return
                    val screenWidth = view.resources.displayMetrics.widthPixels

                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = event.rawX
                            downY = event.rawY
                            trackingRightZone = downX > screenWidth * 0.55f
                        }

                        MotionEvent.ACTION_MOVE -> {
                            if (trackingRightZone && (event.rawY - downY) > 26f) {
                                trackingRightZone = false
                                ControlCenterOverlay.show(view.context)
                                param.result = true
                            }
                        }

                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            trackingRightZone = false
                        }
                    }
                }
            }
        )

        XposedBridge.log("BetterLineage [SplitShadeHook] initialized")
    }
}
