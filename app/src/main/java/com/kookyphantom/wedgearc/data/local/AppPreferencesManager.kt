package com.kookyphantom.wedgearc.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

data class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
)

val SUPPORTED_LANGUAGES = listOf(
    AppLanguage("en", "English", "English"),
    AppLanguage("es", "Español", "Spanish"),
    AppLanguage("pt", "Português", "Portuguese"),
    AppLanguage("fr", "Français", "French"),
    AppLanguage("de", "Deutsch", "German"),
    AppLanguage("hi", "हिन्दी", "Hindi"),
    AppLanguage("ja", "日本語", "Japanese"),
    AppLanguage("ar", "العربية", "Arabic"),
)

class AppPreferencesManager private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _hasCompletedOnboarding = MutableStateFlow(
        prefs.getBoolean(KEY_ONBOARDING_DONE, false),
    )
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    private val _hasSelectedLanguage = MutableStateFlow(
        prefs.getBoolean(KEY_LANGUAGE_SELECTED, false),
    )
    val hasSelectedLanguage: StateFlow<Boolean> = _hasSelectedLanguage.asStateFlow()

    private val _languageCode = MutableStateFlow(readInitialLanguage())
    val languageCode: StateFlow<String> = _languageCode.asStateFlow()

    private val _dontShowTutorialAgain = MutableStateFlow(
        prefs.getBoolean(KEY_DONT_SHOW_TUTORIAL, false),
    )
    val dontShowTutorialAgain: StateFlow<Boolean> = _dontShowTutorialAgain.asStateFlow()

    private val _tutorialReplayRequested = MutableStateFlow(false)
    val tutorialReplayRequested: StateFlow<Boolean> = _tutorialReplayRequested.asStateFlow()

    private fun readThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    private fun readInitialLanguage(): String {
        val saved = prefs.getString(KEY_LANGUAGE_CODE, null)
        if (saved != null && SUPPORTED_LANGUAGES.any { it.code == saved }) return saved
        val sys = Locale.getDefault().language
        return if (SUPPORTED_LANGUAGES.any { it.code == sys }) sys else "en"
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setLanguage(code: String) {
        prefs.edit()
            .putString(KEY_LANGUAGE_CODE, code)
            .putBoolean(KEY_LANGUAGE_SELECTED, true)
            .apply()
        _languageCode.value = code
        _hasSelectedLanguage.value = true
    }

    fun markLanguageSelected() {
        prefs.edit().putBoolean(KEY_LANGUAGE_SELECTED, true).apply()
        _hasSelectedLanguage.value = true
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
        _hasCompletedOnboarding.value = true
    }

    fun resetOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, false).apply()
        _hasCompletedOnboarding.value = false
    }

    fun setDontShowTutorialAgain(dontShow: Boolean) {
        prefs.edit().putBoolean(KEY_DONT_SHOW_TUTORIAL, dontShow).apply()
        _dontShowTutorialAgain.value = dontShow
    }

    fun requestTutorialReplay() {
        _tutorialReplayRequested.value = true
    }

    fun consumeTutorialReplay() {
        _tutorialReplayRequested.value = false
    }

    companion object {
        private const val PREFS_NAME = "wedgearc_ui_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_LANGUAGE_SELECTED = "language_selected"
        private const val KEY_LANGUAGE_CODE = "language_code"
        private const val KEY_DONT_SHOW_TUTORIAL = "dont_show_tutorial_again"

        @Volatile
        private var instance: AppPreferencesManager? = null

        fun getInstance(context: Context): AppPreferencesManager {
            return instance ?: synchronized(this) {
                instance ?: AppPreferencesManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
