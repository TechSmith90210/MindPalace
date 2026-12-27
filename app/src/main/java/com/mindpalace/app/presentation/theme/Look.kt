package com.mindpalace.app.presentation.theme

import android.app.UiModeManager
import android.content.Context
import androidx.core.content.edit

/** Whether the app is light or dark. [Phone] follows the phone. */
enum class Look(val title: String, val mode: Int) {
    Phone("Auto", UiModeManager.MODE_NIGHT_AUTO),
    Light("Light", UiModeManager.MODE_NIGHT_NO),
    Dark("Dark", UiModeManager.MODE_NIGHT_YES);

    /** Android keeps it for this app and redraws the open screen. It cannot be asked for later. */
    fun use(context: Context) {
        preferences(context).edit { putString(KEY, name) }
        context.getSystemService(UiModeManager::class.java).setApplicationNightMode(mode)
    }

    companion object {
        private const val KEY = "look"

        // Not in the backup, because Android does not back up its own part either.
        private fun preferences(context: Context) =
            context.getSharedPreferences("look", Context.MODE_PRIVATE)

        fun chosen(context: Context): Look {
            val name = preferences(context).getString(KEY, null)
            return entries.find { it.name == name } ?: Phone
        }
    }
}
