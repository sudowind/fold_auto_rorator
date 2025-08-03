package com.sudowind.foldautorotator.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class AppPreferences(private val context: Context) {
    
    private val isAutoRotationEnabledKey = booleanPreferencesKey("is_auto_rotation_enabled")
    private val isServiceEnabledKey = booleanPreferencesKey("is_service_enabled")
    
    val isAutoRotationEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[isAutoRotationEnabledKey] ?: false
        }
    
    val isServiceEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[isServiceEnabledKey] ?: false
        }
    
    suspend fun setAutoRotationEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[isAutoRotationEnabledKey] = enabled
        }
    }
    
    suspend fun setServiceEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[isServiceEnabledKey] = enabled
        }
    }
} 