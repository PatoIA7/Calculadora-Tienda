package com.patoia7.calculadoratienda.data.local

import android.content.Context
import com.patoia7.calculadoratienda.ui.theme.AppThemeMode

class ThemePreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadThemeMode(): AppThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, AppThemeMode.PURE_BLACK.name)
        return AppThemeMode.entries.firstOrNull { it.name == saved } ?: AppThemeMode.PURE_BLACK
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    private companion object {
        const val PREFS_NAME = "calculadora_prefs"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
