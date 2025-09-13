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

class SimpleNotificationService : LifecycleService() {
    
    companion object {
        private const val NOTIFICATION_ID = 888
        private const val CHANNEL_ID = "simple_notification_channel"
        
        fun startService(context: Context) {
            val intent = Intent(context, SimpleNotificationService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                android.util.Log.d("SimpleNotificationService", "简单通知服务启动请求已发送")
            } catch (e: SecurityException) {
                android.util.Log.e("SimpleNotificationService", "启动简单通知服务失败: ${e.message}")
                throw e
            }
        }
        
        fun stopService(context: Context) {
            val intent = Intent(context, SimpleNotificationService::class.java)
            context.stopService(intent)
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        android.util.Log.d("SimpleNotificationService", "🚀 简单通知服务创建")
        createNotificationChannel()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        
        android.util.Log.d("SimpleNotificationService", "▶️ 简单通知服务启动")
        
        try {
            // 检查权限
            val hasForegroundServicePermission = checkSelfPermission(
                android.Manifest.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            val hasBasicForegroundPermission = checkSelfPermission(
                android.Manifest.permission.FOREGROUND_SERVICE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            android.util.Log.d("SimpleNotificationService", "前台服务权限检查: SYSTEM_EXEMPTED=$hasForegroundServicePermission, BASIC=$hasBasicForegroundPermission")
            
            // 创建通知
            val notification = createNotification()
            android.util.Log.d("SimpleNotificationService", "通知创建成功")
            
            // 启动前台服务
            startForeground(NOTIFICATION_ID, notification)
            android.util.Log.d("SimpleNotificationService", "前台服务启动成功")
            
            // 详细验证前台服务状态
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val activeNotifications = notificationManager.activeNotifications
            val hasNotification = activeNotifications.any { it.id == NOTIFICATION_ID }
            android.util.Log.d("SimpleNotificationService", "通知验证: ${if (hasNotification) "成功" else "失败"}")
            
            // 打印所有活跃通知的详细信息
            android.util.Log.d("SimpleNotificationService", "当前活跃通知数量: ${activeNotifications.size}")
            for (notification in activeNotifications) {
                android.util.Log.d("SimpleNotificationService", "通知ID: ${notification.id}, 包名: ${notification.packageName}, 标题: ${notification.notification.extras.getString("android.title")}")
            }
            
            // 检查通知渠道
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channels = notificationManager.notificationChannels
                android.util.Log.d("SimpleNotificationService", "通知渠道数量: ${channels.size}")
                for (channel in channels) {
                    android.util.Log.d("SimpleNotificationService", "渠道: ${channel.id}, 重要性: ${channel.importance}, 描述: ${channel.description}")
                }
            }
            
            // 尝试创建高优先级通知
            if (!hasNotification) {
                android.util.Log.d("SimpleNotificationService", "尝试创建高优先级通知")
                createHighPriorityNotification()
            }
            
            // 5秒后自动停止服务
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                android.util.Log.d("SimpleNotificationService", "自动停止服务")
                stopSelf()
            }, 5000)
            
        } catch (e: SecurityException) {
            android.util.Log.e("SimpleNotificationService", "❌ 启动前台服务失败: ${e.message}")
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        } catch (e: Exception) {
            android.util.Log.e("SimpleNotificationService", "❌ 服务启动异常: ${e.message}")
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        }
        
        return START_NOT_STICKY
    }
    
    override fun onDestroy() {
        super.onDestroy()
        android.util.Log.d("SimpleNotificationService", "🛑 简单通知服务销毁")
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "简单通知",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "用于测试简单通知功能"
            }
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("简单通知测试")
            .setContentText("如果你看到这个通知，说明前台服务正常工作")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .build()
    }
    
    private fun createHighPriorityNotification() {
        try {
            // 创建高优先级通知渠道
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val highPriorityChannel = NotificationChannel(
                    "high_priority_channel",
                    "高优先级通知",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "用于测试高优先级通知"
                    enableLights(true)
                    enableVibration(true)
                }
                
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.createNotificationChannel(highPriorityChannel)
                android.util.Log.d("SimpleNotificationService", "高优先级通知渠道创建成功")
            }
            
            // 创建高优先级通知
            val highPriorityNotification = NotificationCompat.Builder(this, "high_priority_channel")
                .setContentTitle("高优先级通知测试")
                .setContentText("这是一个高优先级通知，应该更容易看到")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(false)
                .setVibrate(longArrayOf(0, 500, 200, 500))
                .build()
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(889, highPriorityNotification)
            android.util.Log.d("SimpleNotificationService", "高优先级通知发送成功")
            
            // 验证高优先级通知
            val activeNotifications = notificationManager.activeNotifications
            val highPriorityExists = activeNotifications.any { it.id == 889 }
            android.util.Log.d("SimpleNotificationService", "高优先级通知验证: ${if (highPriorityExists) "成功" else "失败"}")
            
        } catch (e: Exception) {
            android.util.Log.e("SimpleNotificationService", "创建高优先级通知失败: ${e.message}")
        }
    }
    
    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }
} 