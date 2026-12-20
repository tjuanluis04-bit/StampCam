package com.stampcam.app.stamp

import android.content.Context

/** Guarda y recupera los ajustes del sello para que la app recuerde tu estilo. */
class StampStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("stampcam", Context.MODE_PRIVATE)

    fun load(): StampSettings = StampSettings.fromJson(prefs.getString(KEY, null))

    fun save(settings: StampSettings) {
        prefs.edit().putString(KEY, settings.toJson()).apply()
    }

    private companion object {
        const val KEY = "stamp_settings"
    }
}
