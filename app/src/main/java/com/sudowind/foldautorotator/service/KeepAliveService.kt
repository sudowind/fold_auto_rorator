package com.sudowind.foldautorotator.service

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import kotlinx.coroutines.delay
import com.sudowind.foldautorotator.R
import com.sudowind.foldautorotator.data.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class KeepAliveService : LifecycleService() {
    
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var appPreferences: AppPreferences
    private var wakeLock: PowerManager.WakeLock? = null
    
    companion object {
        private const val NOTIFICATION_ID = 2
        private const val CHANNEL_ID = "keep_alive_channel"
        
        fun startService(context: Context) {
            val intent = Intent(context, KeepAliveService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: SecurityException) {
                android.util.Log.e("KeepAliveService", "启动保活服务失败: ${e.message}")
                throw e
            }
        }
        
        fun stopService(context: Context) {
            val intent = Intent(context, KeepAliveService::class.java)
            context.stopService(intent)
        }
        
        /**
         * 检查服务是否正在运行
         */
        fun isServiceRunning(context: Context): Boolean {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val runningServices = manager.getRunningServices(Integer.MAX_VALUE)
            return runningServices.any { it.service.className == KeepAliveService::class.java.name }
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        appPreferences = AppPreferences(this)
        createNotificationChannel()
        acquireWakeLock()
        
        android.util.Log.d("KeepAliveService", "🚀 [保活服务] 服务创建 - PID: ${android.os.Process.myPid()}")
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        
        android.util.Log.d("KeepAliveService", "▶️ [保活服务] 服务启动 - PID: ${android.os.Process.myPid()}")
        
        try {
            // 检查权限
            val hasForegroundServicePermission = checkSelfPermission(
                android.Manifest.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            android.util.Log.d("KeepAliveService", "前台服务权限检查: $hasForegroundServicePermission")
            
            if (!hasForegroundServicePermission) {
                android.util.Log.e("KeepAliveService", "❌ 缺少前台服务权限，无法启动前台服务")
                // 尝试使用普通服务权限
                val hasBasicForegroundPermission = checkSelfPermission(
                    android.Manifest.permission.FOREGROUND_SERVICE
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                
                if (hasBasicForegroundPermission) {
                    android.util.Log.d("KeepAliveService", "使用基本前台服务权限")
                } else {
                    android.util.Log.e("KeepAliveService", "❌ 连基本前台服务权限都没有")
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
            
            // 创建通知
            val notification = createNotification()
            android.util.Log.d("KeepAliveService", "通知创建成功")
            
            // 启动前台服务
            startForeground(NOTIFICATION_ID, notification)
            android.util.Log.d("KeepAliveService", "前台服务启动成功")
            
            // 验证前台服务状态
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val activeNotifications = notificationManager.activeNotifications
            val hasNotification = activeNotifications.any { it.id == NOTIFICATION_ID }
            android.util.Log.d("KeepAliveService", "通知验证: ${if (hasNotification) "成功" else "失败"}")
            
            startKeepAliveMonitoring()
        } catch (e: SecurityException) {
            android.util.Log.e("KeepAliveService", "❌ 启动前台服务失败: ${e.message}")
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        } catch (e: Exception) {
            android.util.Log.e("KeepAliveService", "❌ 服务启动异常: ${e.message}")
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        }
        
        return START_STICKY
    }
    
    override fun onDestroy() {
        super.onDestroy()
        
        android.util.Log.d("KeepAliveService", "🛑 [保活服务] 服务销毁 - PID: ${android.os.Process.myPid()}")
        
        serviceScope.cancel()
        releaseWakeLock()
    }
    
    private fun startKeepAliveMonitoring() {
        serviceScope.launch {
            while (true) {
                delay(10000) // 每10秒检查一次
                
                val isServiceEnabled = appPreferences.isServiceEnabled.first()
                val isDebugModeEnabled = appPreferences.isDebugModeEnabled.first()
                
                if (!isServiceEnabled) {
                    android.util.Log.d("KeepAliveService", "主服务已禁用，停止保活服务")
                    stopSelf()
                    break
                }
                
                // 检查主服务是否运行
                val isMainServiceRunning = FoldMonitorService.isServiceRunning(this@KeepAliveService)
                
                if (isDebugModeEnabled) {
                    android.util.Log.d("KeepAliveService", "🔍 [保活检查] 主服务运行: $isMainServiceRunning | WakeLock: ${if (wakeLock?.isHeld == true) "有效" else "无效"}")
                }
                
                if (!isMainServiceRunning) {
                    android.util.Log.w("KeepAliveService", "主服务已停止，尝试重启")
                    try {
                        FoldMonitorService.startService(this@KeepAliveService)
                        android.util.Log.d("KeepAliveService", "主服务重启成功")
                    } catch (e: Exception) {
                        android.util.Log.e("KeepAliveService", "主服务重启失败: ${e.message}")
                    }
                }
                
                // 确保WakeLock有效
                if (wakeLock?.isHeld == false) {
                    android.util.Log.w("KeepAliveService", "WakeLock已释放，重新获取")
                    acquireWakeLock()
                }
                
                // 更新通知
                updateNotification(isMainServiceRunning)
            }
        }
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "保活服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "确保主服务不被系统杀死"
            }
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("保活服务")
            .setContentText("正在保护主服务")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .build()
    }
    
    private fun updateNotification(isMainServiceRunning: Boolean) {
        try {
            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("保活服务")
                .setContentText("主服务状态: ${if (isMainServiceRunning) "运行中" else "已停止"} | 心跳: ${System.currentTimeMillis()}")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .build()
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            android.util.Log.e("KeepAliveService", "更新通知失败: ${e.message}")
        }
    }
    
    private fun acquireWakeLock() {
        try {
            releaseWakeLock()
            
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "KeepAliveService::WakeLock"
            ).apply {
                acquire(60 * 60 * 1000L) // 60分钟超时
            }
            android.util.Log.d("KeepAliveService", "获取唤醒锁成功")
        } catch (e: Exception) {
            android.util.Log.e("KeepAliveService", "获取唤醒锁失败: ${e.message}")
        }
    }
    
    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                    android.util.Log.d("KeepAliveService", "释放唤醒锁成功")
                }
            }
            wakeLock = null
        } catch (e: Exception) {
            android.util.Log.e("KeepAliveService", "释放唤醒锁失败: ${e.message}")
        }
    }
    
    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }
} 