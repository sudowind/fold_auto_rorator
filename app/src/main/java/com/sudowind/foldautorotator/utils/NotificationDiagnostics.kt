package com.sudowind.foldautorotator.utils

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log

object NotificationDiagnostics {
    
    /**
     * 诊断通知问题
     */
    fun diagnoseNotificationIssues(context: Context): String {
        val sb = StringBuilder()
        
        sb.appendLine("=== 通知诊断报告 ===")
        sb.appendLine("时间: ${System.currentTimeMillis()}")
        sb.appendLine("Android版本: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        sb.appendLine("设备型号: ${Build.MODEL}")
        sb.appendLine("制造商: ${Build.MANUFACTURER}")
        
        // 1. 检查通知管理器
        sb.appendLine("\n=== 通知管理器检查 ===")
        var activeNotifications = emptyArray<android.service.notification.StatusBarNotification>()
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            sb.appendLine("通知管理器: 可用")
            
            // 检查通知渠道
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channels = notificationManager.notificationChannels
                sb.appendLine("通知渠道数量: ${channels.size}")
                for (channel in channels) {
                    sb.appendLine("渠道: ${channel.id}, 重要性: ${channel.importance}")
                }
            }
            
            // 检查活跃通知
            activeNotifications = notificationManager.activeNotifications
            sb.appendLine("活跃通知数量: ${activeNotifications.size}")
            for (notification in activeNotifications) {
                sb.appendLine("通知ID: ${notification.id}, 包名: ${notification.packageName}")
            }
            
        } catch (e: Exception) {
            sb.appendLine("通知管理器检查失败: ${e.message}")
        }
        
        // 2. 检查权限
        sb.appendLine("\n=== 权限检查 ===")
        val hasForegroundServicePermission = context.checkSelfPermission(
            android.Manifest.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        
        val hasBasicForegroundPermission = context.checkSelfPermission(
            android.Manifest.permission.FOREGROUND_SERVICE
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        
        sb.appendLine("前台服务权限 (SYSTEM_EXEMPTED): ${if (hasForegroundServicePermission) "已授予" else "未授予"}")
        sb.appendLine("前台服务权限 (BASIC): ${if (hasBasicForegroundPermission) "已授予" else "未授予"}")
        
        // 3. 检查服务状态
        sb.appendLine("\n=== 服务状态检查 ===")
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val runningServices = activityManager.getRunningServices(Integer.MAX_VALUE)
        
        val mainServiceRunning = runningServices.any { 
            it.service.className == "com.sudowind.foldautorotator.service.FoldMonitorService" 
        }
        val keepAliveServiceRunning = runningServices.any { 
            it.service.className == "com.sudowind.foldautorotator.service.KeepAliveService" 
        }
        val testServiceRunning = runningServices.any { 
            it.service.className == "com.sudowind.foldautorotator.service.TestService" 
        }
        
        sb.appendLine("主服务运行: $mainServiceRunning")
        sb.appendLine("保活服务运行: $keepAliveServiceRunning")
        sb.appendLine("测试服务运行: $testServiceRunning")
        
        // 检查前台服务
        val foregroundServices = runningServices.filter { it.foreground }
        sb.appendLine("前台服务数量: ${foregroundServices.size}")
        for (service in foregroundServices) {
            sb.appendLine("前台服务: ${service.service.className}")
        }
        
        // 4. 检查系统设置
        sb.appendLine("\n=== 系统设置检查 ===")
        try {
            val notificationEnabled = android.provider.Settings.Secure.getInt(
                context.contentResolver,
                "notification_enabled",
                1
            )
            sb.appendLine("系统通知开关: ${if (notificationEnabled == 1) "开启" else "关闭"}")
        } catch (e: Exception) {
            sb.appendLine("无法检查系统通知设置: ${e.message}")
        }
        
        // 5. 检查应用通知设置
        sb.appendLine("\n=== 应用通知设置 ===")
        try {
            val appNotificationEnabled = android.provider.Settings.Secure.getInt(
                context.contentResolver,
                "notification_enabled_${context.packageName}",
                1
            )
            sb.appendLine("应用通知开关: ${if (appNotificationEnabled == 1) "开启" else "关闭"}")
        } catch (e: Exception) {
            sb.appendLine("无法检查应用通知设置: ${e.message}")
        }
        
        // 6. 建议
        sb.appendLine("\n=== 诊断建议 ===")
        if (!hasForegroundServicePermission && !hasBasicForegroundPermission) {
            sb.appendLine("❌ 缺少前台服务权限，需要授予权限")
        } else if (!hasForegroundServicePermission) {
            sb.appendLine("⚠️ 缺少SYSTEM_EXEMPTED权限，但可以使用基本前台服务权限")
        } else {
            sb.appendLine("✅ 前台服务权限正常")
        }
        
        if (foregroundServices.isEmpty()) {
            sb.appendLine("❌ 没有前台服务在运行")
        } else {
            sb.appendLine("✅ 有前台服务在运行")
        }
        
        if (activeNotifications.isEmpty()) {
            sb.appendLine("❌ 没有活跃通知")
        } else {
            sb.appendLine("✅ 有活跃通知")
        }
        
        return sb.toString()
    }
    
    /**
     * 测试创建通知
     */
    fun testCreateNotification(context: Context): String {
        val sb = StringBuilder()
        sb.appendLine("=== 通知创建测试 ===")
        
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            // 创建测试通知渠道
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = android.app.NotificationChannel(
                    "test_channel",
                    "测试通知",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "用于测试通知功能"
                }
                notificationManager.createNotificationChannel(channel)
                sb.appendLine("✅ 测试通知渠道创建成功")
            }
            
            // 创建测试通知
            val notification = androidx.core.app.NotificationCompat.Builder(context, "test_channel")
                .setContentTitle("测试通知")
                .setContentText("这是一个测试通知")
                .setSmallIcon(com.sudowind.foldautorotator.R.drawable.ic_launcher_foreground)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
                .setAutoCancel(true)
                .build()
            
            // 发送测试通知
            notificationManager.notify(9999, notification)
            sb.appendLine("✅ 测试通知发送成功")
            
            // 验证通知是否真的创建了
            val activeNotifications = notificationManager.activeNotifications
            val testNotificationExists = activeNotifications.any { it.id == 9999 }
            sb.appendLine("测试通知验证: ${if (testNotificationExists) "成功" else "失败"}")
            
            // 清理测试通知
            notificationManager.cancel(9999)
            sb.appendLine("✅ 测试通知已清理")
            
        } catch (e: Exception) {
            sb.appendLine("❌ 通知创建测试失败: ${e.message}")
            e.printStackTrace()
        }
        
        return sb.toString()
    }
} 