package com.dynamicisland.s26.storage

import android.content.Context
import com.dynamicisland.s26.model.CalibrationConfig
import com.dynamicisland.s26.model.IslandTheme

object CalibrationStore {
    private const val PREFS = "dynamic_island_prefs"
    private const val KEY_OFFSET_X = "offset_x"
    private const val KEY_OFFSET_Y = "offset_y"
    private const val KEY_DEAD_ZONE = "dead_zone"
    private const val KEY_PILL_HEIGHT = "pill_height"
    private const val KEY_THEME = "theme"

    fun load(context: Context): CalibrationConfig {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val themeName = prefs.getString(KEY_THEME, IslandTheme.CLASSIC_BLACK.name)
        val theme = runCatching { IslandTheme.valueOf(themeName ?: "") }
            .getOrDefault(IslandTheme.CLASSIC_BLACK)
        return CalibrationConfig(
            offsetXDp = prefs.getFloat(KEY_OFFSET_X, 0f),
            offsetYDp = prefs.getFloat(KEY_OFFSET_Y, 0f),
            deadZoneDp = prefs.getFloat(KEY_DEAD_ZONE, 38f),
            pillHeightDp = prefs.getFloat(KEY_PILL_HEIGHT, 34f),
            theme = theme
        )
    }

    fun save(context: Context, config: CalibrationConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_OFFSET_X, config.offsetXDp)
            .putFloat(KEY_OFFSET_Y, config.offsetYDp)
            .putFloat(KEY_DEAD_ZONE, config.deadZoneDp)
            .putFloat(KEY_PILL_HEIGHT, config.pillHeightDp)
            .putString(KEY_THEME, config.theme.name)
            .apply()
    }
}
