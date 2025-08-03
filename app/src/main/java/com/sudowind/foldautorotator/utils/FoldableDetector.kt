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
            hingeSensor != null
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
            val screenWidth = displayMetrics.widthPixels
            val screenHeight = displayMetrics.heightPixels
            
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
    fun isDeviceFolded(windowLayoutInfo: WindowLayoutInfo): Boolean {
        return try {
            // 检查显示特性
            val displayFeatures = windowLayoutInfo.displayFeatures
            
            // 如果有显示特性，说明设备可能处于某种特殊状态
            if (displayFeatures.isNotEmpty()) {
                // 检查铰链角度
                val hingeAngle = getHingeAngle()
                return hingeAngle < 90 // 如果铰链角度小于90度，认为是折叠状态
            }
            
            // 如果没有显示特性，检查屏幕尺寸
            val windowMetrics = windowManager.currentWindowMetrics
            val bounds = windowMetrics.bounds
            
            // 如果屏幕宽度明显小于高度，可能是折叠状态
            val aspectRatio = bounds.width().toFloat() / bounds.height().toFloat()
            aspectRatio < 0.8
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * 获取铰链角度
     */
    private fun getHingeAngle(): Float {
        return try {
            val hingeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
            if (hingeSensor != null) {
                // 这里需要实现传感器监听器来获取角度
                // 简化实现，实际应用中需要更复杂的处理
                180f // 默认返回180度（展开状态）
            } else {
                180f
            }
        } catch (e: Exception) {
            180f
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
        val hingeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
        return if (hingeSensor != null) {
            sensorManager.registerListener(listener, hingeSensor, SensorManager.SENSOR_DELAY_NORMAL)
            true
        } else {
            false
        }
    }
    
    /**
     * 注销铰链角度监听器
     */
    fun unregisterHingeAngleListener(listener: SensorEventListener) {
        sensorManager.unregisterListener(listener)
    }
} 