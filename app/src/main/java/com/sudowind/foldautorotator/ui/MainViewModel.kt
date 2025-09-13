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
import com.sudowind.foldautorotator.service.TestService
import com.sudowind.foldautorotator.service.SimpleNotificationService
import com.sudowind.foldautorotator.service.NotificationTestService
import com.sudowind.foldautorotator.service.AutoStartAccessibilityService
import com.sudowind.foldautorotator.utils.RotationUtils
import com.sudowind.foldautorotator.utils.DebugUtils
import com.sudowind.foldautorotator.utils.NotificationDiagnostics
import com.sudowind.foldautorotator.ui.MainUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine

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
        viewModelScope.launch {
            combine(
                appPreferences.isServiceEnabled,
                appPreferences.isAutoRotationEnabled,
                appPreferences.isDebugModeEnabled
            ) { serviceEnabled, autoRotationEnabled, debugModeEnabled ->
                val hasWriteSettingsPermission = Settings.System.canWrite(activity)
                val hasForegroundServicePermission = activity.checkSelfPermission(
                    android.Manifest.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val hasSensorPermission = activity.checkSelfPermission(
                    android.Manifest.permission.HIGH_SAMPLING_RATE_SENSORS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations()
                val isFoldableDevice = rotationUtils.isFoldableDevice()
                val isAccessibilityServiceEnabled = AutoStartAccessibilityService.isAccessibilityServiceEnabled(activity)
                val currentRotation = try {
                    Settings.System.getInt(activity.contentResolver, Settings.System.ACCELEROMETER_ROTATION)
                } catch (e: Exception) {
                    0
                }

                MainUiState(
                    isServiceEnabled = serviceEnabled,
                    isAutoRotationEnabled = autoRotationEnabled,
                    isDebugModeEnabled = debugModeEnabled,
                    hasWriteSettingsPermission = hasWriteSettingsPermission,
                    isFoldableDevice = isFoldableDevice,
                    currentRotation = currentRotation,
                    hasForegroundServicePermission = hasForegroundServicePermission,
                    hasSensorPermission = hasSensorPermission,
                    isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
                    isAccessibilityServiceEnabled = isAccessibilityServiceEnabled
                )
            }.collect { uiState ->
                _uiState.value = uiState
            }
        }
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
        // 权限检查现在在loadSettings()中自动处理
        // 这里可以添加额外的权限刷新逻辑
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
    
    /**
     * 运行调试检查
     */
    fun runDebugCheck(): String {
        return DebugUtils.checkAllPermissionsAndStatus(activity)
    }
    
    /**
     * 测试传感器
     */
    fun testSensor(onResult: (String) -> Unit) {
        DebugUtils.testSensorListener(activity, onResult)
    }

    fun toggleDebugMode() {
        val newState = !_uiState.value.isDebugModeEnabled
        viewModelScope.launch {
            appPreferences.setDebugModeEnabled(newState)
        }
    }
    
    /**
     * 强制启动服务（用于调试）
     */
    fun forceStartServices() {
        viewModelScope.launch {
            try {
                android.util.Log.d("MainViewModel", "强制启动服务")
                FoldMonitorService.startService(activity)
                ServiceKeepAliveWorker.startPeriodicWork(activity)
                android.util.Log.d("MainViewModel", "服务启动完成")
            } catch (e: Exception) {
                android.util.Log.e("MainViewModel", "强制启动服务失败: ${e.message}")
            }
        }
    }
    
    /**
     * 启动测试服务（用于调试前台服务功能）
     */
    fun startTestService() {
        viewModelScope.launch {
            try {
                android.util.Log.d("MainViewModel", "启动测试服务")
                TestService.startService(activity)
                android.util.Log.d("MainViewModel", "测试服务启动完成")
            } catch (e: Exception) {
                android.util.Log.e("MainViewModel", "启动测试服务失败: ${e.message}")
            }
        }
    }
    
    /**
     * 诊断通知问题
     */
    fun diagnoseNotifications(): String {
        return NotificationDiagnostics.diagnoseNotificationIssues(activity)
    }
    
    /**
     * 测试通知创建
     */
    fun testNotification(): String {
        return NotificationDiagnostics.testCreateNotification(activity)
    }
    
    /**
     * 启动简单通知服务
     */
    fun startSimpleNotificationService() {
        viewModelScope.launch {
            try {
                android.util.Log.d("MainViewModel", "启动简单通知服务")
                SimpleNotificationService.startService(activity)
                android.util.Log.d("MainViewModel", "简单通知服务启动完成")
            } catch (e: Exception) {
                android.util.Log.e("MainViewModel", "启动简单通知服务失败: ${e.message}")
            }
        }
    }
    
    /**
     * 启动通知测试服务
     */
    fun startNotificationTestService() {
        viewModelScope.launch {
            try {
                android.util.Log.d("MainViewModel", "启动通知测试服务")
                NotificationTestService.startService(activity)
                android.util.Log.d("MainViewModel", "通知测试服务启动完成")
            } catch (e: Exception) {
                android.util.Log.e("MainViewModel", "启动通知测试服务失败: ${e.message}")
            }
        }
    }
    
    /**
     * 打开无障碍设置页面
     */
    fun openAccessibilitySettings() {
        AutoStartAccessibilityService.openAccessibilitySettings(activity)
    }
    
    /**
     * 检查无障碍服务状态
     */
    fun refreshAccessibilityServiceStatus() {
        viewModelScope.launch {
            val isAccessibilityServiceEnabled = AutoStartAccessibilityService.isAccessibilityServiceEnabled(activity)
            _uiState.value = _uiState.value.copy(isAccessibilityServiceEnabled = isAccessibilityServiceEnabled)
        }
    }
}
