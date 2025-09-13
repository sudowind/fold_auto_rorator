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

class NotificationTestService : LifecycleService() {
    
    companion object {
        private const val NOTIFICATION_ID = 777
        private const val CHANNEL_ID = "notification_test_channel"
        
        fun startService(context: Context) {
            val intent = Intent(context, NotificationTestService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                android.util.Log.d("NotificationTestService", "通知测试服务启动请求已发送")
            } catch (e: SecurityException) {
                android.util.Log.e("NotificationTestService", "启动通知测试服务失败: ${e.message}")
                throw e
            }
        }
        
        fun stopService(context: Context) {
            val intent = Intent(context, NotificationTestService::class.java)
            context.stopService(intent)
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        android.util.Log.d("NotificationTestService", "🚀 通知测试服务创建")
        createNotificationChannels()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        
        android.util.Log.d("NotificationTestService", "▶️ 通知测试服务启动")
        
        try {
            // 检查权限
            val hasForegroundServicePermission = checkSelfPermission(
                android.Manifest.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            val hasBasicForegroundPermission = checkSelfPermission(
                android.Manifest.permission.FOREGROUND_SERVICE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            android.util.Log.d("NotificationTestService", "前台服务权限检查: SYSTEM_EXEMPTED=$hasForegroundServicePermission, BASIC=$hasBasicForegroundPermission")
            
            // 创建前台服务通知
            val notification = createForegroundNotification()
            android.util.Log.d("NotificationTestService", "前台服务通知创建成功")
            
            // 启动前台服务
            startForeground(NOTIFICATION_ID, notification)
            android.util.Log.d("NotificationTestService", "前台服务启动成功")
            
            // 测试多种通知类型
            testDifferentNotificationTypes()
            
            // 10秒后自动停止服务
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                android.util.Log.d("NotificationTestService", "自动停止服务")
                stopSelf()
            }, 10000)
            
        } catch (e: SecurityException) {
            android.util.Log.e("NotificationTestService", "❌ 启动前台服务失败: ${e.message}")
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        } catch (e: Exception) {
            android.util.Log.e("NotificationTestService", "❌ 服务启动异常: ${e.message}")
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        }
        
        return START_NOT_STICKY
    }
    
    override fun onDestroy() {
        super.onDestroy()
        android.util.Log.d("NotificationTestService", "🛑 通知测试服务销毁")
    }
    
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            // 前台服务通知渠道
            val foregroundChannel = NotificationChannel(
                CHANNEL_ID,
                "前台服务通知",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "用于前台服务的持续通知"
            }
            notificationManager.createNotificationChannel(foregroundChannel)
            
            // 高优先级通知渠道
            val highPriorityChannel = NotificationChannel(
                "high_priority_test",
                "高优先级测试",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "用于测试高优先级通知"
                enableLights(true)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(highPriorityChannel)
            
            // 默认通知渠道
            val defaultChannel = NotificationChannel(
                "default_test",
                "默认测试",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "用于测试默认优先级通知"
            }
            notificationManager.createNotificationChannel(defaultChannel)
            
            android.util.Log.d("NotificationTestService", "所有通知渠道创建完成")
        }
    }
    
    private fun createForegroundNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("通知测试服务")
            .setContentText("正在测试各种通知类型...")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .build()
    }
    
    private fun testDifferentNotificationTypes() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        // 1. 测试高优先级通知
        val highPriorityNotification = NotificationCompat.Builder(this, "high_priority_test")
            .setContentTitle("高优先级通知")
            .setContentText("这是一个高优先级通知，应该更容易看到")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .build()
        
        notificationManager.notify(1001, highPriorityNotification)
        android.util.Log.d("NotificationTestService", "高优先级通知发送成功")
        
        // 2. 测试默认优先级通知
        val defaultNotification = NotificationCompat.Builder(this, "default_test")
            .setContentTitle("默认优先级通知")
            .setContentText("这是一个默认优先级的通知")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        
        notificationManager.notify(1002, defaultNotification)
        android.util.Log.d("NotificationTestService", "默认优先级通知发送成功")
        
        // 3. 测试低优先级通知
        val lowPriorityNotification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("低优先级通知")
            .setContentText("这是一个低优先级的通知")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()
        
        notificationManager.notify(1003, lowPriorityNotification)
        android.util.Log.d("NotificationTestService", "低优先级通知发送成功")
        
        // 验证所有通知
        val activeNotifications = notificationManager.activeNotifications
        android.util.Log.d("NotificationTestService", "当前活跃通知数量: ${activeNotifications.size}")
        
        for (notification in activeNotifications) {
            android.util.Log.d("NotificationTestService", "通知ID: ${notification.id}, 包名: ${notification.packageName}, 标题: ${notification.notification.extras.getString("android.title")}")
        }
        
        // 检查特定通知是否存在
        val highPriorityExists = activeNotifications.any { it.id == 1001 }
        val defaultExists = activeNotifications.any { it.id == 1002 }
        val lowPriorityExists = activeNotifications.any { it.id == 1003 }
        
        android.util.Log.d("NotificationTestService", "通知验证结果:")
        android.util.Log.d("NotificationTestService", "- 高优先级通知: ${if (highPriorityExists) "成功" else "失败"}")
        android.util.Log.d("NotificationTestService", "- 默认优先级通知: ${if (defaultExists) "成功" else "失败"}")
        android.util.Log.d("NotificationTestService", "- 低优先级通知: ${if (lowPriorityExists) "成功" else "失败"}")
    }
    
    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }
} 