package com.uvi.crosshair_overlay

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/**
 * 准星外观设置模型，SharedPreferences 为唯一持久化数据源。
 * 字段名与 Flutter 侧 JSON 保持一致。
 */
data class CrosshairSettings(
    val style: String = STYLE_CROSS_GAP,
    val color: Int = DEFAULT_COLOR,
    val size: Float = DEFAULT_SIZE,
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

        fun fromJson(json: String): CrosshairSettings = fromJson(JSONObject(json))

        fun fromJson(obj: JSONObject): CrosshairSettings = CrosshairSettings(
            style = obj.optString("style", STYLE_CROSS_GAP),
            color = obj.optInt("color", DEFAULT_COLOR),
            size = obj.optDouble("size", DEFAULT_SIZE.toDouble()).toFloat(),
            opacity = obj.optDouble("opacity", DEFAULT_OPACITY.toDouble()).toFloat(),
            glowEnabled = obj.optBoolean("glowEnabled", true),
            glowStrength = obj.optInt("glowStrength", DEFAULT_GLOW),
        )

        fun load(context: Context): CrosshairSettings {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            return CrosshairSettings(
                style = prefs.getString("style", STYLE_CROSS_GAP) ?: STYLE_CROSS_GAP,
                color = prefs.getInt("color", DEFAULT_COLOR),
                size = prefs.getFloat("size", DEFAULT_SIZE),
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
            .putFloat("opacity", opacity)
            .putBoolean("glowEnabled", glowEnabled)
            .putInt("glowStrength", glowStrength)
            .apply()
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("style", style)
        put("color", color)
        put("size", size.toDouble())
        put("opacity", opacity.toDouble())
        put("glowEnabled", glowEnabled)
        put("glowStrength", glowStrength)
    }

    fun toJsonString(): String = toJson().toString()
}
