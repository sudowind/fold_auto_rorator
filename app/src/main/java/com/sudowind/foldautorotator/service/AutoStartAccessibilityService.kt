package com.sudowind.foldautorotator.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class AutoStartAccessibilityService : AccessibilityService() {
    companion object {
        private const val TAG = "AutoStartAccessibility"
        
        /**
         * 检查无障碍服务是否已启用
         */
        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            val accessibilityManager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
            val enabledServices = accessibilityManager.getEnabledAccessibilityServiceList(0xFFFFFFFF.toInt())
            return enabledServices.any { it.resolveInfo.serviceInfo.packageName == context.packageName }
        }
        
        /**
         * 打开无障碍设置页面
         */
        fun openAccessibilitySettings(context: Context) {
            try {
                val intent = Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
                Toast.makeText(context, "请在无障碍设置中启用" + context.getString(com.sudowind.foldautorotator.R.string.app_name), Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Log.e(TAG, "打开无障碍设置失败: ${e.message}")
            }
        }
    }
    
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var appPreferences: com.sudowind.foldautorotator.data.AppPreferences

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "🚀 无障碍服务已连接 - PID: ${android.os.Process.myPid()}")
        
        appPreferences = com.sudowind.foldautorotator.data.AppPreferences(this)
        
        // 启动保活监控
        startKeepAliveMonitoring()
        
        // 显示连接成功提示
        Toast.makeText(this, "折叠屏自动旋转服务已启动", Toast.LENGTH_SHORT).show()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 无障碍服务的主要功能，这里我们主要用于保活和自启动
        event?.let {
            // 只在调试模式下记录详细日志
            serviceScope.launch {
                val isDebugModeEnabled = appPreferences.isDebugModeEnabled.first()
                if (isDebugModeEnabled) {
                    Log.d(TAG, "🔍 [调试模式] 收到无障碍事件: ${AccessibilityEvent.eventTypeToString(it.eventType)}")
                }
            }
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "⚠️ 无障碍服务被中断")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "🛑 无障碍服务已销毁 - PID: ${android.os.Process.myPid()}")
        
        serviceScope.cancel()
        
        // 尝试重启服务
        serviceScope.launch {
            val isServiceEnabled = appPreferences.isServiceEnabled.first()
            if (isServiceEnabled) {
                Log.d(TAG, "🔄 尝试重启主服务")
                delay(2000)
                FoldMonitorService.startService(this@AutoStartAccessibilityService)
                KeepAliveService.startService(this@AutoStartAccessibilityService)
            }
        }
    }
    
    /**
     * 启动保活监控
     */
    private fun startKeepAliveMonitoring() {
        serviceScope.launch {
            while (true) {
                delay(30000) // 每30秒检查一次
                
                try {
                    val isServiceEnabled = appPreferences.isServiceEnabled.first()
                    val isDebugModeEnabled = appPreferences.isDebugModeEnabled.first()
                    
                    if (!isServiceEnabled) {
                        Log.d(TAG, "主服务已禁用，停止保活监控")
                        break
                    }
                    
                    // 检查主服务是否在运行
                    val isMainServiceRunning = FoldMonitorService.isServiceRunning(this@AutoStartAccessibilityService)
                    val isKeepAliveServiceRunning = KeepAliveService.isServiceRunning(this@AutoStartAccessibilityService)
                    
                    if (isDebugModeEnabled) {
                        Log.d(TAG, "🔍 [保活检查] 主服务: ${if (isMainServiceRunning) "运行中" else "未运行"} | 保活服务: ${if (isKeepAliveServiceRunning) "运行中" else "未运行"}")
                    }
                    
                    // 如果主服务未运行，尝试启动
                    if (!isMainServiceRunning) {
                        Log.w(TAG, "主服务未运行，尝试启动")
                        FoldMonitorService.startService(this@AutoStartAccessibilityService)
                    }
                    
                    // 如果保活服务未运行，尝试启动
                    if (!isKeepAliveServiceRunning) {
                        Log.w(TAG, "保活服务未运行，尝试启动")
                        KeepAliveService.startService(this@AutoStartAccessibilityService)
                    }
                    
                } catch (e: Exception) {
                    Log.e(TAG, "保活监控出错: ${e.message}")
                }
            }
        }
    }
}