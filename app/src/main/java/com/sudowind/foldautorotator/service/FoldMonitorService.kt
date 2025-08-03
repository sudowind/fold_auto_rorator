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
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val runningServices = manager.getRunningServices(Integer.MAX_VALUE)
            return runningServices.any { it.service.className == FoldMonitorService::class.java.name }
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        appPreferences = AppPreferences(this)
        rotationUtils = RotationUtils(this)
        createNotificationChannel()
        acquireWakeLock()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        
        try {
            startForeground(NOTIFICATION_ID, createNotification())
            startMonitoring()
        } catch (e: SecurityException) {
            android.util.Log.e("FoldMonitorService", "启动前台服务失败: ${e.message}")
            // 如果无法启动前台服务，则停止服务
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
        serviceScope.cancel()
        releaseWakeLock()
        
        // 如果服务被意外停止，尝试重启
        serviceScope.launch {
            val isServiceEnabled = appPreferences.isServiceEnabled.first()
            if (isServiceEnabled) {
                android.util.Log.d("FoldMonitorService", "服务被意外停止，尝试重启")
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
        
        // 启动保活监控
        serviceScope.launch {
            while (true) {
                delay(30000) // 每30秒检查一次
                
                // 检查服务是否仍然启用
                val isServiceEnabled = appPreferences.isServiceEnabled.first()
                if (!isServiceEnabled) {
                    break
                }
                
                // 检查传感器是否正常工作
                if (!rotationUtils.isFoldableDevice()) {
                    android.util.Log.w("FoldMonitor", "传感器检测异常，尝试重新初始化")
                    // 可以在这里添加重新初始化的逻辑
                }
                
                // 更新通知
                updateNotification()
            }
        }
    }
    
    private suspend fun monitorFoldStateWithSensor() {
        // 检查是否为折叠屏设备
        if (!rotationUtils.isFoldableDevice()) {
            android.util.Log.d("FoldMonitor", "设备不是折叠屏，停止监控")
            return
        }
        
        // 创建铰链角度监听器
        val hingeAngleListener = rotationUtils.createHingeAngleListener { angle ->
            // 在主线程中处理角度变化
            serviceScope.launch {
                handleHingeAngleChange(angle)
            }
        }
        
        // 注册监听器
        val registered = rotationUtils.registerHingeAngleListener(hingeAngleListener)
        if (!registered) {
            android.util.Log.w("FoldMonitor", "无法注册铰链角度监听器")
            return
        }
        
        try {
            // 保持监听器活跃
            while (true) {
                kotlinx.coroutines.delay(1000) // 每秒检查一次
                
                // 检查服务是否仍然启用
                val isServiceEnabled = appPreferences.isServiceEnabled.first()
                if (!isServiceEnabled) {
                    break
                }
            }
        } finally {
            // 注销监听器
            rotationUtils.unregisterHingeAngleListener(hingeAngleListener)
        }
    }
    
    private suspend fun handleHingeAngleChange(angle: Float) {
        // 获取当前自动旋转设置状态
        val isAutoRotationEnabled = appPreferences.isAutoRotationEnabled.first()
        
        if (isAutoRotationEnabled) {
            // 根据铰链角度判断折叠状态
            val isFolded = angle < 90 // 角度小于90度认为是折叠状态
            val success = rotationUtils.setAutoRotation(!isFolded)
            
            // 记录日志（可选）
            if (success) {
                val state = if (isFolded) "折叠" else "展开"
                android.util.Log.d("FoldMonitor", "铰链角度: ${angle}°, 设备状态: $state, 旋转设置: ${if (!isFolded) "自动" else "锁定"}")
            }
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
            .setSmallIcon(R.drawable.ic_launcher_foreground)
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
     * 获取唤醒锁，防止服务被系统杀死
     */
    private fun acquireWakeLock() {
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "FoldMonitorService::WakeLock"
            ).apply {
                acquire(10 * 60 * 1000L) // 10分钟超时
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