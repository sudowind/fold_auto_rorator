package com.sudowind.foldautorotator.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sudowind.foldautorotator.data.AppPreferences
import com.sudowind.foldautorotator.service.FoldMonitorService
import com.sudowind.foldautorotator.service.ServiceKeepAliveWorker
import com.sudowind.foldautorotator.utils.RotationUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainViewModel(
    private val appPreferences: AppPreferences,
    private val rotationUtils: RotationUtils,
    private val activity: Activity
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()
    
    init {
        loadSettings()
    }
    
    private fun loadSettings() {
        // 启动协程来监听服务状态
        viewModelScope.launch {
            appPreferences.isServiceEnabled.collectLatest { isServiceEnabled ->
                _uiState.value = _uiState.value.copy(
                    isServiceEnabled = isServiceEnabled
                )
            }
        }
        
        // 启动协程来监听自动旋转状态
        viewModelScope.launch {
            appPreferences.isAutoRotationEnabled.collectLatest { isAutoRotationEnabled ->
                _uiState.value = _uiState.value.copy(
                    isAutoRotationEnabled = isAutoRotationEnabled
                )
            }
        }
        
        // 检查权限
        checkPermissions()
    }
    
    private fun checkPermissions() {
        val hasWriteSettingsPermission = rotationUtils.canWriteSettings()
        val isFoldableDevice = rotationUtils.isFoldableDevice()
        val currentRotation = rotationUtils.getCurrentRotation()
        
        // 检查前台服务权限
        val hasForegroundServicePermission = activity.checkSelfPermission(
            android.Manifest.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        
        // 检查传感器权限
        val hasSensorPermission = activity.checkSelfPermission(
            android.Manifest.permission.HIGH_SAMPLING_RATE_SENSORS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        
        // 检查电池优化状态
        val isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations()
        
        _uiState.value = _uiState.value.copy(
            hasWriteSettingsPermission = hasWriteSettingsPermission,
            isFoldableDevice = isFoldableDevice,
            currentRotation = currentRotation,
            hasForegroundServicePermission = hasForegroundServicePermission,
            hasSensorPermission = hasSensorPermission,
            isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations
        )
    }
    
    fun toggleService() {
        val newState = !_uiState.value.isServiceEnabled
        viewModelScope.launch {
            appPreferences.setServiceEnabled(newState)
            if (newState) {
                // 检查前台服务权限
                if (_uiState.value.hasForegroundServicePermission) {
                    FoldMonitorService.startService(activity)
                    // 启动WorkManager任务
                    ServiceKeepAliveWorker.startPeriodicWork(activity)
                } else {
                    // 如果没有权限，记录错误并更新状态
                    android.util.Log.e("MainViewModel", "缺少前台服务权限")
                    appPreferences.setServiceEnabled(false)
                    _uiState.value = _uiState.value.copy(isServiceEnabled = false)
                }
            } else {
                FoldMonitorService.stopService(activity)
                // 停止WorkManager任务
                ServiceKeepAliveWorker.stopPeriodicWork(activity)
            }
        }
    }
    
    fun toggleAutoRotation() {
        val newState = !_uiState.value.isAutoRotationEnabled
        viewModelScope.launch {
            appPreferences.setAutoRotationEnabled(newState)
        }
    }
    
    fun requestWriteSettingsPermission(activity: Activity) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${activity.packageName}")
        }
        activity.startActivity(intent)
    }
    
    fun refreshPermissions() {
        checkPermissions()
    }
    
    /**
     * 检查是否忽略电池优化
     */
    private fun isIgnoringBatteryOptimizations(): Boolean {
        return try {
            val powerManager = activity.getSystemService(Activity.POWER_SERVICE) as PowerManager
            powerManager.isIgnoringBatteryOptimizations(activity.packageName)
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * 请求忽略电池优化
     */
    fun requestIgnoreBatteryOptimizations() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${activity.packageName}")
            }
            activity.startActivity(intent)
        } catch (e: Exception) {
            android.util.Log.e("MainViewModel", "请求忽略电池优化失败: ${e.message}")
        }
    }
}

data class MainUiState(
    val isServiceEnabled: Boolean = false,
    val isAutoRotationEnabled: Boolean = false,
    val hasWriteSettingsPermission: Boolean = false,
    val isFoldableDevice: Boolean = false,
    val currentRotation: Int = 0,
    val hasForegroundServicePermission: Boolean = false,
    val hasSensorPermission: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false
) 