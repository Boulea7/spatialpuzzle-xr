package io.github.boulea7.spatialpuzzle.platform

import android.content.Context
import android.content.SharedPreferences
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.app.SettingsStore
import io.github.boulea7.spatialpuzzle.app.ThemeMode
import io.github.boulea7.spatialpuzzle.domain.puzzle.EdgeStyle

/**
 * [PuzzleSettings] 的 SharedPreferences 持久化（SPEC §7.1：
 * `settings.xml` ↔ `SharedPreferences("spatialpuzzle_settings")`；§7.3 键表）。
 *
 * 键与 [PuzzleSettings] 字段一一对应、均有默认值；写入用 `apply()`
 * （磁盘异步）。每次 [load] 都过 [PuzzleSettings.coerced]，手改/旧版
 * 偏好不可能把越界值带进运行时。控制器只依赖 [SettingsStore] 接口。
 */
class SettingsPrefs(private val prefs: SharedPreferences) : SettingsStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    override fun load(): PuzzleSettings {
        val defaults = PuzzleSettings()
        return PuzzleSettings(
            locale = parseLocale(prefs.getString(KEY_LOCALE, null), defaults.locale),
            theme = parseTheme(prefs.getString(KEY_THEME, null), defaults.theme),
            textScale = prefs.getFloat(KEY_TEXT_SCALE, defaults.textScale),
            reduceMotion = prefs.getBoolean(KEY_REDUCE_MOTION, defaults.reduceMotion),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, defaults.hapticsEnabled),
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, defaults.soundEnabled),
            soundVolume = prefs.getFloat(KEY_SOUND_VOLUME, defaults.soundVolume),
            edgeStyle = parseEdgeStyle(prefs.getString(KEY_EDGE_STYLE, null), defaults.edgeStyle),
            ghostOpacity = prefs.getFloat(KEY_GHOST_OPACITY, defaults.ghostOpacity),
            mrPieceMeters = prefs.getFloat(KEY_MR_PIECE_METERS, defaults.mrPieceMeters),
            mrScatterRadius = prefs.getFloat(KEY_MR_SCATTER_RADIUS, defaults.mrScatterRadius),
            lastImageId = prefs.getString(KEY_LAST_IMAGE_ID, defaults.lastImageId),
            lastGridN = prefs.getInt(KEY_LAST_GRID_N, defaults.lastGridN),
            onboardingSeen = prefs.getBoolean(KEY_ONBOARDING_SEEN, defaults.onboardingSeen),
        ).coerced()
    }

    override fun save(settings: PuzzleSettings) {
        val s = settings.coerced()
        prefs.edit().apply {
            putString(KEY_LOCALE, s.locale.name)
            putString(KEY_THEME, s.theme.name)
            putFloat(KEY_TEXT_SCALE, s.textScale)
            putBoolean(KEY_REDUCE_MOTION, s.reduceMotion)
            putBoolean(KEY_HAPTICS_ENABLED, s.hapticsEnabled)
            putBoolean(KEY_SOUND_ENABLED, s.soundEnabled)
            putFloat(KEY_SOUND_VOLUME, s.soundVolume)
            putString(KEY_EDGE_STYLE, s.edgeStyle.name)
            putFloat(KEY_GHOST_OPACITY, s.ghostOpacity)
            putFloat(KEY_MR_PIECE_METERS, s.mrPieceMeters)
            putFloat(KEY_MR_SCATTER_RADIUS, s.mrScatterRadius)
            if (s.lastImageId == null) remove(KEY_LAST_IMAGE_ID) else putString(KEY_LAST_IMAGE_ID, s.lastImageId)
            putInt(KEY_LAST_GRID_N, s.lastGridN)
            putBoolean(KEY_ONBOARDING_SEEN, s.onboardingSeen)
            apply()
        }
    }

    private fun parseLocale(stored: String?, default: LocaleTag): LocaleTag {
        if (stored == null) return default
        runCatching { return LocaleTag.valueOf(stored) }
        return when (stored.lowercase()) {
            "zh-cn", "zh" -> LocaleTag.ZH_CN
            "en-us", "en" -> LocaleTag.EN_US
            else -> default
        }
    }

    private fun parseTheme(stored: String?, default: ThemeMode): ThemeMode {
        if (stored == null) return default
        runCatching { return ThemeMode.valueOf(stored) }
        return when (stored.lowercase()) {
            "light" -> ThemeMode.LIGHT
            "dark" -> ThemeMode.DARK
            "high_contrast", "highcontrast" -> ThemeMode.HIGH_CONTRAST
            else -> default
        }
    }

    private fun parseEdgeStyle(stored: String?, default: EdgeStyle): EdgeStyle {
        if (stored == null) return default
        runCatching { return EdgeStyle.valueOf(stored) }
        return when (stored.lowercase()) {
            "jigsaw" -> EdgeStyle.JIGSAW
            "square" -> EdgeStyle.SQUARE
            else -> default
        }
    }

    companion object {
        const val PREFS_NAME: String = "spatialpuzzle_settings"

        const val KEY_LOCALE = "locale"
        const val KEY_THEME = "theme"
        const val KEY_TEXT_SCALE = "textScale"
        const val KEY_REDUCE_MOTION = "reduceMotion"
        const val KEY_HAPTICS_ENABLED = "hapticsEnabled"
        const val KEY_SOUND_ENABLED = "soundEnabled"
        const val KEY_SOUND_VOLUME = "soundVolume"
        const val KEY_EDGE_STYLE = "edgeStyle"
        const val KEY_GHOST_OPACITY = "ghostOpacity"
        const val KEY_MR_PIECE_METERS = "mrPieceMeters"
        const val KEY_MR_SCATTER_RADIUS = "mrScatterRadius"
        const val KEY_LAST_IMAGE_ID = "lastImageId"
        const val KEY_LAST_GRID_N = "lastGridN"
        const val KEY_ONBOARDING_SEEN = "onboardingSeen"
    }
}
