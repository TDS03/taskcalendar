package ru.kgu.taskcalendar

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate


object UiSettings {

    private const val FILE_NAME = "calendar_settings"
    private const val KEY_DARK = "dark_theme"


    fun isDark(context: Context): Boolean {
        return context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DARK, false)
    }

    fun saveDark(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK, enabled)
            .apply()
    }

    fun applySaved(context: Context) {
        val mode = if (isDark(context)) {
            AppCompatDelegate.MODE_NIGHT_YES
        } else {
            AppCompatDelegate.MODE_NIGHT_NO
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}