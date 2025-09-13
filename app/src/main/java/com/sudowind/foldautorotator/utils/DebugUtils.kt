package com.sudowind.foldautorotator.utils

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.work.WorkManager
import com.sudowind.foldautorotator.service.FoldMonitorService
import com.sudowind.foldautorotator.service.KeepAliveService
import com.sudowind.foldautorotator.service.ServiceKeepAliveWorker

object DebugUtils {
    
    fun checkAllPermissionsAndStatus(context: Context): String {
        val sb = StringBuilder()
        
        // 基本权限检查
        sb.appendLine("=== 权限检查 ===")
        val hasWriteSettingsPermission = Settings.System.canWrite(context)
        sb.appendLine("修改系统设置权限: ${if (hasWriteSettingsPermission) "已授予" else "未授予"}")
        
        val hasForegroundServicePermission = context.checkSelfPermission(
            android.Manifest.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        sb.appendLine("前台服务权限: ${if (hasForegroundServicePermission) "已授予" else "未授予"}")
        
        val hasSensorPermission = context.checkSelfPermission(
            android.Manifest.permission.HIGH_SAMPLING_RATE_SENSORS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        sb.appendLine("传感器权限: ${if (hasSensorPermission) "已授予" else "未授予"}")
        
        // 服务状态检查
        sb.appendLine("\n=== 服务状态检查 ===")
        val isMainServiceRunning = FoldMonitorService.isServiceRunning(context)
        sb.appendLine("主服务状态: ${if (isMainServiceRunning) "正在运行" else "未运行"}")
        
        val isKeepAliveServiceRunning = KeepAliveService.isServiceRunning(context)
        sb.appendLine("保活服务状态: ${if (isKeepAliveServiceRunning) "正在运行" else "未运行"}")
        
        // WorkManager状态检查
        sb.appendLine("\n=== WorkManager状态检查 ===")
        val workManager = WorkManager.getInstance(context)
        val workInfos = workManager.getWorkInfosForUniqueWork("service_keep_alive")
        val workInfoList = workInfos.get()
        if (workInfoList.isNotEmpty()) {
            val workInfo = workInfoList[0]
            sb.appendLine("WorkManager任务状态: ${workInfo.state}")
        } else {
            sb.appendLine("WorkManager任务状态: 未找到")
        }
        
        // 通知状态检查
        sb.appendLine("\n=== 通知状态检查 ===")
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val activeNotifications = notificationManager.activeNotifications
        sb.appendLine("活跃通知数量: ${activeNotifications.size}")
        
        for (notification in activeNotifications) {
            sb.appendLine("通知ID: ${notification.id}, 包名: ${notification.packageName}")
        }
        
        // 设备信息
        sb.appendLine("\n=== 设备信息 ===")
        sb.appendLine("Android版本: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        sb.appendLine("设备型号: ${Build.MODEL}")
        sb.appendLine("制造商: ${Build.MANUFACTURER}")
        
        // 传感器检查
        sb.appendLine("\n=== 传感器检查 ===")
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val hingeAngleSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
        sb.appendLine("铰链角度传感器: ${if (hingeAngleSensor != null) "可用" else "不可用"}")
        
        if (hingeAngleSensor != null) {
            sb.appendLine("传感器名称: ${hingeAngleSensor.name}")
            sb.appendLine("传感器供应商: ${hingeAngleSensor.vendor}")
            sb.appendLine("传感器版本: ${hingeAngleSensor.version}")
        }
        
        return sb.toString()
    }
    
    fun checkServiceStatus(context: Context): String {
        val sb = StringBuilder()
        
        // 检查服务是否在运行
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val runningServices = activityManager.getRunningServices(Integer.MAX_VALUE)
        
        sb.appendLine("=== 服务运行状态 ===")
        val mainServiceRunning = runningServices.any { 
            it.service.className == FoldMonitorService::class.java.name 
        }
        sb.appendLine("主服务运行: $mainServiceRunning")
        
        val keepAliveServiceRunning = runningServices.any { 
            it.service.className == KeepAliveService::class.java.name 
        }
        sb.appendLine("保活服务运行: $keepAliveServiceRunning")
        
        // 检查前台服务
        sb.appendLine("\n=== 前台服务检查 ===")
        val foregroundServices = runningServices.filter { it.foreground }
        sb.appendLine("前台服务数量: ${foregroundServices.size}")
        
        for (service in foregroundServices) {
            sb.appendLine("前台服务: ${service.service.className}")
        }
        
        // 检查通知
        sb.appendLine("\n=== 通知检查 ===")
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val activeNotifications = notificationManager.activeNotifications
        sb.appendLine("活跃通知数量: ${activeNotifications.size}")
        
        for (notification in activeNotifications) {
            sb.appendLine("通知ID: ${notification.id}, 包名: ${notification.packageName}, 标题: ${notification.notification.extras.getString("android.title")}")
        }
        
        return sb.toString()
    }
    
    fun testSensorListener(context: Context, onResult: (String) -> Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val hingeAngleSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
        
        if (hingeAngleSensor == null) {
            onResult("铰链角度传感器不可用")
            return
        }
        
        val listener = object : SensorEventListener {
            var count = 0
            val maxCount = 10
            
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_HINGE_ANGLE) {
                    val angle = event.values[0]
                    count++
                    
                    val result = "传感器数据 #$count: 角度 = ${angle}°"
                    Log.d("DebugUtils", result)
                    onResult(result)
                    
                    if (count >= maxCount) {
                        sensorManager.unregisterListener(this)
                        onResult("传感器测试完成")
                    }
                }
            }
            
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                // 忽略精度变化
            }
        }
        
        val success = sensorManager.registerListener(
            listener,
            hingeAngleSensor,
            SensorManager.SENSOR_DELAY_GAME
        )
        
        if (!success) {
            onResult("注册传感器监听器失败")
        } else {
            onResult("开始测试传感器，请折叠/展开设备...")
            
            // 5秒后自动停止
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                sensorManager.unregisterListener(listener)
                onResult("传感器测试超时")
            }, 5000)
        }
    }
    
    fun testNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        // 创建测试通知
        val notification = androidx.core.app.NotificationCompat.Builder(context, "test_channel")
            .setContentTitle("测试通知")
            .setContentText("这是一个测试通知")
            .setSmallIcon(com.sudowind.foldautorotator.R.mipmap.ic_launcher)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()
        
        notificationManager.notify(1, notification)
    }
    
    fun isServiceRunning(context: Context, serviceClass: Class<*>): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val runningServices = activityManager.getRunningServices(Integer.MAX_VALUE)
        return runningServices.any { it.service.className == serviceClass.name }
    }
} 