package com.betterlineage.features.qs_shade

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import androidx.core.graphics.ColorUtils

data class MonetColors(
    val backdrop: Int,
    val container: Int,
    val containerElevated: Int,
    val activeTile: Int,
    val onActiveTile: Int,
    val inactiveCircle: Int,
    val onContainer: Int,
    val onContainerVariant: Int,
    val sliderTrack: Int,
    val sliderFill: Int,
    val onSliderFill: Int
)

object MonetPalette {
    fun resolve(context: Context): MonetColors {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

        val accent100 = getSysColor(context, "system_accent1_100", Color.parseColor("#D0BCFF"))
        val accent200 = getSysColor(context, "system_accent1_200", Color.parseColor("#CCC2DC"))
        val accent600 = getSysColor(context, "system_accent1_600", Color.parseColor("#6750A4"))
        val neutral900 = getSysColor(context, "system_neutral1_900", Color.parseColor("#1C1B1F"))
        val neutral800 = getSysColor(context, "system_neutral1_800", Color.parseColor("#313033"))
        val neutral700 = getSysColor(context, "system_neutral1_700", Color.parseColor("#484649"))
        val neutral100 = getSysColor(context, "system_neutral1_100", Color.parseColor("#F4EFF4"))
        val neutral50 = getSysColor(context, "system_neutral1_50", Color.parseColor("#FFFBFE"))

        return if (isDark) {
            MonetColors(
                backdrop = ColorUtils.setAlphaComponent(Color.BLACK, 155),
                container = ColorUtils.setAlphaComponent(neutral900, 232),
                containerElevated = ColorUtils.setAlphaComponent(neutral800, 240),
                activeTile = accent200,
                onActiveTile = neutral900,
                inactiveCircle = ColorUtils.setAlphaComponent(neutral700, 220),
                onContainer = neutral100,
                onContainerVariant = ColorUtils.setAlphaComponent(neutral100, 175),
                sliderTrack = ColorUtils.setAlphaComponent(neutral900, 232),
                sliderFill = accent100,
                onSliderFill = neutral900
            )
        } else {
            MonetColors(
                backdrop = ColorUtils.setAlphaComponent(Color.BLACK, 95),
                container = ColorUtils.setAlphaComponent(neutral50, 240),
                containerElevated = ColorUtils.setAlphaComponent(neutral100, 245),
                activeTile = accent600,
                onActiveTile = Color.WHITE,
                inactiveCircle = ColorUtils.setAlphaComponent(neutral100, 245),
                onContainer = neutral900,
                onContainerVariant = ColorUtils.setAlphaComponent(neutral900, 175),
                sliderTrack = ColorUtils.setAlphaComponent(neutral50, 240),
                sliderFill = accent600,
                onSliderFill = Color.WHITE
            )
        }
    }

    private fun getSysColor(context: Context, name: String, fallback: Int): Int {
        return try {
            val id = context.resources.getIdentifier(name, "color", "android")
            if (id != 0) context.getColor(id) else fallback
        } catch (_: Throwable) {
            fallback
        }
    }
}
