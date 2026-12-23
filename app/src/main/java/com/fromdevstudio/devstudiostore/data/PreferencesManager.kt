package com.fromdevstudio.devstudiostore.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.storePreferences by preferencesDataStore(name = "dev_store_preferences")

class PreferencesManager(private val context: Context) {
    private val languageKey = stringPreferencesKey("language")
    private val glassKey = booleanPreferencesKey("glass_enabled")
    val language: Flow<String> = context.storePreferences.data.map { it[languageKey] ?: "en" }
    val glassEnabled: Flow<Boolean> = context.storePreferences.data.map { it[glassKey] ?: true }
    suspend fun setLanguage(value: String) { require(value in setOf("en", "gu", "hi")); context.storePreferences.edit { it[languageKey] = value } }
    suspend fun setGlass(value: Boolean) { context.storePreferences.edit { it[glassKey] = value } }
}
