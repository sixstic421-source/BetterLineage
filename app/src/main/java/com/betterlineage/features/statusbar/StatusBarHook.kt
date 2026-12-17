package com.betterlineage.features.statusbar

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.betterlineage.core.Prefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

object StatusBarHook {

    private const val TAG_CENTER_CLOCK_HOLDER = "bl_center_clock_holder"

    fun init(classLoader: ClassLoader) {
        val phoneStatusBarViewClass = XposedHelpers.findClassIfExists(
            "com.android.systemui.statusbar.phone.PhoneStatusBarView",
            classLoader
        ) ?: return

        XposedHelpers.findAndHookMethod(
            phoneStatusBarViewClass,
            "onFinishInflate",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val root = param.thisObject as? ViewGroup ?: return
                    if (Prefs.getStatusBarStyle() != Prefs.STYLE_LEGACY) return

                    root.post {
                        applyLegacyLayout(root)
                    }
                }
            }
        )
    }

    private fun applyLegacyLayout(root: ViewGroup) {
        try {
            if (root.findViewWithTag<View>(TAG_CENTER_CLOCK_HOLDER) != null) return

            val res = root.resources
            val pkg = "com.android.systemui"

            val clockId = res.getIdentifier("clock", "id", pkg)
            val statusIconsId = res.getIdentifier("statusIcons", "id", pkg)
            val batteryId = res.getIdentifier("battery", "id", pkg)
            val leftSideId = res.getIdentifier("status_bar_left_side", "id", pkg)
            val systemIconsId = res.getIdentifier("system_icons", "id", pkg)

            val clockView = root.findViewById<TextView>(clockId) ?: return
            val statusIconsView = root.findViewById<View>(statusIconsId)
            val batteryView = root.findViewById<View>(batteryId)
            val leftSide = root.findViewById<ViewGroup>(leftSideId)
            val systemIcons = root.findViewById<ViewGroup>(systemIconsId)

            // 1. Выносим часы в отдельный центральный слой, чтобы они не конфликтовали с анимациями левой панели
            (clockView.parent as? ViewGroup)?.removeView(clockView)
            clockView.gravity = Gravity.CENTER

            val centerHolder = FrameLayout(root.context).apply {
                tag = TAG_CENTER_CLOCK_HOLDER
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                isClickable = false
                isFocusable = false
            }

            val clockParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
            centerHolder.addView(clockView, clockParams)

            // Оборачиваем корневой контент или добавляем поверх, если root — FrameLayout
            if (root is FrameLayout) {
                root.addView(centerHolder)
            } else {
                val parent = root.parent as? ViewGroup
                if (parent is FrameLayout) {
                    parent.addView(centerHolder)
                }
            }

            // 2. Переносим иконки сети и Wi-Fi (statusIcons) в левую часть (в начало leftSide)
            if (statusIconsView != null && leftSide != null) {
                (statusIconsView.parent as? ViewGroup)?.removeView(statusIconsView)
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                ).apply {
                    marginEnd = (4 * res.displayMetrics.density).toInt()
                }
                leftSide.addView(statusIconsView, 0, lp)
            }

            // 3. Справа оставляем только батарею
            if (batteryView != null && systemIcons != null) {
                batteryView.visibility = View.VISIBLE
            }

        } catch (t: Throwable) {
            XposedBridge.log("BetterLineage [StatusBarHook] layout error: ${t.stackTraceToString()}")
        }
    }
}
