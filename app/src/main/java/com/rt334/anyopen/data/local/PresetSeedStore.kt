package com.rt334.anyopen.data.local

import android.content.Context
import androidx.core.content.edit

/**
 * Remembers whether the default presets were already offered once for this
 * install. Checking the rule table for emptiness is not enough: deleting every
 * rule would otherwise resurrect the presets on the next launch.
 */
interface PresetSeedStore {
    fun hasSeededPresets(): Boolean

    fun markPresetsSeeded()
}

class SharedPreferencesPresetSeedStore(context: Context) : PresetSeedStore {

    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun hasSeededPresets(): Boolean =
        preferences.getBoolean(KEY_PRESETS_SEEDED, false)

    override fun markPresetsSeeded() {
        preferences.edit { putBoolean(KEY_PRESETS_SEEDED, true) }
    }

    private companion object {
        const val PREFERENCES_NAME = "anyopen_state"
        const val KEY_PRESETS_SEEDED = "presets_seeded"
    }
}
