package com.sudowind.foldautorotator.service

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
import com.sudowind.foldautorotator.utils.RotationUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import android.provider.Settings

class FoldMonitorService : LifecycleService() {
    
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var appPreferences: AppPreferences
    private lateinit var rotationUtils: RotationUtils
    private var wakeLock: PowerManager.WakeLock? = null
    
    companion object {
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "fold_monitor_channel"
        
        fun startService(context: Context) {
            val intent = Intent(context, FoldMonitorService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: SecurityException) {
                android.util.Log.e("FoldMonitorService", "启动服务失败: ${e.message}")
                throw e
            }
        }
        
        fun stopService(context: Context) {
            val intent = Intent(context, FoldMonitorService::class.java)
            context.stopService(intent)
        }
        
        /**
         * 检查服务是否正在运行
         */
        fun isServiceRunning(context: Context): Boolean {
            return try {
                val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                @Suppress("DEPRECATION")
                val runningServices = manager.getRunningServices(Integer.MAX_VALUE)
                runningServices.any { it.service.className == FoldMonitorService::class.java.name }
            } catch (e: Exception) {
                android.util.Log.e("FoldMonitorService", "检查服务状态失败: ${e.message}")
                false
            }
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        appPreferences = AppPreferences(this)
        rotationUtils = RotationUtils(this)
        createNotificationChannel()
        acquireWakeLock()
        
        // 调试日志：服务创建
        android.util.Log.d("FoldMonitor", "🚀 [调试模式] 服务创建 - PID: ${android.os.Process.myPid()}")
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        
        // 调试日志：服务启动
        android.util.Log.d("FoldMonitor", "▶️ [调试模式] 服务启动 - PID: ${android.os.Process.myPid()}")
        
        try {
            // 检查权限
            val hasForegroundServicePermission = checkSelfPermission(
                android.Manifest.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            android.util.Log.d("FoldMonitor", "前台服务权限检查: $hasForegroundServicePermission")
            
            if (!hasForegroundServicePermission) {
                android.util.Log.e("FoldMonitor", "❌ 缺少前台服务权限，无法启动前台服务")
                // 尝试使用普通服务权限
                val hasBasicForegroundPermission = checkSelfPermission(
                    android.Manifest.permission.FOREGROUND_SERVICE
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                
                if (hasBasicForegroundPermission) {
                    android.util.Log.d("FoldMonitor", "使用基本前台服务权限")
                } else {
                    android.util.Log.e("FoldMonitor", "❌ 连基本前台服务权限都没有")
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
            
            // 创建通知
            val notification = createNotification()
            android.util.Log.d("FoldMonitor", "通知创建成功")
            
            // 启动前台服务
            startForeground(NOTIFICATION_ID, notification)
            android.util.Log.d("FoldMonitor", "前台服务启动成功")
            
            // 验证前台服务状态
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val activeNotifications = notificationManager.activeNotifications
            val hasNotification = activeNotifications.any { it.id == NOTIFICATION_ID }
            android.util.Log.d("FoldMonitor", "通知验证: ${if (hasNotification) "成功" else "失败"}")
            
            startMonitoring()
        } catch (e: SecurityException) {
            android.util.Log.e("FoldMonitorService", "❌ 启动前台服务失败: ${e.message}")
            e.printStackTrace()
            // 如果无法启动前台服务，则停止服务
            stopSelf()
            return START_NOT_STICKY
        } catch (e: Exception) {
            android.util.Log.e("FoldMonitorService", "❌ 服务启动异常: ${e.message}")
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        }
        
        return START_STICKY
    }
    
    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // 当应用被从最近任务中移除时，确保服务继续运行
        android.util.Log.d("FoldMonitorService", "应用被移除，但服务继续运行")
    }
    
    override fun onDestroy() {
        super.onDestroy()
        
        // 调试日志：服务销毁
        android.util.Log.d("FoldMonitor", "🛑 [调试模式] 服务销毁 - PID: ${android.os.Process.myPid()}")
        
        serviceScope.cancel()
        releaseWakeLock()
        
        // 如果服务被意外停止，尝试重启
        serviceScope.launch {
            val isServiceEnabled = appPreferences.isServiceEnabled.first()
            if (isServiceEnabled) {
                android.util.Log.d("FoldMonitorService", "🔄 [调试模式] 服务被意外停止，尝试重启")
                // 延迟重启，避免立即重启导致的问题
                kotlinx.coroutines.delay(5000)
                FoldMonitorService.startService(this@FoldMonitorService)
            }
        }
    }
    
    private fun startMonitoring() {
        serviceScope.launch {
            // 监控服务启用状态
            appPreferences.isServiceEnabled.collectLatest { isEnabled ->
                if (!isEnabled) {
                    stopSelf()
                    return@collectLatest
                }
                
                // 使用传感器监控折叠屏状态
                monitorFoldStateWithSensor()
            }
        }
        
        // 启动简化的保活监控
        serviceScope.launch {
            while (true) {
                delay(30000) // 每30秒检查一次
                
                // 检查服务是否仍然启用
                val isServiceEnabled = appPreferences.isServiceEnabled.first()
                if (!isServiceEnabled) {
                    break
                }
                
                // 更新通知
                updateNotification()
                
                // 检查WakeLock是否仍然有效
                if (wakeLock?.isHeld == false) {
                    android.util.Log.w("FoldMonitor", "WakeLock已释放，重新获取")
                    acquireWakeLock()
                }
            }
        }
        
        // 启动调试模式监控
        serviceScope.launch {
            while (true) {
                delay(5000) // 每5秒检查一次
                
                val isServiceEnabled = appPreferences.isServiceEnabled.first()
                val isDebugModeEnabled = appPreferences.isDebugModeEnabled.first()
                
                if (!isServiceEnabled) {
                    break
                }
                
                if (isDebugModeEnabled) {
                    // 打印调试信息
                    val isAutoRotationEnabled = appPreferences.isAutoRotationEnabled.first()
                    val currentRotation = try {
                        Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION)
                    } catch (e: Exception) {
                        -1
                    }
                    
                    android.util.Log.d("FoldMonitor", "🔍 [调试模式] 进程状态: 运行中 | 服务启用: $isServiceEnabled | 自动旋转: $isAutoRotationEnabled | 当前旋转: ${if (currentRotation == 1) "自动" else "锁定"} | 铰链传感器: ${if (rotationUtils.isFoldableDevice()) "可用" else "不可用"} | WakeLock: ${if (wakeLock?.isHeld == true) "有效" else "无效"}")
                }
            }
        }
    }
    
    private suspend fun monitorFoldStateWithSensor() {
        // 检查是否为折叠屏设备
        if (!rotationUtils.isFoldableDevice()) {
            android.util.Log.d("FoldMonitor", "设备不是折叠屏，停止监控")
            return
        }
        
        var lastAngle = -1f
        var lastProcessedAngle = -1f
        
        // 创建铰链角度监听器
        val hingeAngleListener = rotationUtils.createHingeAngleListener { angle ->
            // 在主线程中处理角度变化
            serviceScope.launch {
                lastAngle = angle
                handleHingeAngleChange(angle)
            }
        }
        
        // 注册监听器
        val registered = rotationUtils.registerHingeAngleListener(hingeAngleListener)
        if (!registered) {
            android.util.Log.w("FoldMonitor", "无法注册铰链角度监听器")
            return
        }
        
        android.util.Log.d("FoldMonitor", "开始监控铰链角度")
        
        try {
            // 保持监听器活跃，并定期检查传感器状态
            while (true) {
                kotlinx.coroutines.delay(2000) // 每2秒检查一次
                
                // 检查服务是否仍然启用
                val isServiceEnabled = appPreferences.isServiceEnabled.first()
                if (!isServiceEnabled) {
                    break
                }
                
                // 如果传感器没有更新数据，尝试重新注册
                if (lastAngle == -1f) {
                    android.util.Log.w("FoldMonitor", "传感器数据异常，尝试重新注册")
                    rotationUtils.unregisterHingeAngleListener(hingeAngleListener)
                    kotlinx.coroutines.delay(1000)
                    val reRegistered = rotationUtils.registerHingeAngleListener(hingeAngleListener)
                    if (!reRegistered) {
                        android.util.Log.e("FoldMonitor", "重新注册传感器失败")
                        break
                    }
                }
                
                // 如果角度发生变化，强制处理一次
                if (lastAngle != lastProcessedAngle && lastAngle != -1f) {
                    android.util.Log.d("FoldMonitor", "检测到角度变化: ${lastAngle}°")
                    handleHingeAngleChange(lastAngle)
                    lastProcessedAngle = lastAngle
                }
            }
        } finally {
            // 注销监听器
            rotationUtils.unregisterHingeAngleListener(hingeAngleListener)
            android.util.Log.d("FoldMonitor", "停止监控铰链角度")
        }
    }
    
    private suspend fun handleHingeAngleChange(angle: Float) {
        try {
            // 获取当前自动旋转设置状态
            val isAutoRotationEnabled = appPreferences.isAutoRotationEnabled.first()
            
            if (isAutoRotationEnabled) {
                // 使用更精确的状态判断
                val isFolded = rotationUtils.isDeviceFolded()
                val isHalfFolded = rotationUtils.isDeviceHalfFolded()
                val isFullyUnfolded = rotationUtils.isDeviceFullyUnfolded()
                
                // 核心逻辑：只有在完全展开时才开启自动旋转
                // 折叠或半折叠时都关闭自动旋转
                val shouldEnableAutoRotation = isFullyUnfolded
                
                // 获取当前系统设置
                val currentSystemRotation = try {
                    Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION)
                } catch (e: Exception) {
                    -1
                }
                
                // 只有当需要改变设置时才执行
                val needsChange = (shouldEnableAutoRotation && currentSystemRotation != 1) || 
                                 (!shouldEnableAutoRotation && currentSystemRotation != 0)
                
                if (needsChange) {
                    val success = rotationUtils.setAutoRotation(shouldEnableAutoRotation)
                    
                    // 记录详细日志
                    val state = when {
                        isFolded -> "完全折叠"
                        isHalfFolded -> "半折叠"
                        isFullyUnfolded -> "完全展开"
                        else -> "未知状态"
                    }
                    val rotationSetting = if (shouldEnableAutoRotation) "自动" else "锁定"
                    
                    if (success) {
                        android.util.Log.d("FoldMonitor", "✅ 铰链角度: ${angle}°, 设备状态: $state, 旋转设置: $rotationSetting")
                    } else {
                        android.util.Log.e("FoldMonitor", "❌ 设置旋转失败: 铰链角度: ${angle}°, 设备状态: $state")
                    }
                    
                    // 更新通知显示当前状态
                    updateNotificationWithStatus(angle, state, rotationSetting)
                } else {
                    android.util.Log.d("FoldMonitor", "🔍 铰链角度: ${angle}°, 设备状态: ${when {
                        isFolded -> "完全折叠"
                        isHalfFolded -> "半折叠"
                        isFullyUnfolded -> "完全展开"
                        else -> "未知状态"
                    }}, 旋转设置无需改变")
                }
            } else {
                android.util.Log.d("FoldMonitor", "自动旋转控制已禁用，跳过处理")
            }
        } catch (e: Exception) {
            android.util.Log.e("FoldMonitor", "处理铰链角度变化时出错: ${e.message}")
        }
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "折叠屏监控",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "监控折叠屏状态并自动控制屏幕旋转"
            }
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("折叠屏自动旋转")
            .setContentText("正在监控折叠屏状态")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .build()
    }
    
