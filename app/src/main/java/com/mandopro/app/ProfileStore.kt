package com.mandopro.app

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/** Guarda y lee los perfiles de control (uno por juego) en SharedPreferences, como JSON. */
object ProfileStore {
    private const val PREFS = "mando_pro_profiles"
    private const val KEY_PROFILES = "profiles_json"
    private val gson = Gson()

    fun loadAll(context: Context): MutableMap<String, ControlProfile> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_PROFILES, null) ?: return mutableMapOf()
        val type = object : TypeToken<MutableMap<String, ControlProfile>>() {}.type
        return try {
            gson.fromJson(json, type) ?: mutableMapOf()
        } catch (e: Exception) {
            mutableMapOf()
        }
    }

    fun save(context: Context, profile: ControlProfile) {
        val all = loadAll(context)
        all[profile.packageName] = profile
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_PROFILES, gson.toJson(all)).apply()
    }

    fun get(context: Context, packageName: String): ControlProfile? =
        loadAll(context)[packageName]

    fun getOrDefault(context: Context, packageName: String, displayName: String): ControlProfile =
        get(context, packageName) ?: ControlProfile.genericDefault(packageName, displayName)
}
