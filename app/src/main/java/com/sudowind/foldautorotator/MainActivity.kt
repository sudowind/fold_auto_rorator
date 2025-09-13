package com.sudowind.foldautorotator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.sudowind.foldautorotator.data.AppPreferences
import com.sudowind.foldautorotator.ui.MainViewModel
import com.sudowind.foldautorotator.ui.components.MainScreen
import com.sudowind.foldautorotator.ui.theme.Fold_auto_rotatorTheme
import com.sudowind.foldautorotator.utils.RotationUtils

class MainActivity : ComponentActivity() {
    
    private lateinit var appPreferences: AppPreferences
    private lateinit var rotationUtils: RotationUtils
    private lateinit var viewModel: MainViewModel
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 初始化依赖
        appPreferences = AppPreferences(this)
        rotationUtils = RotationUtils(this)
        
        // 创建ViewModel
        viewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                    return MainViewModel(appPreferences, rotationUtils, this@MainActivity) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        })[MainViewModel::class.java]
        
        enableEdgeToEdge()
        setContent {
            Fold_auto_rotatorTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val uiState by viewModel.uiState.collectAsState()
                    
                    MainScreen(
                        uiState = uiState,
                        onToggleService = { viewModel.toggleService() },
                        onToggleAutoRotation = { viewModel.toggleAutoRotation() },
                        onRequestPermission = { viewModel.requestWriteSettingsPermission(this) },
                        onRefreshPermissions = { viewModel.refreshPermissions() },
                        onRequestBatteryOptimization = { viewModel.requestIgnoreBatteryOptimizations() },
                        onDebugCheck = { viewModel.runDebugCheck() },
                        onTestSensor = { callback: (String) -> Unit -> viewModel.testSensor(callback) },
                        onToggleDebugMode = { viewModel.toggleDebugMode() },
                        onForceStartServices = { viewModel.forceStartServices() },
                        onStartTestService = { viewModel.startTestService() },
                        onDiagnoseNotifications = { viewModel.diagnoseNotifications() },
                        onTestNotification = { viewModel.testNotification() },
                        onStartSimpleNotificationService = { viewModel.startSimpleNotificationService() },
                        onStartNotificationTestService = { viewModel.startNotificationTestService() },
                        onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                        onRefreshAccessibilityServiceStatus = { viewModel.refreshAccessibilityServiceStatus() }
                    )
                }
            }
        }
    }
    
    override fun onResume() {
        super.onResume()
        // 当应用回到前台时刷新权限状态
        viewModel.refreshPermissions()
        // 刷新无障碍服务状态
        viewModel.refreshAccessibilityServiceStatus()
    }
    
    /**
     * 测试方法，用于验证项目可以正常编译
     */
    private fun testCompilation() {
        // 这是一个简单的测试方法，用于验证项目可以正常编译
        val testString = "Hello World"
        println(testString)
    }
}