package com.example.util

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ThemeModePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vyroDataStore by preferencesDataStore(name = "vyro_prefs")

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")

    val themeModeFlow: Flow<ThemeModePreference> = context.applicationContext.vyroDataStore.data
        .map { prefs ->
            val raw = prefs[themeKey] ?: ThemeModePreference.DARK.name
            enumValues<ThemeModePreference>().firstOrNull { it.name == raw } ?: ThemeModePreference.DARK
        }

    suspend fun setThemeMode(mode: ThemeModePreference) {
        context.applicationContext.vyroDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }
}
