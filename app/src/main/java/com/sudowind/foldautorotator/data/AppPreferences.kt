package com.sudowind.foldautorotator.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class AppPreferences(private val context: Context) {
    
    /**
     * 服务是否启用
     */
    val isServiceEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.SERVICE_ENABLED] ?: false
        }

    /**
     * 自动旋转控制是否启用
     */
    val isAutoRotationEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.AUTO_ROTATION_ENABLED] ?: false
        }

    /**
     * 调试模式是否启用
     */
    val isDebugModeEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.DEBUG_MODE_ENABLED] ?: false
        }

    /**
     * 设置服务启用状态
     */
    suspend fun setServiceEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SERVICE_ENABLED] = enabled
        }
    }

    /**
     * 设置自动旋转启用状态
     */
    suspend fun setAutoRotationEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.AUTO_ROTATION_ENABLED] = enabled
        }
    }

    /**
     * 设置调试模式启用状态
     */
    suspend fun setDebugModeEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DEBUG_MODE_ENABLED] = enabled
        }
    }

    private object PreferencesKeys {
        val SERVICE_ENABLED = booleanPreferencesKey("service_enabled")
        val AUTO_ROTATION_ENABLED = booleanPreferencesKey("auto_rotation_enabled")
        val DEBUG_MODE_ENABLED = booleanPreferencesKey("debug_mode_enabled")
    }
} 