package com.sudowind.foldautorotator.utils

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.WindowManager
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.math.abs

class FoldableDetector(private val context: Context) {
    
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    
    // 存储当前铰链角度
    private var currentHingeAngle: Float = 180f
    private var hingeAngleListener: SensorEventListener? = null
    
    /**
     * 获取折叠屏状态流
     * 注意：此方法需要 UI Context（Activity、WindowContext 或 InputMethodService）
     */
    fun getFoldStateFlow(): Flow<WindowLayoutInfo> {
        return try {
            WindowInfoTracker.getOrCreate(context).windowLayoutInfo(context)
        } catch (e: IllegalArgumentException) {
            // 如果 Context 不是 UI Context，返回空流
            kotlinx.coroutines.flow.flowOf()
        }
    }
    
    /**
     * 检查设备是否为折叠屏
     */
    fun isFoldableDevice(): Boolean {
        return try {
            // 检查是否有铰链传感器
            val hingeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
            val isFoldable = hingeSensor != null
            
            if (isFoldable) {
                // 如果是折叠屏设备，初始化铰链角度监听器
                initializeHingeAngleListener()
            }
            
            isFoldable
        } catch (e: Exception) {
            // 如果无法检测到铰链传感器，尝试其他方法
            checkAlternativeFoldableDetection()
        }
    }
    
    /**
     * 替代的折叠屏检测方法
     */
    private fun checkAlternativeFoldableDetection(): Boolean {
        return try {
            // 检查屏幕尺寸和密度
            val displayMetrics = context.resources.displayMetrics
            
            // 检查是否有多个显示区域
            val windowMetrics = windowManager.currentWindowMetrics
            val bounds = windowMetrics.bounds
            
            // 简单的启发式检测：如果屏幕很宽或很高，可能是折叠屏
            val aspectRatio = bounds.width().toFloat() / bounds.height().toFloat()
            aspectRatio > 1.5 || aspectRatio < 0.67
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * 检测设备是否处于折叠状态
     */
    fun isDeviceFolded(@Suppress("UNUSED_PARAMETER") windowLayoutInfo: WindowLayoutInfo? = null): Boolean {
        return try {
            // 优先使用铰链角度判断
            val hingeAngle = getCurrentHingeAngle()
            
            // 重新设计角度阈值：
            // 0-45度：完全折叠（手机模式）
            // 45-135度：半折叠状态（帐篷模式等）
            // 135-180度：完全展开（平板模式）
            val isFolded = hingeAngle <= 45
            
            android.util.Log.d("FoldableDetector", "铰链角度: ${hingeAngle}°, 折叠状态: $isFolded")
            
            isFolded
        } catch (e: Exception) {
            android.util.Log.e("FoldableDetector", "检测折叠状态失败: ${e.message}")
            false
        }
    }
    
    /**
     * 检测设备是否处于半折叠状态
     */
    fun isDeviceHalfFolded(): Boolean {
        return try {
            val hingeAngle = getCurrentHingeAngle()
            val isHalfFolded = hingeAngle > 45 && hingeAngle <= 135
            
            android.util.Log.d("FoldableDetector", "铰链角度: ${hingeAngle}°, 半折叠状态: $isHalfFolded")
            
            isHalfFolded
        } catch (e: Exception) {
            android.util.Log.e("FoldableDetector", "检测半折叠状态失败: ${e.message}")
            false
        }
    }
    
    /**
     * 检测设备是否处于完全展开状态
     */
    fun isDeviceFullyUnfolded(): Boolean {
        return try {
            val hingeAngle = getCurrentHingeAngle()
            val isFullyUnfolded = hingeAngle > 135
            
            android.util.Log.d("FoldableDetector", "铰链角度: ${hingeAngle}°, 完全展开状态: $isFullyUnfolded")
            
            isFullyUnfolded
        } catch (e: Exception) {
            android.util.Log.e("FoldableDetector", "检测完全展开状态失败: ${e.message}")
            false
        }
    }
    
    /**
     * 获取当前铰链角度
     */
    fun getCurrentHingeAngle(): Float {
        return currentHingeAngle
    }
    
    /**
     * 初始化铰链角度监听器
     */
    private fun initializeHingeAngleListener() {
        val hingeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
        if (hingeSensor != null && hingeAngleListener == null) {
            hingeAngleListener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    event?.let {
                        if (it.sensor.type == Sensor.TYPE_HINGE_ANGLE) {
                            currentHingeAngle = it.values[0]
                            android.util.Log.d("FoldableDetector", "铰链角度更新: ${currentHingeAngle}°")
                        }
                    }
                }
                
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    // 不需要处理精度变化
                }
            }
            
            // 注册监听器
            sensorManager.registerListener(
                hingeAngleListener,
                hingeSensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
            android.util.Log.d("FoldableDetector", "铰链角度监听器已初始化")
        }
    }
    
    /**
     * 清理铰链角度监听器
     */
    fun cleanupHingeAngleListener() {
        hingeAngleListener?.let {
            sensorManager.unregisterListener(it)
            hingeAngleListener = null
            android.util.Log.d("FoldableDetector", "铰链角度监听器已清理")
        }
    }
    
    /**
     * 创建铰链角度监听器
     */
    fun createHingeAngleListener(onAngleChanged: (Float) -> Unit): SensorEventListener {
        return object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    if (it.sensor.type == Sensor.TYPE_HINGE_ANGLE) {
                        val angle = it.values[0]
                        onAngleChanged(angle)
                    }
                }
            }
            
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                // 不需要处理精度变化
            }
        }
    }
    
    /**
     * 注册铰链角度监听器
     */
    fun registerHingeAngleListener(listener: SensorEventListener): Boolean {
        return try {
            val hingeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
            if (hingeSensor != null) {
                // 使用更快的采样率以确保在后台也能正常工作
                val success = sensorManager.registerListener(
                    listener, 
                    hingeSensor, 
                    SensorManager.SENSOR_DELAY_GAME // 使用游戏级别的延迟，更快响应
                )
                android.util.Log.d("FoldableDetector", "铰链传感器注册${if (success) "成功" else "失败"}")
                success
            } else {
                android.util.Log.w("FoldableDetector", "未找到铰链传感器")
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("FoldableDetector", "注册铰链传感器失败: ${e.message}")
            false
        }
    }
    
    /**
     * 注销铰链角度监听器
     */
    fun unregisterHingeAngleListener(listener: SensorEventListener) {
        try {
            sensorManager.unregisterListener(listener)
            android.util.Log.d("FoldableDetector", "铰链传感器监听器已注销")
        } catch (e: Exception) {
            android.util.Log.e("FoldableDetector", "注销铰链传感器监听器失败: ${e.message}")
        }
    }
} 