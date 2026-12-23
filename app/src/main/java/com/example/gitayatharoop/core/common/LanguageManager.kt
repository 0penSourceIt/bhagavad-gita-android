package com.example.gitayatharoop.core.common

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LanguageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    
    private val _currentLanguage = MutableStateFlow(getSelectedLanguage())
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(getThemePreference())
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _baseFontSize = MutableStateFlow(getFontSize())
    val baseFontSize: StateFlow<Float> = _baseFontSize.asStateFlow()

    fun getSelectedLanguage(): String {
        return prefs.getString("language", AppLanguage.HINDI.code) ?: AppLanguage.HINDI.code
    }

    fun setLanguage(lang: String) {
        prefs.edit().putString("language", lang).apply()
        _currentLanguage.value = lang
    }

    fun getThemePreference(): Boolean {
        return prefs.getBoolean("is_dark_theme", false)
    }

    fun setThemePreference(isDark: Boolean) {
        prefs.edit().putBoolean("is_dark_theme", isDark).apply()
        _isDarkTheme.value = isDark
    }

    fun getFontSize(): Float {
        return prefs.getFloat("base_font_size", 12f)
    }

    fun setFontSize(size: Float) {
        prefs.edit().putFloat("base_font_size", size).apply()
        _baseFontSize.value = size
    }

    fun isOnboardingCompleted(): Boolean {
        return prefs.getBoolean("onboarding_completed", false)
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean("onboarding_completed", completed).apply()
    }

    fun saveLastRead(chapterId: Int, verseNumber: Int) {
        prefs.edit().putInt("last_chapter", chapterId).putInt("last_verse", verseNumber).apply()
    }

    fun getLastReadChapter(): Int = prefs.getInt("last_chapter", 1)
    fun getLastReadVerse(): Int = prefs.getInt("last_verse", 1)

    fun isTopBarTutorialCompleted(): Boolean {
        return prefs.getBoolean("topbar_tutorial_completed", false)
    }

    fun setTopBarTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("topbar_tutorial_completed", completed).apply()
    }

    fun isReaderTutorialCompleted(): Boolean {
        return prefs.getBoolean("reader_tutorial_completed", false)
    }

    fun setReaderTutorialCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean("reader_tutorial_completed", completed).apply()
    }
}
