package com.rt334.anyopen.data.local

import android.content.Context
import androidx.core.content.edit
import com.rt334.anyopen.ui.theme.ThemeMode

interface ThemeModeStore {
    fun load(): ThemeMode

    fun save(mode: ThemeMode)
}

class SharedPreferencesThemeModeStore(context: Context) : ThemeModeStore {

    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(): ThemeMode =
        ThemeMode.fromStorage(preferences.getString(KEY_THEME_MODE, null))

    override fun save(mode: ThemeMode) {
        preferences.edit { putString(KEY_THEME_MODE, mode.name) }
    }

    private companion object {
        const val PREFERENCES_NAME = "anyopen_state"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
