package com.sudowind.foldautorotator.service

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sudowind.foldautorotator.data.AppPreferences
import kotlinx.coroutines.flow.first

class ServiceKeepAliveWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    override suspend fun doWork(): Result {
        return try {
            Log.d("ServiceKeepAliveWorker", "检查服务状态")
            
            val appPreferences = AppPreferences(applicationContext)
            val isServiceEnabled = appPreferences.isServiceEnabled.first()
            
            if (isServiceEnabled) {
                // 检查服务是否正在运行
                val isServiceRunning = FoldMonitorService.isServiceRunning(applicationContext)
                
                if (!isServiceRunning) {
                    Log.d("ServiceKeepAliveWorker", "服务未运行，重新启动")
                    FoldMonitorService.startService(applicationContext)
                } else {
                    Log.d("ServiceKeepAliveWorker", "服务正在运行")
                }
            } else {
                Log.d("ServiceKeepAliveWorker", "服务已禁用")
            }
            
            Result.success()
        } catch (e: Exception) {
            Log.e("ServiceKeepAliveWorker", "工作失败: ${e.message}")
            Result.retry()
        }
    }
    
    companion object {
        private const val WORK_NAME = "service_keep_alive"
        
        /**
         * 启动定期检查任务
         */
        fun startPeriodicWork(context: Context) {
            val workRequest = androidx.work.PeriodicWorkRequestBuilder<ServiceKeepAliveWorker>(
                java.time.Duration.ofMinutes(15) // 每15分钟检查一次
            ).build()
            
            androidx.work.WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }
        
        /**
         * 停止定期检查任务
         */
        fun stopPeriodicWork(context: Context) {
            androidx.work.WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
} 