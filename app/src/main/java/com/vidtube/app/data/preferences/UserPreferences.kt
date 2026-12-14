package com.vidtube.app.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

class UserPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("vidtube_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _autoplayNext = MutableStateFlow(prefs.getBoolean(KEY_AUTOPLAY_NEXT, true))
    val autoplayNext: StateFlow<Boolean> = _autoplayNext.asStateFlow()

    private val _resumePlayback = MutableStateFlow(prefs.getBoolean(KEY_RESUME_PLAYBACK, true))
    val resumePlayback: StateFlow<Boolean> = _resumePlayback.asStateFlow()

    private val _defaultSpeed = MutableStateFlow(prefs.getFloat(KEY_DEFAULT_SPEED, 1.0f))
    val defaultSpeed: StateFlow<Float> = _defaultSpeed.asStateFlow()

    private fun loadThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.DARK)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setAutoplayNext(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTOPLAY_NEXT, enabled).apply()
        _autoplayNext.value = enabled
    }

    fun setResumePlayback(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RESUME_PLAYBACK, enabled).apply()
        _resumePlayback.value = enabled
    }

    fun setDefaultSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.0f)
        prefs.edit().putFloat(KEY_DEFAULT_SPEED, safe).apply()
        _defaultSpeed.value = safe
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_AUTOPLAY_NEXT = "autoplay_next"
        private const val KEY_RESUME_PLAYBACK = "resume_playback"
        private const val KEY_DEFAULT_SPEED = "default_speed"
    }
}
