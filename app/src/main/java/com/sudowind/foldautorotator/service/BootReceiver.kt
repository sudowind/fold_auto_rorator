package com.sudowind.foldautorotator.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.sudowind.foldautorotator.data.AppPreferences
import com.sudowind.foldautorotator.service.ServiceKeepAliveWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull

class BootReceiver : BroadcastReceiver() {
    
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON" -> {
                Log.d("BootReceiver", "设备启动完成，检查是否需要启动服务")
                
                scope.launch {
                    val appPreferences = AppPreferences(context)
                    val isServiceEnabled = appPreferences.isServiceEnabled.first()
                    
                    if (isServiceEnabled) {
                        Log.d("BootReceiver", "服务已启用，启动监控服务")
                        // 延迟启动，确保系统完全启动
                        kotlinx.coroutines.delay(10000) // 10秒延迟
                        FoldMonitorService.startService(context)
                        // 启动WorkManager任务
                        ServiceKeepAliveWorker.startPeriodicWork(context)
                    } else {
                        Log.d("BootReceiver", "服务未启用，跳过启动")
                    }
                }
            }
        }
    }
} 