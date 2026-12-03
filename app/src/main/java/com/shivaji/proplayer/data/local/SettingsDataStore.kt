package com.shivaji.proplayer.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shivaji.proplayer.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "proplayer_settings")

data class PlayerSettings(
    val themeMode: AppThemeMode = AppThemeMode.PISTA_DARK,
    val defaultDecoder: String = "HW+", // HW, HW+, SW
    val defaultSpeed: Float = 1.0f,
    val autoResume: Boolean = true,
    val autoPlayNext: Boolean = true,
    val backgroundPlayMode: String = "AUDIO_ONLY", // CONTINUE, AUDIO_ONLY, PAUSE
    val brightnessGesture: Boolean = true,
    val volumeGesture: Boolean = true,
    val horizontalSeekGesture: Boolean = true,
    val doubleTapGesture: Boolean = true,
    val pinchZoomGesture: Boolean = true,
    val seekIntervalSec: Int = 10,
    val gestureSensitivity: Float = 1.0f,
    val subtitleFontSize: Float = 18f,
    val subtitleColorHex: Long = 0xFFFFFFFF,
    val subtitleBgOpacity: Float = 0.55f,
    val subtitlePositionBottomPadding: Float = 36f,
    val showHiddenVideos: Boolean = false,
    val visibleToolbarButtons: Set<String> = setOf(
        "ROTATE", "MUTE", "SPEED", "EQUALIZER", "AB_REPEAT", "ASPECT", "SCREENSHOT", "SKIP_INTRO"
    )
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_DECODER = stringPreferencesKey("default_decoder")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val AUTO_RESUME = booleanPreferencesKey("auto_resume")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val BG_PLAY_MODE = stringPreferencesKey("bg_play_mode")
        val BRIGHTNESS_GESTURE = booleanPreferencesKey("brightness_gesture")
        val VOLUME_GESTURE = booleanPreferencesKey("volume_gesture")
        val HORIZONTAL_SEEK = booleanPreferencesKey("horizontal_seek")
        val DOUBLE_TAP = booleanPreferencesKey("double_tap")
        val PINCH_ZOOM = booleanPreferencesKey("pinch_zoom")
        val SEEK_INTERVAL = intPreferencesKey("seek_interval")
        val GESTURE_SENSITIVITY = floatPreferencesKey("gesture_sensitivity")
        val SUBTITLE_SIZE = floatPreferencesKey("subtitle_size")
        val SUBTITLE_BG_OPACITY = floatPreferencesKey("subtitle_bg_opacity")
        val SHOW_HIDDEN = booleanPreferencesKey("show_hidden")
        val TOOLBAR_BUTTONS = stringPreferencesKey("toolbar_buttons")
    }

    val settingsFlow: Flow<PlayerSettings> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: AppThemeMode.PISTA_DARK.name
        val theme = runCatching { AppThemeMode.valueOf(themeStr) }.getOrDefault(AppThemeMode.PISTA_DARK)
        val toolbarRaw = prefs[Keys.TOOLBAR_BUTTONS]
        val toolbarSet = if (toolbarRaw.isNullOrBlank()) {
            PlayerSettings().visibleToolbarButtons
        } else {
            toolbarRaw.split(",").filter { it.isNotBlank() }.toSet()
        }

        PlayerSettings(
            themeMode = theme,
            defaultDecoder = prefs[Keys.DEFAULT_DECODER] ?: "HW+",
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            autoResume = prefs[Keys.AUTO_RESUME] ?: true,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            backgroundPlayMode = prefs[Keys.BG_PLAY_MODE] ?: "AUDIO_ONLY",
            brightnessGesture = prefs[Keys.BRIGHTNESS_GESTURE] ?: true,
            volumeGesture = prefs[Keys.VOLUME_GESTURE] ?: true,
            horizontalSeekGesture = prefs[Keys.HORIZONTAL_SEEK] ?: true,
            doubleTapGesture = prefs[Keys.DOUBLE_TAP] ?: true,
            pinchZoomGesture = prefs[Keys.PINCH_ZOOM] ?: true,
            seekIntervalSec = prefs[Keys.SEEK_INTERVAL] ?: 10,
            gestureSensitivity = prefs[Keys.GESTURE_SENSITIVITY] ?: 1.0f,
            subtitleFontSize = prefs[Keys.SUBTITLE_SIZE] ?: 18f,
            subtitleBgOpacity = prefs[Keys.SUBTITLE_BG_OPACITY] ?: 0.55f,
            showHiddenVideos = prefs[Keys.SHOW_HIDDEN] ?: false,
            visibleToolbarButtons = toolbarSet
        )
    }

    suspend fun updateTheme(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateDecoder(decoder: String) {
        context.dataStore.edit { it[Keys.DEFAULT_DECODER] = decoder }
    }

    suspend fun updateBoolean(keyName: String, value: Boolean) {
        context.dataStore.edit { prefs ->
            when (keyName) {
                "auto_resume" -> prefs[Keys.AUTO_RESUME] = value
                "auto_play_next" -> prefs[Keys.AUTO_PLAY_NEXT] = value
                "brightness_gesture" -> prefs[Keys.BRIGHTNESS_GESTURE] = value
                "volume_gesture" -> prefs[Keys.VOLUME_GESTURE] = value
                "horizontal_seek" -> prefs[Keys.HORIZONTAL_SEEK] = value
                "double_tap" -> prefs[Keys.DOUBLE_TAP] = value
                "pinch_zoom" -> prefs[Keys.PINCH_ZOOM] = value
                "show_hidden" -> prefs[Keys.SHOW_HIDDEN] = value
            }
        }
    }

    suspend fun updateSeekInterval(seconds: Int) {
        context.dataStore.edit { it[Keys.SEEK_INTERVAL] = seconds }
    }

    suspend fun updateGestureSensitivity(value: Float) {
        context.dataStore.edit { it[Keys.GESTURE_SENSITIVITY] = value }
    }

    suspend fun updateSubtitleStyle(size: Float, bgOpacity: Float) {
        context.dataStore.edit {
            it[Keys.SUBTITLE_SIZE] = size
            it[Keys.SUBTITLE_BG_OPACITY] = bgOpacity
        }
    }

    suspend fun updateBgPlayMode(mode: String) {
        context.dataStore.edit { it[Keys.BG_PLAY_MODE] = mode }
    }

    suspend fun updateToolbarButtons(buttons: Set<String>) {
        context.dataStore.edit { it[Keys.TOOLBAR_BUTTONS] = buttons.joinToString(",") }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}
