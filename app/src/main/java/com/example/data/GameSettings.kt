package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "horror_escape_settings")

enum class GraphicsQuality(
    val level: Int,
    val maxLights: Int,
    val particleCount: Int,
    val renderScale: Float,
) {
    LOW(0, maxLights = 4, particleCount = 45, renderScale = 0.72f),
    MEDIUM(1, maxLights = 6, particleCount = 90, renderScale = 0.88f),
    HIGH(2, maxLights = 8, particleCount = 150, renderScale = 1.0f);

    companion object {
        fun fromLevel(level: Int): GraphicsQuality =
            entries.firstOrNull { it.level == level } ?: MEDIUM
    }
}

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val lookSensitivity: Float = 1.0f,
    val brightness: Float = 1.05f,
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.75f,
    val sfxVolume: Float = 0.90f,
    val subtitlesEnabled: Boolean = true,
    val showCompass: Boolean = true,
    val filmGrainEnabled: Boolean = true,
    val invertY: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val showFps: Boolean = true,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val QUALITY = intPreferencesKey("graphics_quality")
        val SENSITIVITY = floatPreferencesKey("look_sensitivity")
        val BRIGHTNESS = floatPreferencesKey("brightness")
        val MASTER_VOL = floatPreferencesKey("master_volume")
        val MUSIC_VOL = floatPreferencesKey("music_volume")
        val SFX_VOL = floatPreferencesKey("sfx_volume")
        val SUBTITLES = booleanPreferencesKey("subtitles_enabled")
        val SHOW_COMPASS = booleanPreferencesKey("show_compass")
        val FILM_GRAIN = booleanPreferencesKey("film_grain_enabled")
        val INVERT_Y = booleanPreferencesKey("invert_y")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs: Preferences ->
        GameSettings(
            graphicsQuality = GraphicsQuality.fromLevel(prefs[Keys.QUALITY] ?: GraphicsQuality.MEDIUM.level),
            lookSensitivity = (prefs[Keys.SENSITIVITY] ?: 1.0f).coerceIn(0.4f, 2.2f),
            brightness = (prefs[Keys.BRIGHTNESS] ?: 1.05f).coerceIn(0.65f, 1.65f),
            masterVolume = (prefs[Keys.MASTER_VOL] ?: 0.85f).coerceIn(0f, 1f),
            musicVolume = (prefs[Keys.MUSIC_VOL] ?: 0.75f).coerceIn(0f, 1f),
            sfxVolume = (prefs[Keys.SFX_VOL] ?: 0.90f).coerceIn(0f, 1f),
            subtitlesEnabled = prefs[Keys.SUBTITLES] ?: true,
            showCompass = prefs[Keys.SHOW_COMPASS] ?: true,
            filmGrainEnabled = prefs[Keys.FILM_GRAIN] ?: true,
            invertY = prefs[Keys.INVERT_Y] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            showFps = prefs[Keys.SHOW_FPS] ?: true,
        )
    }

    suspend fun save(settings: GameSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.QUALITY] = settings.graphicsQuality.level
            prefs[Keys.SENSITIVITY] = settings.lookSensitivity
            prefs[Keys.BRIGHTNESS] = settings.brightness
            prefs[Keys.MASTER_VOL] = settings.masterVolume
            prefs[Keys.MUSIC_VOL] = settings.musicVolume
            prefs[Keys.SFX_VOL] = settings.sfxVolume
            prefs[Keys.SUBTITLES] = settings.subtitlesEnabled
            prefs[Keys.SHOW_COMPASS] = settings.showCompass
            prefs[Keys.FILM_GRAIN] = settings.filmGrainEnabled
            prefs[Keys.INVERT_Y] = settings.invertY
            prefs[Keys.HAPTICS] = settings.hapticsEnabled
            prefs[Keys.SHOW_FPS] = settings.showFps
        }
    }

    suspend fun resetDefaults() {
        save(GameSettings())
    }
}