    /**
     * 更新通知内容
     */
    private fun updateNotification() {
        try {
            val notification = createNotification()
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            android.util.Log.e("FoldMonitorService", "更新通知失败: ${e.message}")
        }
    }
    
    /**
     * 更新通知显示当前状态
     */
    private fun updateNotificationWithStatus(angle: Float, state: String, rotationSetting: String) {
        try {
            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("折叠屏自动旋转")
                .setContentText("角度: ${angle}° | 状态: $state | 旋转: $rotationSetting")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .build()
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            android.util.Log.e("FoldMonitorService", "更新状态通知失败: ${e.message}")
        }
    }
    
    /**
     * 获取唤醒锁，防止服务被系统杀死
     */
    private fun acquireWakeLock() {
        try {
            // 先释放现有的WakeLock
            releaseWakeLock()
            
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "FoldMonitorService::WakeLock"
            ).apply {
                acquire(60 * 60 * 1000L) // 60分钟超时，更长时间
            }
            android.util.Log.d("FoldMonitorService", "获取唤醒锁成功")
        } catch (e: Exception) {
            android.util.Log.e("FoldMonitorService", "获取唤醒锁失败: ${e.message}")
        }
    }
    
    /**
     * 释放唤醒锁
     */
    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                    android.util.Log.d("FoldMonitorService", "释放唤醒锁成功")
                }
            }
            wakeLock = null
        } catch (e: Exception) {
            android.util.Log.e("FoldMonitorService", "释放唤醒锁失败: ${e.message}")
        }
    }
    
    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }
} 