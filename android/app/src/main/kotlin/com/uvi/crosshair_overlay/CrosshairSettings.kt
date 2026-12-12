package com.uvi.crosshair_overlay

import android.content.Context

/**
 * 准星外观设置模型，SharedPreferences 为唯一持久化数据源。
 */
data class CrosshairSettings(
    val style: String = STYLE_CROSS_GAP,
    val color: Int = DEFAULT_COLOR,
    val size: Float = DEFAULT_SIZE,
    val strokeWidth: Float = 4f,
    val offsetX: Int = 0,
    val offsetY: Int = 0,
    val opacity: Float = DEFAULT_OPACITY,
    val glowEnabled: Boolean = true,
    val glowStrength: Int = DEFAULT_GLOW,
) {
    companion object {
        const val PREF_NAME = "crosshair_settings"

        const val STYLE_DOT = "DOT"
        const val STYLE_CROSS = "CROSS"
        const val STYLE_CROSS_GAP = "CROSS_GAP"
        const val STYLE_T = "T_STYLE"
        const val STYLE_CIRCLE_DOT = "CIRCLE_DOT"
        const val STYLE_CIRCLE_CROSS = "CIRCLE_CROSS"
        const val STYLE_BRACKETS = "BRACKETS"
        const val STYLE_DIAMOND = "DIAMOND"

        val STYLES = listOf(
            STYLE_DOT, STYLE_CROSS, STYLE_CROSS_GAP, STYLE_T,
            STYLE_CIRCLE_DOT, STYLE_CIRCLE_CROSS, STYLE_BRACKETS, STYLE_DIAMOND,
        )

        private const val DEFAULT_COLOR = 0xFF00FF9E.toInt()
        private const val DEFAULT_SIZE = 40f
        private const val DEFAULT_OPACITY = 1f
        private const val DEFAULT_GLOW = 40

        fun load(context: Context): CrosshairSettings {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val size = prefs.getFloat("size", DEFAULT_SIZE)
            return CrosshairSettings(
                style = prefs.getString("style", STYLE_CROSS_GAP) ?: STYLE_CROSS_GAP,
                color = prefs.getInt("color", DEFAULT_COLOR),
                size = size,
                strokeWidth = prefs.getFloat("strokeWidth", (size * 0.1f).coerceAtLeast(2f)),
                offsetX = prefs.getInt("offsetX", 0),
                offsetY = prefs.getInt("offsetY", 0),
                opacity = prefs.getFloat("opacity", DEFAULT_OPACITY),
                glowEnabled = prefs.getBoolean("glowEnabled", true),
                glowStrength = prefs.getInt("glowStrength", DEFAULT_GLOW),
            )
        }
    }

    fun save(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("style", style)
            .putInt("color", color)
            .putFloat("size", size)
            .putFloat("strokeWidth", strokeWidth)
            .putInt("offsetX", offsetX)
            .putInt("offsetY", offsetY)
            .putFloat("opacity", opacity)
            .putBoolean("glowEnabled", glowEnabled)
            .putInt("glowStrength", glowStrength)
            .apply()
    }
}
