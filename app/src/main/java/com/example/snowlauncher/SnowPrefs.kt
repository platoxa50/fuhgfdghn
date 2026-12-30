package com.example.snowlauncher

import android.content.Context
import android.content.SharedPreferences

object SnowPrefs {
    private const val FILE = "snow_prefs"
    const val KEY_DENSITY = "density"
    const val KEY_WIND = "wind"
    const val KEY_THRESHOLD = "threshold"
    const val KEY_PENGUINS = "penguins"
    const val KEY_RESET_TOKEN = "reset_token"

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun density(context: Context): Float = prefs(context).getFloat(KEY_DENSITY, 1.0f)
    fun wind(context: Context): Float = prefs(context).getFloat(KEY_WIND, 0.25f)
    fun thresholdPx(context: Context): Float = prefs(context).getFloat(KEY_THRESHOLD, 190f)
    fun penguinCount(context: Context): Int = prefs(context).getInt(KEY_PENGUINS, 2)
}
