package com.sudowind.foldautorotator.utils

import android.content.Context
import android.provider.Settings
import android.view.WindowManager
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import kotlinx.coroutines.flow.Flow

class RotationUtils(private val context: Context) {
    
    private val foldableDetector = FoldableDetector(context)
    
    /**
     * 获取Context实例
     */
    fun getContext(): Context = context
    
    /**
     * 检查是否有修改系统设置的权限
     */
    fun canWriteSettings(): Boolean {
        return Settings.System.canWrite(context)
    }
    
    /**
     * 获取当前屏幕旋转设置
     */
    fun getCurrentRotation(): Int {
        return try {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION)
        } catch (e: Exception) {
            0
        }
    }
    
    /**
     * 设置屏幕自动旋转
     */
    fun setAutoRotation(enabled: Boolean): Boolean {
        return try {
            val result = Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (enabled) 1 else 0
            )
            
            // 验证设置是否成功
            val currentValue = try {
                Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION)
            } catch (e: Exception) {
                -1
            }
            
            val success = result && currentValue == if (enabled) 1 else 0
            android.util.Log.d("RotationUtils", "设置自动旋转: $enabled, 结果: $success, 当前值: $currentValue")
            success
        } catch (e: Exception) {
            android.util.Log.e("RotationUtils", "设置自动旋转失败: ${e.message}")
            false
        }
    }
    
    /**
     * 获取折叠屏状态流
     */
    fun getFoldStateFlow(): Flow<WindowLayoutInfo> {
        return foldableDetector.getFoldStateFlow()
    }
    
    /**
     * 检查设备是否为折叠屏
     */
    fun isFoldableDevice(): Boolean {
        return foldableDetector.isFoldableDevice()
    }
    
    /**
     * 检测设备是否处于折叠状态
     */
    fun isDeviceFolded(windowLayoutInfo: WindowLayoutInfo? = null): Boolean {
        return foldableDetector.isDeviceFolded(windowLayoutInfo)
    }
    
    /**
     * 检测设备是否处于半折叠状态
     */
    fun isDeviceHalfFolded(): Boolean {
        return foldableDetector.isDeviceHalfFolded()
    }
    
    /**
     * 检测设备是否处于完全展开状态
     */
    fun isDeviceFullyUnfolded(): Boolean {
        return foldableDetector.isDeviceFullyUnfolded()
    }
    
    /**
     * 获取当前铰链角度
     */
    fun getCurrentHingeAngle(): Float {
        return foldableDetector.getCurrentHingeAngle()
    }
    
    /**
     * 清理铰链角度监听器
     */
    fun cleanupHingeAngleListener() {
        foldableDetector.cleanupHingeAngleListener()
    }
    
    /**
     * 获取铰链角度监听器
     */
    fun createHingeAngleListener(onAngleChanged: (Float) -> Unit) = 
        foldableDetector.createHingeAngleListener(onAngleChanged)
    
    /**
     * 注册铰链角度监听器
     */
    fun registerHingeAngleListener(listener: android.hardware.SensorEventListener): Boolean =
        foldableDetector.registerHingeAngleListener(listener)
    
    /**
     * 注销铰链角度监听器
     */
    fun unregisterHingeAngleListener(listener: android.hardware.SensorEventListener) =
        foldableDetector.unregisterHingeAngleListener(listener)
} 