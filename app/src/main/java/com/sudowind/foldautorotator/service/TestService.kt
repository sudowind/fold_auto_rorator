package com.sudowind.foldautorotator.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import com.sudowind.foldautorotator.R

class TestService : LifecycleService() {
    
    companion object {
        private const val NOTIFICATION_ID = 999
        private const val CHANNEL_ID = "test_service_channel"
        
        fun startService(context: Context) {
            val intent = Intent(context, TestService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                android.util.Log.d("TestService", "测试服务启动请求已发送")
            } catch (e: SecurityException) {
                android.util.Log.e("TestService", "启动测试服务失败: ${e.message}")
                throw e
            }
        }
        
        fun stopService(context: Context) {
            val intent = Intent(context, TestService::class.java)
            context.stopService(intent)
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        android.util.Log.d("TestService", "🚀 测试服务创建")
        createNotificationChannel()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        
        android.util.Log.d("TestService", "▶️ 测试服务启动")
        
        try {
            // 检查权限
            val hasForegroundServicePermission = checkSelfPermission(
                android.Manifest.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            val hasBasicForegroundPermission = checkSelfPermission(
                android.Manifest.permission.FOREGROUND_SERVICE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            android.util.Log.d("TestService", "前台服务权限检查: SYSTEM_EXEMPTED=$hasForegroundServicePermission, BASIC=$hasBasicForegroundPermission")
            
            // 创建通知
            val notification = createNotification()
            android.util.Log.d("TestService", "通知创建成功")
            
            // 启动前台服务
            startForeground(NOTIFICATION_ID, notification)
            android.util.Log.d("TestService", "前台服务启动成功")
            
            // 验证前台服务状态
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val activeNotifications = notificationManager.activeNotifications
            val hasNotification = activeNotifications.any { it.id == NOTIFICATION_ID }
            android.util.Log.d("TestService", "通知验证: ${if (hasNotification) "成功" else "失败"}")
            
            // 打印所有活跃通知
            android.util.Log.d("TestService", "当前活跃通知数量: ${activeNotifications.size}")
            for (notification in activeNotifications) {
                android.util.Log.d("TestService", "通知ID: ${notification.id}, 包名: ${notification.packageName}")
            }
            
        } catch (e: SecurityException) {
            android.util.Log.e("TestService", "❌ 启动前台服务失败: ${e.message}")
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        } catch (e: Exception) {
            android.util.Log.e("TestService", "❌ 服务启动异常: ${e.message}")
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        }
        
        return START_STICKY
    }
    
    override fun onDestroy() {
        super.onDestroy()
        android.util.Log.d("TestService", "🛑 测试服务销毁")
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "测试服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "用于测试前台服务功能"
            }
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("测试服务")
            .setContentText("这是一个测试前台服务")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .build()
    }
    
    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }
} 