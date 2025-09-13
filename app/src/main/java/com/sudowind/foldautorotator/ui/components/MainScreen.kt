package com.sudowind.foldautorotator.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sudowind.foldautorotator.ui.MainUiState

@Composable
fun MainScreen(
    uiState: MainUiState,
    onToggleService: () -> Unit,
    onToggleAutoRotation: () -> Unit,
    onRequestPermission: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onDebugCheck: () -> String,
    onTestSensor: ((String) -> Unit) -> Unit,
    onToggleDebugMode: () -> Unit,
    onForceStartServices: () -> Unit,
    onStartTestService: () -> Unit,
    onDiagnoseNotifications: () -> String,
    onTestNotification: () -> String,
    onStartSimpleNotificationService: () -> Unit,
    onStartNotificationTestService: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRefreshAccessibilityServiceStatus: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // 标题
            Text(
                text = "折叠屏自动旋转",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
        }
        
        item {
            // 设备状态卡片
            DeviceStatusCard(uiState)
        }
        
        item {
            // 权限状态卡片
            PermissionStatusCard(
                hasWriteSettingsPermission = uiState.hasWriteSettingsPermission,
                hasForegroundServicePermission = uiState.hasForegroundServicePermission,
                hasSensorPermission = uiState.hasSensorPermission,
                isIgnoringBatteryOptimizations = uiState.isIgnoringBatteryOptimizations,
                onRequestPermission = onRequestPermission,
                onRefresh = onRefreshPermissions,
                onRequestBatteryOptimization = onRequestBatteryOptimization
            )
        }
        
        item {
            // 功能开关卡片
            FeatureToggleCard(
                isServiceEnabled = uiState.isServiceEnabled,
                isAutoRotationEnabled = uiState.isAutoRotationEnabled,
                isDebugModeEnabled = uiState.isDebugModeEnabled,
                onToggleService = onToggleService,
                onToggleAutoRotation = onToggleAutoRotation,
                onToggleDebugMode = onToggleDebugMode
            )
        }
        
        item {
            // 当前状态显示
            CurrentStatusCard(uiState)
        }
        
        item {
            // 无障碍服务卡片
            AccessibilityServiceCard(
                uiState = uiState,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onRefreshAccessibilityServiceStatus = onRefreshAccessibilityServiceStatus
            )
        }
        
        item {
            // 调试卡片
            DebugCard(
                onDebugCheck = onDebugCheck,
                onTestSensor = onTestSensor,
                onForceStartServices = onForceStartServices,
                onStartTestService = onStartTestService,
                onDiagnoseNotifications = onDiagnoseNotifications,
                onTestNotification = onTestNotification,
                onStartSimpleNotificationService = onStartSimpleNotificationService,
                onStartNotificationTestService = onStartNotificationTestService
            )
        }
    }
}

@Composable
private fun DeviceStatusCard(uiState: MainUiState) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "设备状态",
                style = MaterialTheme.typography.titleMedium
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("折叠屏设备:")
                Text(
                    text = if (uiState.isFoldableDevice) "是" else "否",
                    color = if (uiState.isFoldableDevice) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun PermissionStatusCard(
    hasWriteSettingsPermission: Boolean,
    hasForegroundServicePermission: Boolean,
    hasSensorPermission: Boolean,
    isIgnoringBatteryOptimizations: Boolean,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onRequestBatteryOptimization: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "权限状态",
                style = MaterialTheme.typography.titleMedium
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("修改系统设置:")
                Text(
                    text = if (hasWriteSettingsPermission) "已授权" else "未授权",
                    color = if (hasWriteSettingsPermission) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("前台服务权限:")
                Text(
                    text = if (hasForegroundServicePermission) "已授权" else "未授权",
                    color = if (hasForegroundServicePermission) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("传感器权限:")
                Text(
                    text = if (hasSensorPermission) "已授权" else "未授权",
                    color = if (hasSensorPermission) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("电池优化:")
                Text(
                    text = if (isIgnoringBatteryOptimizations) "已忽略" else "未忽略",
                    color = if (isIgnoringBatteryOptimizations) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
            
            if (!hasWriteSettingsPermission) {
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("请求权限")
                }
            } else {
                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("刷新状态")
                }
            }
            
            if (!isIgnoringBatteryOptimizations) {
                OutlinedButton(
                    onClick = onRequestBatteryOptimization,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("请求忽略电池优化")
                }
            }
        }
    }
}

@Composable
private fun FeatureToggleCard(
    isServiceEnabled: Boolean,
    isAutoRotationEnabled: Boolean,
    isDebugModeEnabled: Boolean,
    onToggleService: () -> Unit,
    onToggleAutoRotation: () -> Unit,
    onToggleDebugMode: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "功能开关",
                style = MaterialTheme.typography.titleMedium
            )
            
            // 服务开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("监控服务")
                    Text(
                        text = if (isServiceEnabled) "已启用" else "已禁用",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isServiceEnabled,
                    onCheckedChange = { onToggleService() }
                )
            }
            
            Divider()
            
            // 自动旋转开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("自动旋转控制")
                    Text(
                        text = if (isAutoRotationEnabled) "已启用" else "已禁用",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isAutoRotationEnabled,
                    onCheckedChange = { onToggleAutoRotation() }
                )
            }

            Divider()

            // 调试模式开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("调试模式")
                    Text(
                        text = if (isDebugModeEnabled) "已启用" else "已禁用",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isDebugModeEnabled,
                    onCheckedChange = { onToggleDebugMode() }
                )
            }
        }
    }
}

