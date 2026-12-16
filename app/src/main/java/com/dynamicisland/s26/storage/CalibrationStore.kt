package com.dynamicisland.s26.storage

import android.content.Context
import com.dynamicisland.s26.animation.MotionPreset
import com.dynamicisland.s26.model.CalibrationConfig
import com.dynamicisland.s26.model.IdleStyle
import com.dynamicisland.s26.model.IslandTheme

object CalibrationStore {
    private const val PREFS = "dynamic_island_prefs"
    private const val KEY_OFFSET_X = "offset_x"
    private const val KEY_OFFSET_Y = "offset_y"
    private const val KEY_DEAD_ZONE = "dead_zone"
    private const val KEY_PILL_HEIGHT = "pill_height"
    private const val KEY_THEME = "theme"
    private const val KEY_IDLE_STYLE = "idle_style"
    private const val KEY_HAPTICS = "haptics"
    private const val KEY_AUTO_BOOT = "auto_boot"
    private const val KEY_PRIVACY_HIDE_BODY = "privacy_hide_body"
    private const val KEY_SYSTEM_STATS = "system_stats"
    private const val KEY_MUTED_PACKAGES = "muted_packages"
    private const val KEY_HIDE_WHEN_LOCKED = "hide_when_locked"
    private const val KEY_LOCAL_API = "local_api_enabled"
    private const val KEY_MOTION_PRESET = "motion_preset"
    private const val KEY_MATCH_SYSTEM_SPEED = "match_system_speed"
    private const val KEY_BLEND_STATUS_BAR = "blend_status_bar"
    private const val KEY_BLEND_POPUPS = "blend_popups"
    private const val KEY_TOUCH_DEBUG = "touch_debug"

    fun load(context: Context): CalibrationConfig {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val themeName = prefs.getString(KEY_THEME, IslandTheme.CLASSIC_BLACK.name)
        val theme = runCatching { IslandTheme.valueOf(themeName ?: "") }
            .getOrDefault(IslandTheme.CLASSIC_BLACK)
        val idleName = prefs.getString(KEY_IDLE_STYLE, IdleStyle.HIDDEN.name)
        val idleStyle = runCatching { IdleStyle.valueOf(idleName ?: "") }
            .getOrDefault(IdleStyle.HIDDEN)
        val muted = prefs.getStringSet(KEY_MUTED_PACKAGES, emptySet())?.toSet() ?: emptySet()
        return CalibrationConfig(
            offsetXDp = prefs.getFloat(KEY_OFFSET_X, 0f),
            offsetYDp = prefs.getFloat(KEY_OFFSET_Y, 0f),
            deadZoneDp = prefs.getFloat(KEY_DEAD_ZONE, 38f),
            pillHeightDp = prefs.getFloat(KEY_PILL_HEIGHT, 34f),
            theme = theme,
            idleStyle = idleStyle,
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            autoStartOnBoot = prefs.getBoolean(KEY_AUTO_BOOT, true),
            privacyHideBody = prefs.getBoolean(KEY_PRIVACY_HIDE_BODY, false),
            showSystemStats = prefs.getBoolean(KEY_SYSTEM_STATS, false),
            mutedPackages = muted,
            hideWhenLocked = prefs.getBoolean(KEY_HIDE_WHEN_LOCKED, true),
            localApiEnabled = prefs.getBoolean(KEY_LOCAL_API, false),
            motionPreset = runCatching { MotionPreset.valueOf(prefs.getString(KEY_MOTION_PRESET, null) ?: "") }
                .getOrDefault(MotionPreset.NATURAL),
            matchSystemAnimationSpeed = prefs.getBoolean(KEY_MATCH_SYSTEM_SPEED, true),
            blendSeamlessStatusBar = prefs.getBoolean(KEY_BLEND_STATUS_BAR, false),
            blendReplacePopups = prefs.getBoolean(KEY_BLEND_POPUPS, false),
            touchDebug = prefs.getBoolean(KEY_TOUCH_DEBUG, false)
        )
    }

    fun save(context: Context, config: CalibrationConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_OFFSET_X, config.offsetXDp)
            .putFloat(KEY_OFFSET_Y, config.offsetYDp)
            .putFloat(KEY_DEAD_ZONE, config.deadZoneDp)
            .putFloat(KEY_PILL_HEIGHT, config.pillHeightDp)
            .putString(KEY_THEME, config.theme.name)
            .putString(KEY_IDLE_STYLE, config.idleStyle.name)
            .putBoolean(KEY_HAPTICS, config.hapticsEnabled)
            .putBoolean(KEY_AUTO_BOOT, config.autoStartOnBoot)
            .putBoolean(KEY_PRIVACY_HIDE_BODY, config.privacyHideBody)
            .putBoolean(KEY_SYSTEM_STATS, config.showSystemStats)
            .putStringSet(KEY_MUTED_PACKAGES, config.mutedPackages)
            .putBoolean(KEY_HIDE_WHEN_LOCKED, config.hideWhenLocked)
            .putBoolean(KEY_LOCAL_API, config.localApiEnabled)
            .putString(KEY_MOTION_PRESET, config.motionPreset.name)
            .putBoolean(KEY_MATCH_SYSTEM_SPEED, config.matchSystemAnimationSpeed)
            .putBoolean(KEY_BLEND_STATUS_BAR, config.blendSeamlessStatusBar)
            .putBoolean(KEY_BLEND_POPUPS, config.blendReplacePopups)
            .putBoolean(KEY_TOUCH_DEBUG, config.touchDebug)
            .apply()
    }
}