@Composable
private fun CurrentStatusCard(uiState: MainUiState) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "当前状态",
                style = MaterialTheme.typography.titleMedium
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("屏幕旋转:")
                Text(
                    text = if (uiState.currentRotation == 1) "自动" else "锁定",
                    color = if (uiState.currentRotation == 1) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("监控状态:")
                Text(
                    text = if (uiState.isServiceEnabled && uiState.isAutoRotationEnabled) "活跃" else "非活跃",
                    color = if (uiState.isServiceEnabled && uiState.isAutoRotationEnabled) 
                           MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
} 

@Composable
private fun DebugCard(
    onDebugCheck: () -> String,
    onTestSensor: ((String) -> Unit) -> Unit,
    onForceStartServices: () -> Unit,
    onStartTestService: () -> Unit,
    onDiagnoseNotifications: () -> String,
    onTestNotification: () -> String,
    onStartSimpleNotificationService: () -> Unit,
    onStartNotificationTestService: () -> Unit
) {
    var debugInfo by remember { mutableStateOf("") }
    var sensorTestResult by remember { mutableStateOf("") }
    
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "调试工具",
                style = MaterialTheme.typography.titleMedium
            )
            
            Button(
                onClick = {
                    debugInfo = onDebugCheck()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("运行调试检查")
            }
            
            if (debugInfo.isNotEmpty()) {
                Text(
                    text = debugInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            OutlinedButton(
                onClick = {
                    onTestSensor { result ->
                        sensorTestResult = result
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("测试传感器")
            }
            
            if (sensorTestResult.isNotEmpty()) {
                Text(
                    text = "传感器测试: $sensorTestResult",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            OutlinedButton(
                onClick = {
                    onForceStartServices()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("强制启动服务")
            }
            
            OutlinedButton(
                onClick = {
                    onStartTestService()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("启动测试服务")
            }
            
            OutlinedButton(
                onClick = {
                    debugInfo = onDiagnoseNotifications()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("诊断通知问题")
            }
            
            OutlinedButton(
                onClick = {
                    debugInfo = onTestNotification()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("测试通知创建")
            }
            
            OutlinedButton(
                onClick = {
                    onStartSimpleNotificationService()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("启动简单通知服务")
            }
            
            OutlinedButton(
                onClick = {
                    onStartNotificationTestService()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("启动通知测试服务")
            }
        }
    }
}

@Composable
private fun AccessibilityServiceCard(
    uiState: MainUiState,
    onOpenAccessibilitySettings: () -> Unit,
    onRefreshAccessibilityServiceStatus: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "无障碍服务",
                style = MaterialTheme.typography.titleMedium
            )
            
            Text(
                text = "启用无障碍服务可以让应用在后台持续运行，防止被系统杀死，并支持自启动功能。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("无障碍服务状态:")
                Text(
                    text = if (uiState.isAccessibilityServiceEnabled) "已启用" else "未启用",
                    color = if (uiState.isAccessibilityServiceEnabled) MaterialTheme.colorScheme.primary 
                           else MaterialTheme.colorScheme.error
                )
            }
            
            if (!uiState.isAccessibilityServiceEnabled) {
                Button(
                    onClick = onOpenAccessibilitySettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("打开无障碍设置")
                }
            } else {
                OutlinedButton(
                    onClick = onRefreshAccessibilityServiceStatus,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("刷新状态")
                }
            }
        }
    }
} 